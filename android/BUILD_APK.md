# Build APK MOBOT melalui GitHub Actions

Workflow `.github/workflows/build.yml` disiapkan untuk membangun APK Android dan mengompilasi firmware ESP32-C3 setiap ada push ke `main`, atau saat dijalankan manual.

## Google Navigation SDK

Untuk navigasi langsung, buat Google Cloud project, aktifkan billing dan Navigation SDK for Android, lalu buat API key yang dibatasi untuk package `com.mochi.robot` dan API Navigation SDK.

Simpan key di GitHub:
**Settings → Secrets and variables → Actions → New repository secret**
- Name: `MOCHI_MAPS_API_KEY`
- Secret: API key Google yang dibatasi.

Jangan commit API key ke source. Jika secret belum disetel, workflow menggunakan placeholder dan APK yang dihasilkan tidak memiliki akses navigasi Google aktif.

## Mengunduh APK dari iPhone

1. Buka https://github.com/akuyus/MOBOT/actions
2. Pilih workflow **Build MOBOT** dan run terbaru.
3. Tunggu job **Build Android APK** sukses.
4. Unduh artifact `MOBOT-debug-apk`.
5. Pasang APK di perangkat Android. APK tidak dapat dipasang pada iPhone.

## Catatan

Job firmware mengompilasi sketch di folder `firmware` untuk board ESP32-C3. Build CI bukan pengujian hardware. OLED, TFT, Wi-Fi, GPS, izin lokasi, dan koneksi navigasi tetap harus diuji pada perangkat sebenarnya.
