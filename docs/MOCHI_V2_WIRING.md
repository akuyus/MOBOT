# MOBOT — Wiring OLED dan tiga bagian aplikasi

Board: **ESP32-C3 SuperMini**. Robot memakai satu layar **OLED SSD1306 128×64 I²C**; TFT tidak digunakan.

| Pin OLED | Pin ESP32-C3 |
|---|---|
| VCC | 3V3 |
| GND | GND |
| SDA | GPIO0 |
| SCL | GPIO1 |

Gunakan catu 3,3 V yang sesuai dan satukan GND. Periksa urutan label modul dan board clone sebelum menyolder. Firmware mencoba alamat I²C 0x3C dan 0x3D.

## Tiga bagian aplikasi

1. **Ekspresi** — katalog ekspresi, mood, bar lapar/haus/capek, tombol makan/minum/bermain/istirahat, dan sakelar ON/OFF sistem kebutuhan.
2. **Google Maps** — membuka Google Maps eksternal di HP.
3. **Maps via GPX** — impor file GPX, pratinjau garis rute lokal, pelacakan GPS HP, arah kompas serta jarak ke titik berikutnya dikirim ke OLED.

## Kebutuhan virtual Mochi

- Lapar bertambah 1 poin tiap 2 menit.
- Haus bertambah 1 poin tiap 90 detik.
- Capek bertambah saat terjaga dan berkurang 2 poin per menit saat tidur.
- Diam tanpa interaksi selama 3 menit membuat Mochi marah sampai pengguna berinteraksi.
- Sakelar OFF membekukan kenaikan kebutuhan dan mood marah otomatis; nilai terakhir tetap tersimpan.
- Bar dan tombol rawat merupakan simulasi virtual, bukan data dari sensor fisik.

## Maps via GPX

Importer membaca track point (`trkpt`), route point (`rtept`), dan fallback waypoint (`wpt`). Pratinjau berupa garis rute offline tanpa peta jalan. GPS diperbarui saat aplikasi berada di depan; ketika aplikasi pindah ke latar belakang atau layar terkunci, pembaruan dijeda dan dilanjutkan ketika aplikasi dibuka lagi.

Izin lokasi diminta ketika tombol **Mulai Ikuti GPX** ditekan, bukan saat aplikasi pertama kali dibuka.

## Wi-Fi lokal

Hotspot `Mochi-XXXX`, alamat `192.168.4.1`, sandi bawaan `mochi1234` jika belum diubah. Sambungkan HP ke hotspot tersebut untuk kontrol lokal.


## RTC, alarm, dan getaran (firmware v2.3)

Komponen tambahan memakai pin yang tidak mengubah OLED, BOOT, maupun LED bawaan:

| Komponen | Sambungan |
|---|---|
| DS3231 VCC | 3V3 |
| DS3231 GND | GND |
| DS3231 SDA | GPIO0 (bus OLED yang sama) |
| DS3231 SCL | GPIO1 (bus OLED yang sama) |
| DS3231 INT/SQW | GPIO3, active-low; pull-up eksternal ke 3V3 |
| TTP223 VCC/GND | 3V3/GND |
| TTP223 OUT | GPIO4, active-high; hanya untuk stop alarm |
| Driver MOSFET motor | Gate ke GPIO5, source ke GND, drain ke negatif motor |
| Motor positif | Rel tegangan motor sesuai datasheet, bukan GPIO |

Motor getar **tidak boleh** dipasang langsung ke GPIO. Gunakan MOSFET logic-level dan diode flyback yang sesuai dengan jenis motor. Satukan GND rangkaian logika dan driver.

Alamat RTC DS3231 adalah 0x68 dan berbagi bus I²C dengan OLED. Firmware memeriksa RTC tanpa menghentikan operasi OLED/Wi-Fi jika RTC tidak tersambung.

### Batas firmware saat ini

Firmware v2.3 menyediakan sinkronisasi jam, sampai 8 slot alarm mingguan/sekali jalan, penyimpanan jadwal ke NVS, interrupt RTC, getaran, dan penghentian melalui TTP223. Audio, upload ringtone, dan Deep Sleep belum diaktifkan pada tahap ini. Lihat `FIRMWARE_API.md` untuk kontrak endpoint.
