# MOBOT — Mochi Robot

Repositori privat untuk pengembangan robot Mochi: firmware ESP32-C3, layar OLED + TFT, dan aplikasi Android untuk mengirim petunjuk navigasi ke robot.

## Target perangkat

- Mikrokontroler: ESP32-C3 SuperMini.
- OLED depan: SSD1306 128×64 I²C.
- TFT belakang: ST7735S 0.96 inci 80×160 SPI.
- Aplikasi pengendali: Android (bukan iOS).

## Struktur proyek

- `firmware/` — sketch Arduino untuk ESP32-C3.
- `android/` — source aplikasi Android.
- `original-v1.0/` — arsip source awal agar fitur dan animasi lama tetap dapat ditelusuri.
- `docs/` — wiring, cara build, dan catatan pengujian.

## Arsitektur navigasi

Aplikasi Android menggunakan Google Navigation SDK untuk memperoleh instruksi belokan, jarak, nama jalan, dan teks navigasi, lalu mengirimkannya ke ESP32 melalui endpoint lokal `POST /api/nav`. TFT menampilkan instruksi ringkas; OLED tetap menampilkan wajah dan animasi Mochi.

ESP32 pada mode Access Point lokal tidak menyediakan internet. Ponsel Android tetap memerlukan GPS dan koneksi internet untuk layanan navigasi.

## Status awal

Repositori sedang disiapkan. Source proyek harus dimasukkan dan diperiksa sebelum build. APK belum dibangun dan firmware belum dikompilasi atau diuji pada perangkat keras.

## Keamanan API key

Jangan commit API key Google ke Git. Simpan sebagai GitHub Actions Secret bernama `GOOGLE_NAVIGATION_API_KEY` setelah workflow build disiapkan. Batasi key pada package aplikasi dan API yang diperlukan.

## Lisensi

Repositori ini privat untuk penggunaan pribadi. Periksa lisensi library pihak ketiga dan ketentuan Google Maps Platform sebelum distribusi.
