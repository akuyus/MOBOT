# Mochi Robot v2 — wiring and validation notes

## TFT ST7735S 0.96 inch 80x160 SPI (front label from user photo)

| TFT pin | ESP32-C3 SuperMini |
|---|---|
| GND | GND |
| VCC | 3V3 (check module regulator/spec; use 3V3 for this wiring) |
| SCL | GPIO6 (SPI SCK) |
| SDA | GPIO7 (SPI MOSI) |
| RES | GPIO3 |
| DC | GPIO5 |
| CS | GPIO10 |
| BLK | 3V3 to keep backlight on; do not drive from GPIO without checking current |

## Existing OLED SSD1306 I2C

| OLED pin | ESP32-C3 SuperMini |
|---|---|
| VCC | 3V3 |
| GND | GND |
| SDA | GPIO0 |
| SCL | GPIO1 |

The firmware initializes the TFT with `INITR_MINI160x80` and rotation 0 so the Adafruit driver keeps its 160x80 landscape coordinate space. TFT SCL/SDA are SPI clock/data, not I2C.

## Firmware dependencies

- ESP32 Arduino core 3.x
- Adafruit GFX Library
- Adafruit ST7735 and ST7789 Library
- Adafruit SSD1306
- Adafruit BusIO (normally installed as dependency)

Board: ESP32C3 Dev Module; USB CDC On Boot: Enabled.

## Navigation architecture status

Firmware accepts URL-encoded POST fields at `/api/nav`: `state`, `maneuver`, `distance`, `road`, `instruction`. The current Android source can send manual test instructions and launch Google Maps directions. Automatic live maneuver forwarding requires Google's Navigation SDK for Android, an enabled Google Cloud project, a restricted API key, and billing configuration.