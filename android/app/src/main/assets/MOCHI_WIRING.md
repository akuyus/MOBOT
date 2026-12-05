WIRING MOCHI ROBOT — OLED SAJA
Board utama: ESP32-C3 SuperMini
Layar: OLED SSD1306 128 × 64 (I²C)
Tegangan: 3,3 V

OLED VCC  -> ESP32-C3 3V3
OLED GND  -> ESP32-C3 GND
OLED SDA  -> ESP32-C3 GPIO0
OLED SCL  -> ESP32-C3 GPIO1

Catatan:
- Firmware ini memakai satu layar OLED; TFT tidak digunakan.
- Satukan GND OLED dan ESP32-C3.
- Pastikan modul kompatibel dengan 3,3 V sebelum menyambungkan.
- Firmware mencoba alamat I²C 0x3C dan 0x3D.

Koneksi HP:
- Sambungkan Android ke hotspot Mochi-XXXX.
- Alamat robot 192.168.4.1, sandi bawaan mochi1234 jika belum diubah.
- Pilih tetap terhubung meski jaringan Wi-Fi tidak memiliki internet.
