# MOBOT — Mochi Robot v2.2 OLED Pet

Aplikasi Android pribadi dan firmware ESP32-C3 untuk Mochi Robot dengan satu layar OLED SSD1306 128×64.

## Mode aplikasi
- **Navigasi** — tujuan dibuka di Google Maps eksternal pada HP.
- **Kontrol OLED** — katalog ekspresi, bar lapar/haus/capek, tombol beri makan/minum, ajak bermain, istirahat, mood otomatis, kecerahan, dan AOD.
- **Wiring & Kode** — panduan satu layar OLED serta firmware lengkap disertakan dalam APK.

## Wiring OLED
| OLED SSD1306 | ESP32-C3 SuperMini |
|---|---|
| VCC | 3V3 |
| GND | GND |
| SDA | GPIO0 |
| SCL | GPIO1 |

Periksa tegangan modul dan label pin sebelum menyolder.

## Kebutuhan virtual
- Lapar +1 setiap 2 menit.
- Haus +1 setiap 90 detik.
- Capek naik ketika terjaga dan turun 2 poin per menit ketika tidur.
- Setelah 3 menit tidak ada interaksi, Mochi menampilkan mood marah sampai pengguna berinteraksi kembali.
- Tombol beri makan/minum mengurangi kebutuhan sebesar 70 poin; ajak bermain memicu ekspresi senang; istirahat membuat Mochi tidur.
- Aktif/nonaktifkan sistem otomatis lewat sakelar **Kebutuhan & mood otomatis Mochi**.
- Semua nilai adalah simulasi virtual, bukan pengukuran sensor biologis.

## AOD
Pada panel Layar dan Tidur, setel **Layar mati setelah tidur** ke 0 agar OLED selalu menyala. Saat tidur, OLED tetap diredupkan.

## Koneksi
ESP32 membuat hotspot `Mochi-XXXX` dengan alamat `192.168.4.1`; sandi bawaan `mochi1234` jika belum diubah. HP perlu tersambung ke hotspot itu untuk mengendalikan robot.

## Google Maps
Google Maps eksternal mengelola rute di HP. Google Maps tidak mengirim petunjuk belokan otomatis ke OLED.

## Build
Workflow **Build MOBOT** berjalan melalui GitHub Actions pada push ke `main`. Unduh artifact `MOBOT-debug-apk` dari run terbaru yang sukses. APK dipasang pada Android, bukan iPhone.

Build CI bukan pengujian hardware. Uji OLED, ESP32-C3, Wi-Fi lokal, dan kontrol aplikasi pada perangkat sebenarnya.
