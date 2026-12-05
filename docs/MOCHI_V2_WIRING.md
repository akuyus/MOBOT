# MOBOT v2 — Wiring dan koneksi

Board utama: **ESP32-C3 SuperMini**. Semua sinyal logika memakai 3,3 V.

## OLED SSD1306 128×64 (I²C)

| Pin OLED | ESP32-C3 SuperMini |
|---|---|
| VCC | 3V3 |
| GND | GND |
| SDA | GPIO0 |
| SCL | GPIO1 |

## TFT ST7735S 0.96 inci 80×160 (SPI)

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

Firmware menggunakan `INITR_MINI160x80` dan `tft.setRotation(1)` untuk orientasi landscape 160×80. Pin berlabel SCL/SDA pada modul TFT merupakan clock/data SPI, bukan I²C.

*Hubungkan BLK ke 3V3 hanya jika sesuai spesifikasi modul. Pastikan modul dan logika TFT menerima 3,3 V. Satukan GND semua modul. Periksa pinout clone board dan label modul sebelum menyolder. GPIO4/5/6/7 sudah digunakan TFT.

## Koneksi lokal

- ESP32 membuat hotspot `Mochi-XXXX` dengan alamat `192.168.4.1`.
- Sandi bawaan: `mochi1234`, kecuali diubah di panel kontrol.
- Sambungkan HP ke hotspot Mochi dan pilih tetap terhubung walau tanpa internet.
- HP yang tersambung harus memperoleh alamat pada jaringan `192.168.4.x`.

## API yang dipakai aplikasi

- `GET /` — panel pengaturan OLED lengkap.
- `GET /api/info`, `GET /api/efek`, `GET /api/pengaturan`.
- `POST /api/pengaturan`, `POST /api/main`, `POST /api/aksi`.
- `POST /api/wifi`, `POST /api/reset`, `POST /api/nav`.

Build firmware tidak menjamin pengujian pada perangkat keras. Uji semua layar dan koneksi setelah upload.
