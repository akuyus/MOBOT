# MOBOT — Mochi Robot v2.0

Proyek privat untuk robot Mochi: firmware ESP32-C3, wajah dan animasi OLED, layar TFT untuk petunjuk navigasi, serta aplikasi Android.

## Struktur

- `firmware/MochiRobot_v2.ino` — firmware utama ESP32-C3.
- `android/` — source aplikasi Android dan konfigurasi build.
- `original-v1.0/` — arsip source awal.
- `docs/MOCHI_V2_WIRING.md` — catatan wiring.
- `VERIFIKASI.md` — batas hasil pemeriksaan dan pengujian.
- `.github/workflows/build.yml` — workflow build APK dan kompilasi firmware.

## Perangkat

- ESP32-C3 SuperMini.
- OLED SSD1306 128×64 I²C: SDA GPIO0, SCL GPIO1.
- TFT ST7735S 80×160 SPI: SCK GPIO4, MOSI GPIO6, RES GPIO3, DC GPIO5, CS GPIO7.
- Aplikasi pengendali adalah Android, bukan iOS.

Periksa kembali pinout board clone dan spesifikasi modul TFT sebelum menyolder.

## Navigasi

Aplikasi membuka Google Maps eksternal melalui Android Intent/URI dengan tujuan yang dimasukkan pengguna. Google Maps menangani GPS, rute, suara, perubahan rute, jarak ke manuver, dan instruksi belokan di ponsel.

**Batas TFT:** Intent pembuka Maps hanya menyerahkan tujuan. Aplikasi MOBOT tidak menerima feed langkah navigasi dari aplikasi Google Maps, sehingga tidak dapat mengirim belokan, jarak ke belokan berikutnya, nama jalan, ETA, atau reroute secara real-time. TFT hanya menampilkan status bahwa navigasi berlangsung di Google Maps pada HP. Integrasi petunjuk belokan ke TFT membutuhkan mesin navigasi/API yang memang menyediakan data turn-by-turn untuk aplikasi MOBOT (misalnya Navigation SDK), bukan sekadar membuka aplikasi Maps.

ESP32 Access Point lokal tidak menyediakan internet. Google Maps tetap memerlukan koneksi internet dan layanan lokasi pada ponsel. Sebagian ponsel dapat mempertahankan data seluler saat tersambung ke Wi-Fi tanpa internet, tetapi perilakunya bergantung pada perangkat dan pengaturan; uji pada ponsel Android target.

## Build

Workflow **Build MOBOT** berjalan pada push ke `main` atau dapat dijalankan manual dari tab Actions. APK debug diunduh dari artifact `MOBOT-debug-apk` jika job Android berhasil. Job firmware mengompilasi sketch untuk ESP32-C3.

Untuk navigasi Google aktif, tambahkan GitHub Actions secret `MOCHI_MAPS_API_KEY` berisi API key yang dibatasi untuk package `com.mochi.robot` dan Navigation SDK. Jangan commit API key.

## Status verifikasi

Pemeriksaan statis terdahulu mencatat 18 pemeriksaan lulus. Itu bukan bukti kompilasi. APK belum dapat dianggap tersedia sampai workflow Android berhasil; firmware juga belum dianggap teruji pada perangkat keras. Lihat `VERIFIKASI.md` dan `android/BUILD_APK.md`.

Repositori ini privat untuk penggunaan pribadi.
