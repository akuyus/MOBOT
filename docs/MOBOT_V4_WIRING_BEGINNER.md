# MOBOT v4 — Panduan Wiring Pemula

Board utama: ESP32-C3 SuperMini.
Layar: OLED SSD1306 128×64 I²C.
Baterai: 1S Li-ion/LiPo 1200 mAh (3,7 V nominal; 4,2 V penuh).
Dokumen ini adalah rancangan pin awal. Periksa label board clone dan varian modul sebelum menyolder.

> **Jangan hubungkan baterai dulu.** Rakit sambungan logika tanpa baterai, cek kontinuitas/GND dan tegangan regulator dengan multimeter, lalu nyalakan dari USB 5 V yang current-limited.

## 1. Daftar modul

- TTP223 capacitive touch sensor, dipakai sebagai tombol sentuh.
- DS3231 RTC module dengan pin INT/SQW.
- MAX98357A I²S amplifier breakout.
- Speaker 4 Ω 3 W (atau 8 Ω jika ingin volume lebih rendah).
- MicroSD SPI module yang benar-benar mendukung logika 3,3 V.
- BQ24074 charger breakout dengan power-path OUT.
- Buck-boost regulator 3,3 V (misalnya modul berbasis TPS63020, output tetap 3,3 V dan mampu menangani peak current ESP32).
- Pack Li-ion 1S dengan protection PCM. NTC mengikuti ketentuan baterai dan breakout charger.

## 2. Peta pin ESP32-C3 SuperMini

| Modul / sinyal | Pin modul | ESP32-C3 |
|---|---|---|
| OLED SSD1306 | SDA | GPIO0 |
| OLED SSD1306 | SCL | GPIO1 |
| OLED SSD1306 | VCC | 3V3 |
| OLED SSD1306 | GND | GND |
| DS3231 RTC | SDA | GPIO0 (berbagi I²C dengan OLED) |
| DS3231 RTC | SCL | GPIO1 (berbagi I²C dengan OLED) |
| DS3231 RTC | VCC | 3V3 |
| DS3231 RTC | GND | GND |
| DS3231 RTC | INT/SQW | GPIO4 melalui pull-up 10 kΩ ke 3V3 |
| TTP223 | VCC | 3V3 |
| TTP223 | GND | GND |
| TTP223 | OUT/Q | GPIO3 |
| MAX98357A | BCLK | GPIO5 |
| MAX98357A | LRC/WS | GPIO6 |
| MAX98357A | DIN | GPIO7 |
| MAX98357A | VIN | 3V3 (gunakan rail regulator yang stabil) |
| MAX98357A | GND | GND |
| Speaker | SPK+ | MAX98357A SPK+ |
| Speaker | SPK− | MAX98357A SPK− |
| MicroSD SPI | SCK | GPIO20 |
| MicroSD SPI | MOSI/DI | GPIO21 |
| MicroSD SPI | MISO/DO | GPIO2 |
| MicroSD SPI | CS | GPIO10 |
| MicroSD SPI | VCC | 3V3 |
| MicroSD SPI | GND | GND |

Pin GPIO20/21 dipakai untuk SPI SD khusus; pada konfigurasi Arduino yang memakai USB CDC, jangan memetakan Serial debug ke UART GPIO20/21.
GPIO2 adalah strapping pin: pasang pull-up 10 kΩ ke 3V3 dan pastikan MISO tidak ditarik LOW saat reset. Pasang pull-up 10 kΩ pada CS GPIO10 agar SD tidak terpilih saat boot. Jika breakout SD memiliki level-shifter/resistor divider yang memberi level 5 V ke ESP32, jangan gunakan modul tersebut.

GPIO8 LED bawaan dan GPIO9 tombol BOOT tetap tidak dipakai untuk modul eksternal. Hindari menarik GPIO2/GPIO8/GPIO9 ke level yang salah saat boot.

## 3. Pengaturan jumper TTP223

- Pilih **direct momentary mode**, bukan toggle mode.
- Pilih **active-high output**.
- Jika modul menyediakan pad Low Power/Fast Mode, pilih low-power untuk pemakaian baterai.
- Hubungkan OUT/Q (bukan OPDO open-drain) ke GPIO3 kecuali skema breakout mensyaratkan konfigurasi pull-up yang berbeda.
- Jangan menyentuh sensor sekitar 0,5 detik setelah daya pertama kali masuk saat auto-calibration.
- GPIO3 termasuk kelompok RTC GPIO, sehingga dapat dipakai sebagai sumber bangun deep-sleep pada ESP32-C3.

## 4. I²C: OLED + RTC pada bus yang sama

OLED dan DS3231 boleh berbagi SDA GPIO0 dan SCL GPIO1. Keduanya memiliki alamat berbeda (OLED umumnya 0x3C; DS3231 0x68). Bila modul RTC/OLED sama-sama mempunyai pull-up I²C, jangan menumpuk terlalu banyak pull-up; ukur dan periksa bentuk gelombang bila bus tidak stabil.

