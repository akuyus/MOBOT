# Build APK MOBOT 3.2.0 — Android + ESP32-C3

Workflow `.github/workflows/build.yml` menjalankan pemeriksaan kode, membangun APK Android, menguji kompatibilitas Android 11 (API 30), dan mengompilasi firmware ESP32-C3. Workflow berjalan pada pull request ke `main`, push ke `main`, atau saat dijalankan manual.

## Empat bagian utama aplikasi
1. **Ekspresi & Mochi Buddy** — galeri 40 ekspresi aktif, favorit, riwayat ekspresi, reaksi acak kontekstual, kebutuhan virtual, dan timer istirahat.
2. **Google Maps** — membuka Google Maps eksternal; MOBOT dapat merekam riwayat perjalanan di foreground selama izin lokasi diberikan.
3. **Maps via GPX** — impor file GPX, pratinjau garis rute offline, pelacakan saat aplikasi aktif, dan pengiriman arah/jarak ke titik berikutnya ke OLED.
4. **Riwayat** — daftar perjalanan yang disimpan lokal di HP dan dibersihkan setelah masa retensi 30 hari.

## Wiring OLED
OLED SSD1306 128×64: VCC→3V3, GND→GND, SDA→GPIO0, SCL→GPIO1. TFT tidak digunakan.

## Deep Sleep dan pengisian daya
Durasi Deep Sleep dapat dipilih dari 60 detik sampai 60 menit. Saat perintah Sleep dikonfirmasi, ESP32-C3 mematikan Wi-Fi dan layar OLED, lalu timer membangunkan chip kembali. Selama tidur, aplikasi tidak dapat mengontrol robot. Tombol BOOT GPIO9 tidak menjadi sumber wake-up pada konfigurasi pin ini; reset atau sambungkan ulang daya untuk membangunkan lebih cepat.

**Bypass Charging tetap OFF dan dikunci.** Firmware tidak mempunyai sambungan kendali IC charger, sehingga label OFF di aplikasi tidak memutus atau mengubah jalur pengisian fisik.

## Build dan pengujian
- Pemeriksaan statis proyek melalui `python3 tests_static.py`.
- Build APK debug melalui `:app:assembleDebug`.
- Uji instrumentation di emulator Android 11 / API 30.
- Kompilasi firmware untuk ESP32-C3.

Build CI tidak menggantikan uji hardware. Setelah pemasangan, uji koneksi Wi-Fi, OLED, tombol, Deep Sleep/timer wake, GPX/GPS, dan Google Maps pada HP serta robot sebenarnya.

## Mengunduh APK
1. Buka https://github.com/akuyus/MOBOT/actions
2. Pilih run **Build MOBOT** yang sukses.
3. Buka artifact **MOBOT-debug-apk** dan unduh ZIP.
4. Ekstrak ZIP, lalu pasang `app-debug.apk` di Android.
