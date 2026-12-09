# Build APK MOBOT 2.3 OLED + GPX

Workflow `.github/workflows/build.yml` membangun APK Android dan mengompilasi firmware ESP32-C3 pada push ke `main` atau saat dijalankan manual.

## Tiga bagian utama
1. **Ekspresi** — katalog wajah, mood, bar lapar/haus/capek, tombol makan/minum/bermain/istirahat, dan sakelar ON/OFF kebutuhan otomatis.
2. **Google Maps** — membuka Google Maps eksternal di HP.
3. **Maps via GPX** — memilih file GPX, pratinjau garis rute offline, GPS foreground, serta arah dan jarak ke titik selanjutnya yang dikirim ke OLED.

## Wiring
OLED SSD1306 128×64: VCC→3V3, GND→GND, SDA→GPIO0, SCL→GPIO1. TFT tidak dipakai.

## Sistem kebutuhan
Lapar naik +1 setiap 2 menit, haus +1 setiap 90 detik, capek naik saat terjaga dan turun saat tidur. Setelah 3 menit tanpa interaksi, Mochi menampilkan ekspresi marah. Sakelar ON/OFF menghentikan atau melanjutkan perubahan otomatis.

## Maps GPX
Importer membaca `trkpt`, `rtept`, lalu `wpt` bila tidak ada track/route. Pratinjau adalah garis rute offline, bukan peta jalan. GPS diperbarui ketika aplikasi berada di depan; saat aplikasi berada di latar belakang atau layar terkunci, pelacakan dijeda dan dilanjutkan ketika aplikasi dibuka kembali. Izin lokasi diminta ketika mulai mengikuti GPX.

## Deep Sleep

Panel dashboard menyediakan durasi tidur 60 detik–60 menit dan tombol **Sleep sekarang**. ESP32-C3 akan memutus Wi-Fi/OLED, lalu bangun kembali melalui timer. Saat tidur, HP tidak dapat mengontrol robot. Tombol BOOT GPIO9 tidak dapat membangunkan chip dari Deep Sleep; gunakan reset/daya untuk bangun lebih cepat.

**Bypass Charging** tetap OFF dan dikunci di panel. Firmware tidak mempunyai koneksi kendali IC charger, sehingga panel tidak mengubah jalur pengisian fisik.

## Unduh APK
1. Buka https://github.com/akuyus/MOBOT/actions
2. Pilih run **Build MOBOT** terbaru.
3. Pastikan job Android dan ESP32-C3 sukses.
4. Unduh artifact **MOBOT-debug-apk** (ZIP), ekstrak, dan pasang `app-debug.apk` di Android.

Build CI belum menguji perangkat fisik. Uji OLED, GPX/GPS, dan navigasi eksternal pada HP serta robot sebenarnya.