INT/SQW DS3231 adalah keluaran open-drain aktif-rendah. Gunakan pull-up 10 kΩ ke 3V3 pada jalur GPIO4. Firmware harus menghapus flag alarm DS3231 setelah bangun agar pin INT kembali HIGH.

## 5. Audio lokal: MAX98357A

MAX98357A adalah amplifier I²S; ia tidak membaca MP3 sendiri. ESP32 membaca WAV/PCM dari MicroSD lalu mengirim data digital melalui BCLK, LRC dan DIN. Mulai dengan volume rendah.
Keluaran speaker bersifat bridge-tied-load. **Jangan menghubungkan SPK− ke GND dan jangan menyatukan terminal speaker dengan GND.** Gunakan speaker di antara SPK+ dan SPK−.

Spotify/aplikasi musik HP tidak dikirim ke modul MAX98357A. Speaker robot digunakan untuk alarm dan ringtone lokal; musik eksternal diputar HP/headphone sementara layar Mochi memakai ekspresi headphone.

## 6. Power path dan baterai

Urutan blok:

1. USB 5 V masuk ke IN BQ24074.
2. Baterai 1S terlindungi masuk ke BAT BQ24074.
3. OUT BQ24074 memberi suplai jalur sistem.
4. OUT masuk ke buck-boost 3,3 V.
5. Keluaran 3,3 V memberi daya ESP32-C3, OLED, RTC, TTP223, MicroSD dan MAX98357A.
6. GND seluruh modul disatukan.

BQ24074 mempunyai DPPM/power-path sehingga sistem dapat diberi daya dari adaptor saat baterai diisi; arus charge akan berkurang saat beban sistem memerlukan kapasitas input. Jangan sambungkan OUT ke pin 3V3 secara langsung. Set arus charge sesuai spesifikasi sel. Nilai 300 mA dapat dipakai sebagai titik awal hanya jika pabrikan baterai mengizinkan.

Pilih RTC coin cell dengan benar. Banyak modul DS3231 memiliki rangkaian pengisian untuk LIR2032; jangan pasang CR2032 non-rechargeable pada modul yang mengisi baterainya. Cocokkan jenis sel dengan rangkaian modul.

## 7. Pengujian bertahap

- [ ] ESP32 + OLED saja: layar dan ekspresi lama tetap berjalan.
- [ ] Tambahkan DS3231 di I²C: baca jam dan tanggal melalui Serial.
- [ ] Tambahkan TTP223: ukur OUT dengan multimeter; pastikan LOW saat idle dan HIGH saat disentuh.
- [ ] Tambahkan MAX98357A + speaker: uji nada pendek pada volume rendah.
- [ ] Tambahkan MicroSD: baca daftar file dan tes file WAV kecil.
- [ ] Uji alarm dengan jadwal 1–2 menit ke depan.
- [ ] Uji sentuhan saat alarm berbunyi.
- [ ] Uji deep-sleep dengan RTC dan TTP223; pastikan keduanya membangunkan MCU.
- [ ] Pasang power-path dan regulator setelah pengujian logika selesai.
- [ ] Uji arus sleep dan arus alarm dengan multimeter/USB power meter.

## 8. Bentuk fisik compact

Susunan yang disarankan:
- ESP32-C3 + OLED pada sisi depan.
- TTP223 ditempel di balik panel tipis plastik (bukan logam) agar area sentuh tetap peka.
- DS3231 + MicroSD + audio di belakang board, memakai kabel pendek.
- Speaker di sisi dengan lubang akustik; pisahkan dari mikrofon/sensor bila kelak ditambahkan.
- Baterai pipih di bagian belakang dengan isolasi Kapton/foam non-konduktif.
- Modul charger dan regulator diletakkan dekat port USB agar jalur arus tinggi pendek.

Jangan menekan, melubangi, atau menekuk pouch Li-ion. Dimensi akhir harus mengikuti ukuran aktual setiap breakout; lakukan mock-up karton sebelum membuat casing.


### Baterai cadangan DS3231
Periksa jenis baterai cadangan yang didukung breakout DS3231. Sebagian modul memiliki resistor/diode pengisi untuk sel **LIR2032 yang dapat diisi ulang**. Jangan memasang CR2032 non-rechargeable pada modul yang masih mengalirkan arus pengisian. Gunakan LIR2032 bila rangkaian pengisian memang disediakan, atau pilih breakout tanpa rangkaian charge jika ingin CR2032.

### Arus saat deep-sleep
Deep-sleep menonaktifkan CPU/Wi-Fi, tetapi tidak otomatis memutus seluruh beban. Regulator buck-boost, RTC, TTP223, MicroSD, OLED, dan amplifier dapat tetap mengambil arus. Untuk standby panjang, ukur arus total dan pertimbangkan load-switch untuk memutus rail OLED/SD/amplifier selama tidur. Jangan memakai angka arus deep-sleep chip sebagai estimasi seluruh robot.
