PANDUAN WIRING LENGKAP — MOCHI BUDDY / MOBOT
Board target: ESP32-C3 SuperMini
Display: 1 × OLED SSD1306 128×64, I²C
PENTING: Ada tiga profil firmware berbeda di repository. Pilih satu profil yang sama dengan firmware yang di-flash. JANGAN menggabungkan pin Profile 2.3 dengan Profile 2.4. PERHATIAN: Pin profile 2.3 dan 2.4 tidak boleh dicampur.

==================================================
0. SEBELUM MULAI
==================================================
1. Lepaskan USB dan baterai. Jangan memasang kabel ketika board masih bertegangan.
2. Pastikan nama pin pada board benar-benar GPIO/IO yang tertulis, bukan nomor urut fisik.
3. Siapkan multimeter untuk cek kontinuitas dan tegangan.
4. Semua modul yang berbagi rangkaian harus memiliki GND bersama dengan ESP32-C3.
5. Jangan pernah memasukkan 5V ke GPIO ESP32-C3 atau pin 3V3. Datasheet ESP32-C3 mencantumkan 3,6V sebagai batas maksimum absolut pin input; itu batas kerusakan, bukan target tegangan kerja. Gunakan level logika 3,3V.
6. Gunakan catu daya terpisah yang sesuai rating untuk speaker amplifier dan motor. Jangan mengambil arus motor/speaker dari pin 3V3 board.
7. Periksa datasheet/bentuk modul yang kamu miliki. Tegangan VIN tiap breakout bisa berbeda.

==================================================
1. KONEKSI UMUM — SEMUA PROFIL
==================================================
OLED SSD1306:
- OLED VCC  → ESP32-C3 3V3 (hanya jika modul mendukung 3,3V)
- OLED GND  → ESP32-C3 GND
- OLED SDA  → GPIO0
- OLED SCL  → GPIO1

Bus I²C bersama:
- Jika memasang DS3231, sambungkan SDA DS3231 ke GPIO0 yang sama dengan SDA OLED.
- Sambungkan SCL DS3231 ke GPIO1 yang sama dengan SCL OLED.
- VCC DS3231 → rel 3V3 hanya jika breakout DS3231 mendukung 3,3V.
- GND DS3231 → GND bersama.
- OLED dan DS3231 memakai bus I²C yang sama; keduanya tidak memerlukan GPIO SDA/SCL terpisah.
- Firmware mencoba alamat OLED 0x3C dan 0x3D. DS3231 umumnya memakai alamat 0x68.

Pin bawaan board:
- BOOT button onboard → GPIO9. Jangan menambah tombol eksternal ke jalur ini kecuali rancangan firmware menyuruhnya.
- LED biru onboard → GPIO8 (aktif LOW).
- Kedua pin bawaan tersebut bukan sambungan untuk memberi daya ke modul.

==================================================
2. PROFILE DASAR — FIRMWARE MOCHI v1.0 / PR #7
==================================================
Profil ini hanya memakai OLED, Wi-Fi lokal, tombol BOOT dan LED bawaan.
- OLED SDA/SCL → GPIO0/GPIO1 (lihat bagian 1).
- Tidak ada TTP223 eksternal.
- Tidak ada DS3231 eksternal.
- Tidak ada MAX98357A atau speaker eksternal.
- Tidak ada motor getar.
- Tidak ada charger-sense eksternal.
- Deep Sleep pada profil ini memakai timer. GPIO9/BOOT bukan sumber wake-up Deep Sleep.

Jangan memasang modul fitur Profile 2.3 atau 2.4 lalu menganggap firmware dasar dapat mengendalikannya.

==================================================
3. PROFILE MOBOT v2.3-touch-cloud — PR #5
==================================================
Gunakan hanya untuk firmware versi 2.3-touch-cloud.
Pin khusus:
- TTP223 OUT → GPIO3 (active HIGH).
- DS3231 INT/SQW → GPIO4 (active LOW).
- MAX98357A BCLK → GPIO5.
- MAX98357A LRC/LRCK/WS → GPIO6.
- MAX98357A DIN → GPIO7.
- OLED dan DS3231 SDA/SCL tetap berbagi GPIO0/GPIO1.
- BOOT onboard GPIO9 dan LED onboard GPIO8 tetap.

TTP223:
- VCC → 3V3 jika breakout mendukung 3,3V.
- GND → GND bersama.
- OUT → GPIO3.
- Output sensor aktif HIGH. Jaga kabel OUT tidak menyentuh 5V.

