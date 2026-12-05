# Mochi Buddy — Robot Companion (MOBOT) v2.6.0

**Mochi Buddy** adalah aplikasi pendamping untuk robot Mochi berbasis ESP32-C3. Aplikasi Android ini menggabungkan katalog ekspresi OLED, perawatan mood virtual, dashboard koneksi, dan navigasi GPX dalam satu tempat.

Profil perangkat: **ESP32-C3 SuperMini + satu OLED SSD1306 128×64 I²C**. Tidak menggunakan TFT.

## Fitur aplikasi

- **Galeri ekspresi** — 27 ekspresi bawaan firmware, ekspresi acak, mode mengantuk/tidur, serta pilihan favorit dan riwayat ekspresi terakhir.
- **Favorit lokal** — tandai ekspresi dengan ikon bintang. Daftar favorit dan ekspresi terakhir disimpan di HP, tidak dikirim ke server.
- **Jurnal Mochi** — catatan lokal berisi aktivitas ekspresi, favorit, dan timer istirahat terakhir. Maksimal 12 entri ditampilkan/dipertahankan.
- **Timer istirahat** — pilihan 5, 10, atau 15 menit dengan hitung mundur di dalam aplikasi. Timer ini bukan alarm latar belakang terjadwal; biarkan aplikasi tetap aktif.
- **Kebutuhan dan mood** — simulasi lapar, haus, capek, kemarahan karena idle, serta tindakan makan/minum/bermain/istirahat.
- **Dashboard robot** — saat tombol uji koneksi digunakan, aplikasi membaca versi firmware, fase, ekspresi aktif, antrean, SSID, jumlah klien Wi-Fi, dan kebutuhan dari endpoint lokal.
- **Google Maps** — membuka aplikasi Google Maps eksternal di HP.
- **Maps via GPX** — impor file GPX, pratinjau jejak offline, pelacakan GPS foreground, dan pengiriman arah kompas serta jarak ke titik berikutnya ke OLED.
- **Profil dan perangkat** — ringkasan fungsi dan wiring dapat dibuka dari kartu profil aplikasi.

## Identitas aplikasi

Nama launcher: **Mochi Buddy**  
Deskripsi: *Pendamping robot Mochi untuk ekspresi OLED, perawatan virtual, koneksi ESP32-C3, dan petualangan GPX.*

Favorit, ekspresi terakhir, dan jurnal disimpan lokal pada HP. Aplikasi tidak memerlukan akun atau server cloud.

## Wiring OLED

| OLED SSD1306 | ESP32-C3 SuperMini |
|---|---|
| VCC | 3V3 |
| GND | GND |
| SDA | GPIO0 |
| SCL | GPIO1 |

Periksa tegangan dan label pin sebelum menyolder.

## Mood dan kebutuhan

- Lapar bertambah 1 poin setiap 2 menit.
- Haus bertambah 1 poin setiap 90 detik.
- Capek naik saat Mochi terjaga dan turun 2 poin per menit ketika tidur.
- Setelah 3 menit tanpa interaksi, Mochi marah sampai pengguna berinteraksi kembali.
- Sakelar **Kebutuhan & mood otomatis Mochi** ON/OFF menghentikan atau melanjutkan perubahan otomatis; nilai terakhir tetap disimpan.
- Semua nilai merupakan simulasi virtual, bukan pembacaan sensor biologis.

## AOD

Pada panel Layar dan Tidur, setel **Layar mati setelah tidur** ke 0 agar OLED selalu menyala. Saat tidur, OLED tetap diredupkan.

## Maps via GPX

Importer membaca `trkpt`, lalu `rtept`, dan menggunakan `wpt` sebagai fallback. Pratinjau GPX adalah garis rute offline tanpa peta jalan/ubin. GPS HP menentukan arah kompas dan jarak menuju titik rute berikutnya; ringkasannya dikirim ke OLED melalui API lokal.

Pelacakan GPS berjalan selama aplikasi berada di depan. Saat aplikasi pindah ke latar belakang atau layar terkunci, pembaruan GPS dijeda; buka kembali aplikasi untuk melanjutkan. Izin lokasi diminta ketika pengguna memulai pelacakan GPX.

## Google Maps eksternal

Google Maps mengelola navigasi di HP. Mochi Buddy tidak membaca feed petunjuk belokan dari intent pembuka Google Maps.

## Koneksi

ESP32 membuat hotspot `Mochi-XXXX` di `192.168.4.1`; sandi bawaan `mochi1234` jika belum diubah. Sambungkan HP ke hotspot tersebut untuk kontrol lokal.

## Build dan pemasangan

Workflow **Build MOBOT** berjalan melalui GitHub Actions pada push ke `main`. Unduh artifact `MOBOT-debug-apk` dari run terbaru yang sukses. APK dipasang pada Android, bukan iPhone.

Build CI bukan pengujian hardware. Uji OLED, hotspot, tombol, mood, GPS GPX, timer, dan Google Maps pada perangkat sebenarnya.
