# MOBOT v2 — Wiring (sesuai firmware final)

## OLED SSD1306 128×64 I²C

| Pin OLED | ESP32-C3 SuperMini |
|---|---|
| VCC | 3V3 |
| GND | GND |
| SDA | GPIO0 |
| SCL | GPIO1 |

## TFT ST7735S 0.96 inci 80×160 SPI

Urutan label modul: `GND VCC SCL SDA RES DC CS BLK`.

| Pin TFT | ESP32-C3 SuperMini |
|---|---|
| GND | GND |
| VCC | 3V3 |
| SCL / SCK | GPIO4 |
| SDA / MOSI | GPIO6 |
| RES / RST | GPIO3 |
| DC | GPIO5 |
| CS | GPIO7 |
| BLK | 3V3* |

Firmware memakai `INITR_MINI160x80` dan `tft.setRotation(1)` untuk orientasi landscape 160×80. SCL/SDA pada modul TFT adalah clock/data SPI, bukan I²C.

*Hubungkan BLK ke 3V3 hanya jika sesuai spesifikasi modul. Pastikan modul dan logika TFT menerima 3.3 V. Periksa pinout clone board sebelum menyolder. GPIO4/5/6/7 dipakai TFT sehingga debug JTAG eksternal pada pin tersebut tidak dapat digunakan bersamaan.

## Library firmware

- ESP32 Arduino core 3.x
- Adafruit GFX Library
- Adafruit ST7735 and ST7789 Library
- Adafruit SSD1306
- Adafruit BusIO (dependensi Adafruit)

## Endpoint navigasi

Firmware menerima POST URL-encoded ke `/api/nav` dengan field `state`, `maneuver`, `distance`, `road`, dan `instruction`. Aplikasi Android meneruskan petunjuk turn-by-turn dari Google Navigation SDK. ESP32 Access Point lokal tidak memberi internet; ponsel tetap memerlukan koneksi data/GPS.
