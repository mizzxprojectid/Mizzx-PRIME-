# Patch energi + iklan (Mizzx-PRIME)

Terapkan: `cd Mizzx-PRIME- && git apply ads-energy.patch`  (atau salin file di folder ini, path sudah sama).

## Yang berubah
- AdsManager.kt (baru, singleton): consent UMP, rating konten T, callback tampil/tutup, iklan kedaluwarsa dibuang, tidak menyimpan Activity.
- EnergyManager.kt (baru): cooldown pakai elapsedRealtime, data di file `energy_v2` + tanda tangan HMAC Keystore, add() menolak saat cooldown, Clear Data tidak lagi isi penuh (best effort), migrasi dari "gs1".
- ConnectScreen.kt: tombol iklan kini punya cooldown + hitung mundur seperti di Game Space.
- GameSpaceMainActivity.kt: kelas lama dihapus, memakai AdsManager/EnergyManager baru.
- backup_rules.xml / data_extraction_rules.xml: `energy_v2.xml` dikecualikan dari backup.
- build.gradle.kts: ID AdMob asli tidak lagi di repo. Dibaca dari gradle.properties milik user atau environment variable (CI sudah mengisi dari Secrets). Build release gagal bila kosong, kecuali `-PALLOW_TEST_ADS=true`.

## Wajib dilakukan di luar kode
1. ID AdMob lama sudah ada di riwayat git. Itu bukan rahasia, tapi kalau mau bersih, buat ad unit baru dan pakai yang baru lewat Secrets.
2. Buat pesan consent di AdMob Console (Privacy & messaging), kalau tidak formulir UMP tidak muncul.
3. Untuk menguji di HP sendiri pada build release, daftarkan device ID tes. Jangan mengklik iklan asli.

## Batasan
- Belum di-build (tidak ada Android SDK di sini). Jalankan `./gradlew assembleDebug testDebugUnitTest`.
- Perlindungan energi hanya di sisi perangkat. HP yang di-root + Xposed/Frida tetap bisa mengubahnya. Penegakan sungguhan butuh server (Firestore sudah ada di project).
- Perilaku "kunci Keystore bertahan setelah Clear Data" bergantung perangkat. Kalau kunci ikut terhapus, Clear Data kembali mengisi energi penuh.