DS3231:
- VCC → tegangan yang didukung breakout (3V3 direkomendasikan bila kompatibel).
- GND → GND bersama.
- SDA → GPIO0; SCL → GPIO1.
- INT/SQW → GPIO4, active LOW. Firmware mengaktifkan pull-up internal.

MAX98357A:
- VIN → catu amplifier sesuai spesifikasi modul (banyak breakout menerima 5V; periksa modul).
- GND → GND bersama.
- BCLK → GPIO5; LRC/WS → GPIO6; DIN → GPIO7.
- Speaker dipasang hanya di antara OUT+ dan OUT− amplifier.
- IC MAX98357A sendiri menerima VDD 2,5–5,5V; rating VIN breakout bisa berbeda, jadi ikuti spesifikasi modul yang dipakai.
- Bypass supply di dekat amplifier dengan kapasitor 10µF dan 0,1µF paralel antara VIN/VDD dan GND. Jika kapasitor tersebut sudah terpasang di breakout, jangan menambahkannya lagi tanpa memeriksa skematik.
- Jangan menghubungkan OUT− ke GND. Keluaran speaker MAX98357A bersifat BTL.
- Profil v2.3 tidak menetapkan GPIO motor getar atau GPIO charger-sense.

Wake:
- Firmware v2.3 memakai TTP223 pada GPIO3 sebagai input sentuh/wake aktif HIGH.
- DS3231 INT tetap di GPIO4.
- Jangan mengikuti urutan GPIO Profile 2.4 untuk firmware ini.

==================================================
4. PROFILE MOCHI v2.4-alarm-audio-sleep — PR #6
==================================================
Ini profil fitur hardware lebih lengkap. Gunakan hanya untuk firmware versi 2.4-alarm-audio-sleep.
Pin khusus:
- DS3231 INT/SQW → GPIO3 (active LOW).
- TTP223 OUT → GPIO4 (active HIGH; menghentikan alarm).
- Driver MOSFET motor getar → GPIO5 (active HIGH).
- MAX98357A BCLK → GPIO6.
- MAX98357A LRC/LRCK/WS → GPIO7.
- MAX98357A DIN → GPIO10.
- Charger detect → GPIO21 melalui divider 82kΩ/100kΩ.
- OLED dan DS3231 SDA/SCL tetap berbagi GPIO0/GPIO1.
- BOOT onboard GPIO9 dan LED onboard GPIO8 tetap.

DS3231:
- VCC → tegangan yang didukung breakout (3V3 bila kompatibel).
- GND → GND bersama.
- SDA → GPIO0; SCL → GPIO1.
- INT/SQW → GPIO3, active LOW. Firmware mengaktifkan INPUT_PULLUP.
- Jika breakout tidak menyediakan pull-up INT, pasang resistor 10kΩ dari INT/GPIO3 ke 3V3.
- Tombol wake manual opsional: satu sisi ke GPIO3 dan sisi lain ke GND, paralel dengan jalur INT sesuai rancangan firmware. Jangan hubungkan GPIO3 ke 5V.

TTP223:
- VCC → 3V3 jika breakout mendukung 3,3V.
- GND → GND bersama.
- OUT → GPIO4.
- Output aktif HIGH. Modul ini dipakai untuk menghentikan alarm; bukan pin wake Deep Sleep pada profil v2.4.

Motor getar — WAJIB memakai driver:
- GPIO5 → resistor seri 100–220Ω → Gate MOSFET logic-level N-channel.
- Gate → resistor pull-down 100kΩ → GND.
- Source MOSFET → GND.
- Drain MOSFET → terminal negatif motor.
- Terminal positif motor → positif catu motor sesuai rating motor.
- Satukan negatif catu motor dengan GND ESP32-C3.
- Pasang diode flyback paralel pada motor: katoda (ujung bergaris) ke positif motor/catu; anoda ke sisi negatif motor/Drain.
- Jangan pernah menghubungkan motor langsung ke GPIO5 atau pin 3V3.
- Bila memakai modul driver motor yang sudah memiliki MOSFET dan diode, ikuti terminal IN/VCC/GND modul dan jangan menambahkan tahap driver kedua secara membabi buta.

