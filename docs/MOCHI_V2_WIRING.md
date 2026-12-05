# MOBOT — Wiring OLED

Board: **ESP32-C3 SuperMini**. Robot memakai satu layar **OLED SSD1306 128×64 I²C**; TFT tidak digunakan.

| Pin OLED | Pin ESP32-C3 |
|---|---|
| VCC | 3V3 |
| GND | GND |
| SDA | GPIO0 |
| SCL | GPIO1 |

Gunakan catu 3,3 V yang sesuai dan satukan GND. Periksa urutan label modul dan board clone sebelum menyolder. Firmware mencoba alamat I²C 0x3C dan 0x3D.

## Kebutuhan virtual Mochi
- Lapar bertambah 1 poin tiap 2 menit.
- Haus bertambah 1 poin tiap 90 detik.
- Capek bertambah saat terjaga dan berkurang 2 poin per menit saat tidur.
- Diam tanpa interaksi selama 3 menit membuat Mochi marah sampai pengguna menyentuh tombol, memainkan ekspresi, memberi makan/minum, atau mengajaknya bermain.
- Bar dan tombol rawat muncul pada panel OLED di aplikasi.
- Nilai kebutuhan tersimpan pada Preferences ESP32; semuanya simulasi virtual, bukan data dari sensor fisik.

## Wi-Fi lokal
Hotspot `Mochi-XXXX`, alamat `192.168.4.1`, sandi bawaan `mochi1234` jika belum diubah. Sambungkan ponsel ke hotspot tersebut untuk mengirim kontrol lokal.