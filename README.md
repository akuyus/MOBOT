# MOBOT — Mochi Robot v2.3 OLED + GPX

Aplikasi Android pribadi dan firmware ESP32-C3 untuk Mochi Robot dengan **satu layar OLED SSD1306 128×64**. TFT tidak digunakan.

## Tiga bagian utama

- **Ekspresi** — panel ekspresi lengkap, katalog wajah, mood, bar lapar/haus/capek, tombol makan/minum/bermain/istirahat, dan sakelar ON/OFF untuk kebutuhan serta mood otomatis.
- **Google Maps** — membuka Google Maps eksternal di HP.
- **Maps via GPX** — mengimpor file GPX, menampilkan pratinjau garis rute, mengikuti koordinat dengan GPS HP, dan mengirim arah kompas serta jarak ke titik berikutnya ke OLED.

## Wiring OLED

| OLED SSD1306 | ESP32-C3 SuperMini |
|---|---|
| VCC | 3V3 |
| GND | GND |
| SDA | GPIO0 |
| SCL | GPIO1 |

Periksa tegangan dan label pin sebelum menyolder.

## Mood dan kebutuhan

- Lapar +1 setiap 2 menit.
- Haus +1 setiap 90 detik.
- Capek naik saat Mochi terjaga dan turun 2 poin per menit ketika tidur.
- Setelah 3 menit tanpa interaksi, Mochi marah sampai pengguna berinteraksi kembali.
- Tombol **Beri makan**, **Beri minum**, **Ajak bermain**, dan **Istirahatkan** mengubah nilai/perilaku virtual.
- Sakelar **Kebutuhan & mood otomatis Mochi** ON/OFF menghentikan atau melanjutkan perubahan otomatis; nilai terakhir tetap disimpan.
- Semua nilai merupakan simulasi virtual, bukan pembacaan sensor biologis.

## AOD

Pada panel Layar dan Tidur, setel **Layar mati setelah tidur** ke 0 agar OLED selalu menyala. Saat tidur, OLED tetap diredupkan.

## Maps via GPX

Importer membaca `trkpt`, lalu `rtept`, dan menggunakan `wpt` sebagai fallback. Pratinjau GPX adalah garis rute offline tanpa peta jalan/ubin. GPS HP menentukan arah kompas dan jarak menuju titik rute berikutnya; ringkasannya dikirim ke OLED melalui API lokal.

Pelacakan GPS berjalan selama aplikasi berada di depan. Saat aplikasi pindah ke latar belakang atau layar terkunci, pembaruan GPS dijeda; buka kembali aplikasi untuk melanjutkan. Izin lokasi diminta ketika pengguna memulai pelacakan GPX.

## Google Maps eksternal

Google Maps mengelola navigasi di HP. MOBOT tidak membaca feed petunjuk belokan dari intent pembuka Google Maps.

## Koneksi

ESP32 membuat hotspot `Mochi-XXXX` di `192.168.4.1`; sandi bawaan `mochi1234` jika belum diubah. Sambungkan HP ke hotspot tersebut untuk kontrol lokal.

## Build dan pemasangan

Workflow **Build MOBOT** berjalan melalui GitHub Actions pada push ke `main`. Unduh artifact `MOBOT-debug-apk` dari run terbaru yang sukses. APK dipasang pada Android, bukan iPhone.

Build CI bukan pengujian hardware. Uji OLED, hotspot, tombol, mood, GPS GPX, dan Google Maps pada perangkat sebenarnya.
