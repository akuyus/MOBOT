# Build APK MOBOT melalui GitHub Actions

Workflow `.github/workflows/build.yml` membangun APK Android dan mengompilasi firmware ESP32-C3 setiap ada push ke `main`, atau saat dijalankan manual.

## Navigasi Google Maps eksternal

Aplikasi MOBOT memakai Android Intent untuk membuka Google Maps dengan tujuan yang dimasukkan. Tidak ada Google Maps API key, Google Cloud project, atau kartu pembayaran yang diperlukan oleh MOBOT untuk cara ini. Ponsel tetap perlu koneksi internet dan izin/lokasi yang dikelola Google Maps.

Google Maps eksternal merupakan navigasi di ponsel. MOBOT tidak bisa membaca instruksi belokan, jarak ke belokan berikutnya, nama jalan, ETA, atau perubahan rute dari sesi Maps melalui intent pembuka. TFT hanya menampilkan status “GOOGLE MAPS / Petunjuk belok di HP / TFT tidak menerima data”. Tombol **SELESAI** menghapus status pada TFT; tombol itu tidak menghentikan aplikasi Google Maps.

## Mengunduh APK dari iPhone

1. Buka https://github.com/akuyus/MOBOT/actions
2. Pilih workflow **Build MOBOT** dan run terbaru.
3. Tunggu job **Build Android APK** sukses.
4. Unduh artifact `MOBOT-debug-apk`.
5. Pasang APK pada perangkat Android. APK tidak dapat dipasang pada iPhone.

## Catatan

Job firmware mengompilasi sketch di folder `firmware` untuk board ESP32-C3. Build CI bukan pengujian hardware. Uji OLED, TFT, Wi-Fi, kontrol robot, handoff ke Google Maps, dan koneksi internet pada perangkat sebenarnya. Pastikan penggunaan Google Maps dan layar tidak mengganggu konsentrasi saat berkendara.
