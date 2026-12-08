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

// --- Unauthenticated Access Denied ---

test("Unauthenticated user cannot read or write stats, users, or scripts", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("stats").doc("global").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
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

// --- Cloud Scripts CRUD, Isolation & Validation ---

test("Owner can list empty scripts subcollection, create, update, and delete valid CloudScript payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const scriptsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("scripts");

  // Empty subcollection list query (must succeed without undefined property errors)
  await assertSucceeds(scriptsCol.get());

  const created = pastDate(10000);
  // Mirror Kotlin create payload (no @DocumentId `id` field)
  await assertSucceeds(
    scriptsCol.doc("script_boost_fps_sh").set({
      userId: ALICE_UID,
      name: "Boost FPS",
      fileName: "boost_fps.sh",
      description: "Stabilkan frame rate",
      category: "CUSTOM",
      content: "#!/system/bin/sh\necho ok\n",
      autoRunOnConnect: true,
      runOrder: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserves immutable userId & createdAt
  await assertSucceeds(
    scriptsCol.doc("script_boost_fps_sh").update({
      name: "Boost FPS v2",
      description: "Diperbarui",
      category: "SYSTEM",
      content: "#!/system/bin/sh\necho v2\n",
      autoRunOnConnect: false,
      runOrder: 1,
      updatedAt: pastDate(1000),
    })
  );

  // List non-empty scripts succeeds
  await assertSucceeds(scriptsCol.orderBy("updatedAt", "desc").get());

  // Delete succeeds
  await assertSucceeds(scriptsCol.doc("script_boost_fps_sh").delete());
});

test("CloudScript rejects invalid category, extra id field, spoofing, future timestamp, and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  const aliceCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("scripts");

  // Reject extra @DocumentId `id` field
  await assertFails(
    aliceCol.doc("bad_id_field").set({
      id: "bad_id_field",
      userId: ALICE_UID,
      name: "Bad",
      fileName: "bad.sh",
      description: "",
      category: "CUSTOM",
      content: "echo hi",
      autoRunOnConnect: false,
      runOrder: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject unknown category casing
  await assertFails(
    aliceCol.doc("bad_cat").set({
      userId: ALICE_UID,
      name: "Bad Cat",
      fileName: "bad.sh",
      description: "",
      category: "custom",
      content: "echo hi",
      autoRunOnConnect: false,
      runOrder: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject userId spoofing
  await assertFails(
    aliceCol.doc("spoof").set({
      userId: BOB_UID,
      name: "Spoof",
      fileName: "spoof.sh",
      description: "",
      category: "VVIP",
      content: "echo hi",
      autoRunOnConnect: false,
      runOrder: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future updatedAt
  await assertFails(
    aliceCol.doc("future_ts").set({
      userId: ALICE_UID,
      name: "Future",
      fileName: "future.sh",
      description: "",
      category: "PLUGIN",
      content: "echo hi",
      autoRunOnConnect: false,
      runOrder: 0,
      createdAt: now,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Seed one valid doc for Alice, then verify Bob cannot read/list/update/delete it
  await assertSucceeds(
    aliceCol.doc("alice_script").set({
      userId: ALICE_UID,
      name: "Alice Script",
      fileName: "alice.sh",
      description: "Private",
      category: "VVIP",
      content: "echo private",
      autoRunOnConnect: false,
      runOrder: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  const bobRef = bobDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("scripts");
  await assertFails(bobRef.get());
  await assertFails(bobRef.doc("alice_script").get());
  await assertFails(
    bobRef.doc("alice_script").update({ name: "Hijacked", updatedAt: now })
  );
  await assertFails(bobRef.doc("alice_script").delete());
});
