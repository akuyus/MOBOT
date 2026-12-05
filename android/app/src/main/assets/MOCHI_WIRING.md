PANDUAN WIRING MOBOT V2
Board utama: ESP32-C3 SuperMini
Tegangan logika: 3,3 V

1. OLED SSD1306 128 x 64 (I2C)
OLED VCC  -> ESP32-C3 3V3
OLED GND  -> ESP32-C3 GND
OLED SDA  -> ESP32-C3 GPIO0
OLED SCL  -> ESP32-C3 GPIO1

2. TFT ST7735S 0.96 inci 80 x 160 (SPI)
TFT GND       -> ESP32-C3 GND
TFT VCC       -> ESP32-C3 3V3
TFT SCL / SCK -> ESP32-C3 GPIO4
TFT SDA / MOSI-> ESP32-C3 GPIO6
TFT RES / RST -> ESP32-C3 GPIO3
TFT DC        -> ESP32-C3 GPIO5
TFT CS        -> ESP32-C3 GPIO7
TFT BLK       -> 3V3* (hanya jika sesuai spesifikasi modul)

Catatan:
- OLED memakai I2C; TFT memakai SPI. Label SCL/SDA pada TFT berarti clock/data SPI.
- Satukan GND ESP32, OLED, dan TFT.
- Pastikan modul TFT dan level logikanya kompatibel 3,3 V.
- Periksa urutan label pada board clone dan modul TFT sebelum menyolder.
- GPIO4, GPIO5, GPIO6, dan GPIO7 dipakai TFT.
- Firmware mengatur TFT dengan INITR_MINI160x80 dan orientasi landscape.
