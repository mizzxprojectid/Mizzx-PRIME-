import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

// ID AdMob. Build debug SELALU memakai ID tes Google (aman, tidak menyalahi kebijakan AdMob).
// Build release membaca ID asli dari ~/.gradle/gradle.properties (BUKAN gradle.properties di repo)
// atau dari environment variable (CI sudah mengisinya dari GitHub Secrets):
//   ADMOB_APP_ID       = ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY
//   ADMOB_REWARDED_ID  = ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ
// Tanpa kedua nilai itu, build release GAGAL, kecuali dijalankan dengan -PALLOW_TEST_ADS=true
// (memakai ID tes, hanya untuk uji coba, jangan dirilis).
val testAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val testAdmobRewardedId = "ca-app-pub-3940256099942544/5224354917"

fun adConfig(name: String): String? =
  (providers.gradleProperty(name).orNull ?: providers.environmentVariable(name).orNull)
    ?.trim()?.takeIf { it.isNotEmpty() }

val admobAppId: String? = adConfig("ADMOB_APP_ID")
val admobRewardedId: String? = adConfig("ADMOB_REWARDED_ID")
val allowTestAdsInRelease = providers.gradleProperty("ALLOW_TEST_ADS").orNull == "true"

gradle.taskGraph.whenReady {
  val buildsRelease = allTasks.any {
    it.name == "assembleRelease" || it.name == "bundleRelease" || it.name == "packageRelease"
  }
  if (buildsRelease && (admobAppId == null || admobRewardedId == null) && !allowTestAdsInRelease) {
    throw GradleException(
      "ADMOB_APP_ID dan ADMOB_REWARDED_ID wajib diisi untuk build release " +
        "(gradle.properties milik user atau environment variable). " +
        "Untuk uji coba saja: tambahkan -PALLOW_TEST_ADS=true."
    )
  }
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "id.mizzxproject.prime"
    minSdk = 24
    targetSdk = 36
    versionCode = 2
    versionName = "1.1"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    ndk {
      abiFilters += listOf("arm64-v8a", "armeabi-v7a")
    }

    val googleServicesText =
      providers.fileContents(layout.projectDirectory.file("google-services.json")).asText.orNull
    val hasGoogleWebClientId =
      googleServicesText != null &&
        Regex(""""client_type"\s*:\s*3""").containsMatchIn(googleServicesText)
    if (!hasGoogleWebClientId) {
      val fallbackWebClientId =
        providers.environmentVariable("GOOGLE_WEB_CLIENT_ID").orNull?.trim().orEmpty()
      resValue("string", "default_web_client_id", fallbackWebClientId)
    }
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      manifestPlaceholders["admobAppId"] = admobAppId ?: testAdmobAppId
      buildConfigField("String", "ADMOB_REWARDED_ID", "\"${admobRewardedId ?: testAdmobRewardedId}\"")
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      manifestPlaceholders["admobAppId"] = testAdmobAppId
      buildConfigField("String", "ADMOB_REWARDED_ID", "\"$testAdmobRewardedId\"")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
    resValues = true
    aidl = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  lint {
    // False positive: ScriptPickerActivity memakai androidx.activity.ComponentActivity (bukan
    // FragmentActivity), jadi versi Fragment tidak relevan. Tanpa ini build release gagal.
    disable += "InvalidFragmentVersionForActivityResult"
  }
  packaging {
    resources {
      excludes += setOf(
        "META-INF/LICENSE.md",
        "META-INF/LICENSE-notice.md",
        "META-INF/versions/9/OSGI-INF/MANIFEST.MF"
      )
    }
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  implementation("com.google.android.gms:play-services-ads:23.6.0")
  // Consent (UMP). Sudah ikut transitif dari play-services-ads; dideklarasikan eksplisit karena dipakai langsung.
  implementation("com.google.android.ump:user-messaging-platform:3.1.0")
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.auth)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.conscrypt.android)
  implementation(libs.bouncycastle.prov)
  implementation(libs.bouncycastle.pkix)
  implementation("com.github.MuntashirAkon:libadb-android:3.1.1") {
    exclude(group = "org.bouncycastle")
  }
  implementation(libs.shizuku.api)
  implementation(libs.shizuku.provider)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation("org.conscrypt:conscrypt-openjdk-uber:2.9.0")
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
