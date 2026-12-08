const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

// --- Unauthenticated Access Bounds ---

test("Unauthenticated user can get stats/global counter (non-PII), but cannot list, write stats, or access users/subcollections", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("stats").doc("global").set({ total: 42 });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  // Allowed: single-document get on non-PII aggregate counter
  await assertSucceeds(unauthDb.collection("stats").doc("global").get());

  // Denied: listing stats collection or mutating stats/global
  await assertFails(unauthDb.collection("stats").get());
  await assertFails(unauthDb.collection("stats").doc("global").set({ total: 1 }));
  await assertFails(unauthDb.collection("stats").doc("global").update({ total: 43 }));
  await assertFails(unauthDb.collection("stats").doc("global").delete());

  // Denied: reading, listing, or writing any user profile or subcollection
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("scripts").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      appVersion: "1.0",
      sdk: 35,
      createdAt: pastDate(),
      lastSeen: pastDate(),
    })
  );
});

// --- Atomic User Registration + Global Stats ---

test("First signed-in user can atomically create profile and stats/global with total = 1", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate();
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("users").doc(ALICE_UID), {
    userId: ALICE_UID,
    displayName: "Alice",
    appVersion: "1.0",
    sdk: 35,
    createdAt: now,
    lastSeen: now,
  });
  batch.set(aliceDb.collection("stats").doc("global"), { total: 1 });
  await assertSucceeds(batch.commit());

  await assertSucceeds(aliceDb.collection("stats").doc("global").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
});

test("Second signed-in user can increment stats/global by +1 alongside new profile, but cannot inflate or repeat", async () => {
  const now = pastDate();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      appVersion: "1.0",
      sdk: 35,
      createdAt: now,
      lastSeen: now,
    });
    await db.collection("stats").doc("global").set({ total: 1 });
  });

  // Standalone increment without creating user doc must fail
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("stats").doc("global").update({ total: 2 })
  );

  // Inflating by +5 in batch must fail
  const badBatch = bobDb.batch();
  badBatch.set(bobDb.collection("users").doc(BOB_UID), {
    userId: BOB_UID,
    appVersion: "1.0",
    sdk: 36,
    createdAt: now,
    lastSeen: now,
  });
  badBatch.update(bobDb.collection("stats").doc("global"), { total: 6 });
  await assertFails(badBatch.commit());

  // Valid atomic batch (+1) succeeds
  const goodBatch = bobDb.batch();
  goodBatch.set(bobDb.collection("users").doc(BOB_UID), {
    userId: BOB_UID,
    appVersion: "1.0",
    sdk: 36,
    createdAt: now,
    lastSeen: now,
  });
  goodBatch.update(bobDb.collection("stats").doc("global"), { total: 2 });
  await assertSucceeds(goodBatch.commit());

  // Already-registered Alice cannot increment again
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("stats").doc("global").update({ total: 3 })
  );
  await assertFails(aliceDb.collection("stats").doc("global").delete());
});

// --- User Profile Isolation & Validation ---

test("User profile partial update preserves createdAt, rejects immutable edits, ghost fields, and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      appVersion: "1.0",
      sdk: 35,
      createdAt: created,
      lastSeen: created,
    })
  );

  // Valid touch/update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Prime",
      appVersion: "1.1",
      sdk: 36,
      lastSeen: pastDate(1000),
    })
  );

  // Reject mutating createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      lastSeen: pastDate(500),
    })
  );

  // Reject ghost field (shadow update)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      lastSeen: pastDate(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastSeen: new Date(Date.now() + 60000),
    })
  );

  // Cross-user isolation & no user listing
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ appVersion: "9.9" })
  );
  await assertFails(aliceDb.collection("users").get());
});

// --- Removed Scripts Subcollection Denied by Default-Deny ---

test("Removed scripts subcollection is denied even for the authenticated owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const scriptsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("scripts");
  const now = pastDate();

  await assertFails(scriptsCol.get());
  await assertFails(scriptsCol.doc("script_test").get());
  await assertFails(
    scriptsCol.doc("script_test").set({
      userId: ALICE_UID,
      name: "Test",
      fileName: "test.sh",
      description: "",
      category: "CUSTOM",
      content: "echo hi",
      autoRunOnConnect: false,
      runOrder: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});
