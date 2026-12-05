# MOBOT — Mochi Robot v2.1

Aplikasi Android pribadi dan firmware ESP32-C3 untuk Mochi Robot dengan dua layar: OLED wajah animasi dan TFT status navigasi.

## Mode aplikasi

- **Navigasi** — memasukkan alamat/tujuan lalu membuka Google Maps eksternal. Google Maps mengurus rute dan instruksi di HP.
- **Kontrol OLED** — membuka panel web asli dari firmware di dalam aplikasi. Panel ini mencakup katalog efek wajah, kategori, preset idle, intensitas aksi dan kedipan, kecerahan, jadwal ngantuk/tidur/layar mati, serta pengaturan Wi-Fi.
- **Wiring & Kode** — tersedia dari mode OLED, berisi sambungan pin OLED/TFT dan salinan firmware `MochiRobot_v2.ino` yang disertakan di dalam APK.

## Perangkat dan pin

Board: ESP32-C3 SuperMini.

OLED SSD1306 128×64 I²C:
- VCC → 3V3, GND → GND
- SDA → GPIO0, SCL → GPIO1

TFT ST7735S 80×160 SPI:
- GND → GND, VCC → 3V3
- SCK/SCL → GPIO4, MOSI/SDA → GPIO6
- RES/RST → GPIO3, DC → GPIO5, CS → GPIO7
- BLK → 3V3 hanya bila sesuai spesifikasi modul

Periksa kembali pinout clone board dan tegangan modul sebelum menyolder. Label SCL/SDA pada TFT adalah clock/data SPI, bukan I²C.

## Koneksi HP ke robot

Firmware membuat hotspot Wi-Fi sendiri dengan alamat `192.168.4.1`. Nama bawaan berbentuk `Mochi-XXXX` dan sandi bawaan `mochi1234` (kecuali pernah diubah dari panel pengaturan). HP harus tersambung ke hotspot Mochi untuk mengendalikan OLED/TFT. Pesan “Tidak ada internet” pada hotspot ini normal. Ketika Android memakai jaringan lain seperti `192.168.18.x`, aplikasi akan memberi tahu bahwa jalur ke `192.168.4.1` tidak ditemukan.

## Batas navigasi eksternal

Intent hanya menyerahkan tujuan ke Google Maps. MOBOT tidak menerima data langkah belokan, jarak ke belokan berikutnya, nama jalan, ETA, atau reroute dari sesi Google Maps. TFT menampilkan penanda bahwa navigasi berjalan di HP; data petunjuk tidak dikirim otomatis ke TFT. Integrasi belokan ke TFT membutuhkan sumber navigasi/API turn-by-turn terpisah.

ESP32 AP lokal tidak menyediakan internet. Google Maps tetap memerlukan koneksi internet dan layanan lokasi pada HP. Dukungan data seluler bersamaan Wi-Fi tanpa internet berbeda antarperangkat Android dan harus diuji di HP target.

## Build APK

Workflow **Build MOBOT** berjalan pada push ke `main` atau bisa dijalankan manual dari GitHub Actions. Jika job Android sukses, unduh artifact `MOBOT-debug-apk` dari run terbaru. APK dipasang pada Android, bukan iPhone.

Build CI bukan pengujian perangkat keras. OLED, TFT, Wi-Fi, kontrol wajah, serta perilaku jaringan Android harus diuji pada robot/HP sebenarnya.

Repositori ini privat untuk penggunaan pribadi.
