# Mizzx PRIME+

Aplikasi Android (Kotlin + Jetpack Compose): pengoptimal game lewat Wireless ADB / Shizuku,
dengan lisensi offline (Ed25519), AdMob, dan penghitung pengguna Firebase.

## Menjalankan
1. Buka folder ini di Android Studio, tunggu Gradle sync.
2. Letakkan `google-services.json` milik Anda di `app/`.
3. Jalankan varian `debug` (memakai ID AdMob uji dan `debug.keystore`).

## Rilis (CI)
Set GitHub Secrets: `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`,
`GOOGLE_SERVICES_JSON_BASE64`, `ADMOB_APP_ID`, `ADMOB_REWARDED_ID`, `GOOGLE_WEB_CLIENT_ID`.
Tanpa `KEYSTORE_BASE64`, APK memakai kunci sementara dan tidak boleh dirilis.

## Rahasia
Jangan pernah commit `*.jks`, `*.keystore`, atau `.env`.
Lihat `USER_STATS_SETUP.md` untuk Firebase.
