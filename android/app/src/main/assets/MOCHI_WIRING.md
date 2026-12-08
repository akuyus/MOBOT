WIRING MOBOT — SATU LAYAR OLED
Board utama: ESP32-C3 SuperMini
Layar: OLED SSD1306 128 × 64 (I²C)
Tegangan: 3,3 V

OLED VCC  -> ESP32-C3 3V3
OLED GND  -> ESP32-C3 GND
OLED SDA  -> ESP32-C3 GPIO0
OLED SCL  -> ESP32-C3 GPIO1

Catatan:
- Firmware ini memakai satu layar OLED. TFT tidak digunakan.
- Satukan GND OLED dan ESP32-C3.
- Pastikan modul kompatibel dengan 3,3 V sebelum menyambungkan.
- Firmware mencoba alamat I²C 0x3C dan 0x3D.

Koneksi HP:
- Sambungkan Android ke hotspot Mochi-XXXX.
- Alamat robot 192.168.4.1, sandi bawaan mochi1234 jika belum diubah.
- Pilih tetap terhubung meski jaringan Wi-Fi tidak memiliki internet.

Tiga bagian aplikasi:
1. EKSPRESI — katalog wajah, bar lapar/haus/capek, tombol rawat, sakelar otomatis.
2. GOOGLE MAPS — membuka Google Maps eksternal pada HP.
3. MAPS VIA GPX — impor rute GPX dan kirim arah/jarak ke OLED.


## RTC, alarm, dan getaran (firmware v2.3)

| Komponen | ESP32-C3 SuperMini |
|---|---|
| DS3231 SDA/SCL | GPIO0/GPIO1 (berbagi bus OLED) |
| DS3231 INT/SQW | GPIO3, active-low |
| TTP223 OUT | GPIO4, active-high; hanya stop alarm |
| Driver MOSFET motor getar | GPIO5 |
| OLED SDA/SCL | GPIO0/GPIO1, tetap |
| BOOT / LED onboard | GPIO9 / GPIO8, tetap |

Gunakan MOSFET untuk motor getar, jangan hubungkan motor langsung ke GPIO. Audio dan Deep Sleep belum tersedia pada firmware v2.3.

## Audio MAX98357A
| MAX98357A | ESP32-C3 SuperMini |
|---|---|
| BCLK | GPIO6 |
| LRC/WS | GPIO7 |
| DIN | GPIO10 |
| VIN/GND | Rel SYS sesuai rangkaian daya / GND |

Speaker hanya dihubungkan antara OUT+ dan OUT− (BTL), bukan ke GND.
