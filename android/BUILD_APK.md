# Build APK MOBOT

Workflow `.github/workflows/build.yml` membangun APK Android dan mengompilasi firmware ESP32-C3 pada setiap push ke `main`, atau saat dijalankan manual.

## Fitur APK

1. **Navigasi** — membuka Google Maps eksternal melalui Android Intent.
2. **Kontrol OLED** — menampilkan panel web asli dari ESP32 di WebView aplikasi.
3. **Wiring & Kode** — panduan pin OLED/TFT dan source firmware lengkap disertakan dalam APK.
4. **Logo** — ikon Mochi dan avatar aplikasi menggunakan foto yang diberikan untuk proyek ini.

Aplikasi memeriksa apakah alamat robot berada pada subnet Wi-Fi HP sebelum membuat permintaan lokal. Jika HP memakai jaringan seperti `192.168.18.x`, sambungkan ke hotspot `Mochi-XXXX` terlebih dahulu. Alamat robot bawaan `192.168.4.1`; sandi bawaan `mochi1234` kecuali telah diubah.

## Batas Google Maps eksternal

Google Maps eksternal mengelola GPS, rute, suara, perubahan rute, jarak ke manuver, dan instruksi belokan di ponsel. Aplikasi MOBOT tidak bisa membaca feed langkah turn-by-turn dari intent pembuka Maps, sehingga TFT tidak menerima belokan, jarak ke belokan, nama jalan, ETA, atau reroute secara otomatis.

ESP32 AP lokal tidak memberi internet. Google Maps tetap memerlukan internet dan lokasi pada HP. Dukungan penggunaan data seluler bersamaan Wi-Fi tanpa internet bergantung pada ponsel Android target.

## Mengunduh dan memasang

1. Buka halaman Actions repositori: https://github.com/akuyus/MOBOT/actions
2. Pilih run **Build MOBOT** terbaru.
3. Pastikan job **Build Android APK** sukses.
4. Unduh artifact **MOBOT-debug-apk** (ZIP), ekstrak, lalu pasang `app-debug.apk` di perangkat Android.
5. APK tidak dapat dipasang di iPhone.

## Batas verifikasi

Static checks dan build CI bukan pengujian perangkat fisik. Uji OLED, TFT, Wi-Fi Mochi, pergantian mode, dan Google Maps pada HP Android serta robot sebenarnya. Pakai panduan wiring di aplikasi dan periksa tegangan sebelum menyambungkan modul.