Audio MAX98357A:
- VIN → catu amplifier sesuai spesifikasi breakout (misalnya 5V jika modul mengizinkan).
- GND → GND bersama.
- BCLK → GPIO6; LRC/WS → GPIO7; DIN → GPIO10.
- IC MAX98357A sendiri menerima VDD 2,5–5,5V; rating VIN breakout bisa berbeda, jadi ikuti spesifikasi modul yang dipakai.
- Bypass supply di dekat amplifier dengan kapasitor 10µF dan 0,1µF paralel antara VIN/VDD dan GND. Jika kapasitor tersebut sudah terpasang di breakout, jangan menambahkannya lagi tanpa memeriksa skematik.
- Speaker hanya di antara OUT+ dan OUT−. Jangan sambungkan salah satu output speaker ke GND; output bersifat BTL.
- Jangan memberi daya amplifier dari GPIO. Periksa pin SD/EN pada breakout; firmware tidak menetapkan GPIO kontrol SD/EN khusus.

Charger sense — hanya pembaca status, bukan pengendali charger:
- Ambil USB VBUS/input charger 5V, bukan jalur baterai mentah.
- USB VBUS → resistor 82kΩ (resistor atas) → titik tengah.
- Titik tengah → GPIO21.
- Titik tengah → resistor 100kΩ (resistor bawah) → GND.
- GND sumber charger, divider, dan ESP32-C3 harus tersambung bersama.
- Pada 5V, titik tengah sekitar 2,75V. Ukur dengan multimeter sebelum menghubungkan GPIO21.
- GPIO21 tidak boleh menerima 5V langsung. Jangan memasang divider ke jalur arus pengisian motor/amplifier.
- Pastikan GPIO21 tersedia pada revisi board yang dipakai; pada beberapa varian board pin ini juga terkait UART0 TX. Firmware memakai USB CDC untuk Serial debug.

Deep Sleep v2.4:
- DS3231 INT/SQW GPIO3 dapat membangunkan board dengan level LOW.
- Tombol manual GPIO3 ke GND mengikuti diagram bagian DS3231.
- TTP223 GPIO4 bukan pin wake Deep Sleep di profil ini.

==================================================
5. LANGKAH PEMASANGAN BERURUTAN
==================================================
1. Pilih satu profil firmware dari bagian 2, 3, atau 4. Cocokkan tulisan versi firmware yang akan di-flash.
2. Dengan semua daya terputus, pasang OLED: VCC, GND, SDA GPIO0, SCL GPIO1.
3. Jika profil memerlukan DS3231, pasang ke bus I²C yang sama, lalu sambungkan INT ke GPIO sesuai profil.
4. Jika profil memerlukan TTP223, pasang VCC/GND/OUT sesuai GPIO pada profil tersebut.
5. Jika profil memerlukan audio, pasang MAX98357A dan speaker. Periksa polaritas catu amplifier; speaker hanya ke OUT+/OUT−.
6. Jika profil v2.4 memakai motor, selesaikan rangkaian MOSFET dan diode sebelum menghubungkan motor.
7. Jika profil v2.4 memakai charger-sense, rakit divider 82kΩ/100kΩ terpisah dan ukur titik GPIO21 sebelum disambungkan.
8. Periksa kontinuitas GND, pastikan tidak ada hubungan singkat antara 3V3 dan GND, dan ukur semua tegangan.
9. Sambungkan USB, flash firmware yang cocok, lalu uji satu per satu: OLED → I²C/RTC → touch → audio → motor → charger detect.
10. Matikan daya lagi sebelum mengubah kabel.

==================================================
6. CHECKLIST SEBELUM MENYALAKAN
==================================================
[ ] Hanya satu profil pin yang dipakai.
[ ] SDA OLED/DS3231 sama-sama ke GPIO0.
[ ] SCL OLED/DS3231 sama-sama ke GPIO1.
[ ] Semua GND modul terhubung ke GND sistem.
[ ] Tidak ada 5V pada GPIO atau rel 3V3.
[ ] Motor memakai MOSFET dan diode flyback.
[ ] Speaker hanya dihubungkan ke OUT+ dan OUT− MAX98357A.
[ ] GPIO21 menerima tegangan hasil divider, bukan 5V langsung.
[ ] Tidak ada kabel terkelupas atau short.
[ ] Versi firmware cocok dengan profil wiring.

CATATAN VALIDASI
Pin map di atas dibaca dari firmware dan file wiring pada branch repository. Ini bukan pengganti pengukuran pada modul fisik. Revisi board ESP32-C3 SuperMini dan breakout pihak ketiga bisa berbeda. Pengujian hardware nyata tetap harus dilakukan sebelum robot dipakai tanpa pengawasan.
