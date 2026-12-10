# Mizzx PRIME+

Aplikasi utilitas gaming Android non-root berbasis **Kotlin & Jetpack Compose** yang dirancang untuk manajemen shell, pemantauan performa FPS, eksekusi modul/skrip, dan optimasi game secara aman tanpa memerlukan akses root.

---

## Fitur Utama

- **Wireless ADB & Shizuku Bridge** — Pairing dan koneksi shell langsung dari perangkat untuk menjalankan perintah sistem secara non-root.
- **FPS Monitor & Floating HUD** — Pemantauan FPS real-time baik di dalam aplikasi maupun melalui overlay mengambang sistem.
- **Modul & Skrip** — Menjalankan skrip shell kustom, auto-run, impor plugin, serta dukungan antarmuka WebUI plugin.
- **Game Optimizer & Boost** — Profil optimasi per-game, pemantauan telemetri perangkat, benchmark, dan sistem backup konfigurasi.
- **Sistem Lisensi 3-Tier (Ed25519)** — Verifikasi key offline terikat Device ID dengan dukungan tier **Free**, **Standard**, dan **Pro**.

---

## Pembagian Tier Lisensi

| Tier | Akses Fitur |
| :--- | :--- |
| **Free** | Home (Koneksi ADB/Shizuku), Fitur Dasar, Shell Terminal, Profil & Pengaturan |
| **Standard** | Semua fitur **Free** + akses penuh menu **Modul & Skrip** |
| **Pro** | Akses penuh seluruh fitur (**Free** + **Standard** + **Game Optimizer & Boost**) |

---

## Spesifikasi Teknis

- **Application ID**: `id.mizzxproject.prime`
- **Bahasa & UI**: Kotlin, Jetpack Compose (Material 3), Navigation Compose
- **SDK**: `minSdk 24` (Android 7.0) · `targetSdk 36`
- **Arsitektur ABI**: `arm64-v8a`, `armeabi-v7a`

---

## Build Lokal

1. Buka folder proyek di **Android Studio** atau gunakan terminal di root proyek.
2. Untuk build debug atau menjalankan unit test di Windows menggunakan JBR bawaan Android Studio:

```powershell
"C:\Program Files\Android\Android Studio\jbr\bin\java.exe" -jar gradle\wrapper\gradle-wrapper.jar :app:assembleDebug
"C:\Program Files\Android\Android Studio\jbr\bin\java.exe" -jar gradle\wrapper\gradle-wrapper.jar :app:testDebugUnitTest
```

3. Build rilis otomatis (`APK` & `AAB`) juga tersedia melalui workflow **GitHub Actions** di `.github/workflows/build.yml`.

---

## Komunitas & Tautan Resmi

- **Saluran WhatsApp**: [Join Saluran WhatsApp](https://whatsapp.com/channel/0029VaZjYZn3wtbIU7qvdc26)
- **TikTok**: [@mizzxproject.id](https://www.google.com/search?q=https://www.tiktok.com/%40mizzxproject.id%3Fis_from_webapp%3D1%26sender_device%3Dpc)
- **Discord**: [Join Discord Server](https://www.google.com/search?q=https://discord.gg/t8V8JvFbu)
- **Produk Digital**: [Lynk.id Mizzx](https://lynk.id/mizzxnextgen)

---

© **Mizzx Project**
