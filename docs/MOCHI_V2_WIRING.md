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


## RTC, alarm, audio, dan Deep Sleep (firmware v2.4)

Komponen tambahan memakai pin yang tidak mengubah OLED, BOOT, maupun LED bawaan:

| Komponen | Sambungan |
|---|---|
| DS3231 VCC | 3V3 |
| DS3231 GND | GND |
| DS3231 SDA | GPIO0 (bus OLED yang sama) |
| DS3231 SCL | GPIO1 (bus OLED yang sama) |
| DS3231 INT/SQW | GPIO3, active-low; pull-up eksternal ke 3V3; tombol wake manual paralel ke GND |
| TTP223 VCC/GND | 3V3/GND |
| TTP223 OUT | GPIO4, active-high; hanya untuk stop alarm |
| Driver MOSFET motor | Gate ke GPIO5, source ke GND, drain ke negatif motor |
| Motor positif | Rel tegangan motor sesuai datasheet, bukan GPIO |

Motor getar **tidak boleh** dipasang langsung ke GPIO. Gunakan MOSFET logic-level dan diode flyback yang sesuai dengan jenis motor. Satukan GND rangkaian logika dan driver.

Alamat RTC DS3231 adalah 0x68 dan berbagi bus I²C dengan OLED. Firmware memeriksa RTC tanpa menghentikan operasi OLED/Wi-Fi jika RTC tidak tersambung.

### Batas firmware saat ini

Firmware v2.4 menyediakan RTC, 8 slot alarm, kontrol suara/getar, katalog dan upload WAV, serta Deep Sleep dengan wake RTC/tombol GPIO3. Fitur ini tetap memerlukan pengujian rangkaian dan perangkat fisik. Lihat `FIRMWARE_API.md` untuk kontrak endpoint.

## Audio MAX98357A dan ringtone

| Komponen | Sambungan |
|---|---|
| MAX98357A VIN | Rel SYS 3,3–5 V sesuai rancangan daya dan datasheet |
| MAX98357A GND | GND bersama |
| MAX98357A BCLK | GPIO6 |
| MAX98357A LRC/WS | GPIO7 |
| MAX98357A DIN | GPIO10 |
| Speaker | Di antara OUT+ dan OUT− MAX98357A saja |

**Penting:** output MAX98357A adalah BTL. Jangan menyambungkan salah satu kabel speaker ke GND. Tempatkan kapasitor bypass dekat VIN/GND amplifier. Jauhkan jalur speaker dan boost dari jalur I²C OLED/RTC. Gunakan speaker 8 Ω yang sesuai dengan daya dan ruang casing.

### Format file ringtone
- WAV PCM, mono, 16-bit, 16.000 Hz
- Maksimal 420 KB per file
- Bawaan: Mochi Bell, Soft Rise, Pixel Pulse
- File pengguna disimpan dalam LittleFS; ukuran partisi harus dipastikan pada board sebelum mengaktifkan upload.

## Wake Deep Sleep dan deteksi charger

| Jalur | Sambungan |
|---|---|
| Tombol wake manual | Tombol momentary antara GPIO3 dan GND |
| DS3231 INT/SQW | Tetap GPIO3; active-low |
| Pull-up GPIO3 | 10 kΩ ke 3V3 jika modul DS3231 tidak menyediakannya |
| USB charger IN | Masuk ke pembagi resistor terpisah, bukan langsung GPIO |
| Pembagi atas | 82 kΩ dari input charger 5 V ke GPIO21 |
| Pembagi bawah | 100 kΩ dari GPIO21 ke GND |
| GPIO21 | Input charger sense, dengan pulldown |

Tombol wake manual dipasang paralel dengan output open-drain INT/SQW DS3231 pada GPIO3. Saat Deep Sleep, level LOW dari salah satu sumber akan membangunkan ESP32-C3. TTP223 tetap khusus menghentikan alarm dan tidak dipakai untuk wake.

Dengan pembagi 82 kΩ/100 kΩ, 5 V nominal menjadi sekitar 2,75 V pada GPIO21. Jangan menghubungkan 5 V langsung ke GPIO. Pastikan pengukuran tegangan maksimum, pin GPIO21, dan arah jalur charger pada revisi SuperMini milikmu sebelum menyolder. Pada banyak SuperMini, GPIO21 juga merupakan UART0 TX; gunakan USB CDC untuk Serial debug.

**Pemisahan port:** input charger BQ25185 dan USB-C pemrograman SuperMini memiliki fungsi berbeda. Jangan memasukkan 5 V boost ke pin 5V bersamaan dengan USB-C pemrograman tanpa isolasi jalur VBUS.
