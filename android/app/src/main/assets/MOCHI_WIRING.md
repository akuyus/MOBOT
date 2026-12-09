PANDUAN WIRING LENGKAP — MOCHI BUDDY / MOBOT
Board target: ESP32-C3 SuperMini
Display: 1 × OLED SSD1306 128×64, I²C
PENTING: Ada tiga profil firmware berbeda di repository. Pilih satu profil yang sama dengan firmware yang di-flash. JANGAN menggabungkan pin Profile 2.3 dengan Profile 2.4. PERHATIAN: Pin profile 2.3 dan 2.4 tidak boleh dicampur.

0. SEBELUM MULAI
1. Lepaskan USB dan baterai. Jangan memasang kabel ketika board masih bertegangan.
2. Pastikan nama pin pada board benar-benar GPIO/IO yang tertulis, bukan nomor urut fisik.
3. Siapkan multimeter untuk cek kontinuitas dan tegangan.
4. Semua modul yang berbagi rangkaian harus memiliki GND bersama dengan ESP32-C3.
5. Jangan pernah memasukkan 5V ke GPIO ESP32-C3 atau pin 3V3. Datasheet ESP32-C3 mencantumkan 3,6V sebagai batas maksimum absolut pin input; itu batas kerusakan, bukan target tegangan kerja. Gunakan level logika 3,3V.
6. Gunakan catu daya terpisah sesuai rating untuk amplifier dan motor. Jangan mengambil arus motor/speaker dari pin 3V3.
7. Periksa datasheet modul. Tegangan VIN tiap breakout bisa berbeda.

1. KONEKSI UMUM — SEMUA PROFIL
OLED SSD1306:
- VCC → ESP32-C3 3V3 (hanya jika modul mendukung 3,3V)
- GND → ESP32-C3 GND
- SDA → GPIO0
- SCL → GPIO1

Bus I²C bersama:
- DS3231 SDA → GPIO0 yang sama dengan SDA OLED.
- DS3231 SCL → GPIO1 yang sama dengan SCL OLED.
- DS3231 VCC → 3V3 hanya jika breakout mendukung 3,3V; GND → GND bersama.
- OLED dan DS3231 berbagi bus I²C, bukan pin SDA/SCL terpisah.
- OLED dicoba pada alamat I²C 0x3C dan 0x3D. DS3231 umumnya 0x68.

Pin bawaan board:
- BOOT button onboard → GPIO9.
- LED biru onboard → GPIO8 (aktif LOW).
- Pin bawaan ini bukan sumber daya untuk modul.

2. PROFILE DASAR — MOCHI v1.0 / PR #7
Profil dasar hanya memakai OLED, Wi-Fi lokal, BOOT dan LED onboard.
- OLED SDA/SCL → GPIO0/GPIO1.
- Tidak ada TTP223 eksternal, DS3231, MAX98357A, speaker, motor getar, atau charger-sense.
- Deep Sleep memakai timer. GPIO9/BOOT bukan sumber wake-up Deep Sleep pada profil ini.
Jangan memasang modul profil fitur lain lalu menganggap firmware dasar mengendalikannya.

3. PROFILE MOBOT v2.3-touch-cloud — PR #5
Gunakan hanya untuk firmware versi 2.3-touch-cloud.
Pin khusus:
- TTP223 OUT → GPIO3 (active HIGH).
- DS3231 INT/SQW → GPIO4 (active LOW).
- MAX98357A BCLK → GPIO5.
- MAX98357A LRC/LRCK/WS → GPIO6.
- MAX98357A DIN → GPIO7.
- OLED dan DS3231 SDA/SCL tetap berbagi GPIO0/GPIO1.
- BOOT GPIO9 dan LED GPIO8 tetap.

TTP223:
- VCC → 3V3 jika breakout mendukung 3,3V; GND → GND; OUT → GPIO3.
- Output sensor aktif HIGH. Jangan biarkan OUT menyentuh 5V.

DS3231:
- VCC → tegangan yang didukung breakout (3V3 bila kompatibel); GND → GND.
- SDA → GPIO0; SCL → GPIO1; INT/SQW → GPIO4, active LOW.
- Firmware mengaktifkan pull-up internal.

MAX98357A:
- VIN → catu amplifier sesuai spesifikasi breakout; IC MAX98357A sendiri menerima VDD 2,5–5,5V.
- GND → GND bersama.
- BCLK → GPIO5; LRC/WS → GPIO6; DIN → GPIO7.
- Bypass supply dekat amplifier dengan kapasitor 10µF dan 0,1µF paralel antara VIN/VDD dan GND. Jika sudah terpasang pada breakout, jangan menambahkan lagi tanpa memeriksa skematik.
- Speaker hanya dipasang di antara OUT+ dan OUT− amplifier.
- Jangan menghubungkan OUT− ke GND; keluaran speaker MAX98357A bersifat BTL.
- Profil v2.3 tidak menetapkan GPIO motor getar atau GPIO charger-sense.
Wake v2.3: TTP223 GPIO3 adalah input sentuh/wake aktif HIGH; DS3231 INT tetap GPIO4.

4. PROFILE MOCHI v2.4-alarm-audio-sleep — PR #6
Gunakan hanya untuk firmware versi 2.4-alarm-audio-sleep.
Pin khusus:
- DS3231 INT/SQW → GPIO3 (active LOW).
- TTP223 OUT → GPIO4 (active HIGH; menghentikan alarm).
- Driver MOSFET motor getar → GPIO5 (active HIGH).
- MAX98357A BCLK → GPIO6.
- MAX98357A LRC/LRCK/WS → GPIO7.
- MAX98357A DIN → GPIO10.
- Charger detect → GPIO21 melalui divider 82kΩ/100kΩ.
- OLED dan DS3231 SDA/SCL tetap berbagi GPIO0/GPIO1.
- BOOT GPIO9 dan LED GPIO8 tetap.

DS3231:
- VCC → tegangan yang didukung breakout (3V3 bila kompatibel); GND → GND.
- SDA → GPIO0; SCL → GPIO1; INT/SQW → GPIO3, active LOW.
- Firmware mengaktifkan INPUT_PULLUP. Jika breakout tidak menyediakan pull-up INT, pasang 10kΩ dari INT/GPIO3 ke 3V3.
- Tombol wake manual opsional: satu sisi GPIO3, sisi lain GND, paralel dengan INT sesuai rancangan firmware. Jangan hubungkan GPIO3 ke 5V.

TTP223:
- VCC → 3V3 jika breakout mendukung 3,3V; GND → GND; OUT → GPIO4.
- Output aktif HIGH. Modul ini menghentikan alarm; bukan pin wake Deep Sleep pada profil v2.4.

Motor getar — WAJIB memakai driver:
- GPIO5 → resistor seri 100–220Ω → Gate MOSFET logic-level N-channel.
- Gate → resistor pull-down 100kΩ → GND.
- Source MOSFET → GND.
- Drain MOSFET → terminal negatif motor.
- Terminal positif motor → catu motor sesuai rating motor.
- Satukan negatif catu motor dengan GND ESP32-C3.
- Diode flyback paralel motor: katoda (ujung bergaris) ke positif motor/catu; anoda ke sisi negatif motor/Drain.
- Jangan menghubungkan motor langsung ke GPIO5 atau pin 3V3.
- Bila modul driver sudah memiliki MOSFET dan diode, ikuti terminal IN/VCC/GND modul; jangan menambahkan tahap driver kedua tanpa skema.

Audio MAX98357A:
- VIN → catu amplifier sesuai spesifikasi breakout; IC MAX98357A sendiri menerima VDD 2,5–5,5V. Ikuti rating VIN breakout.
- GND → GND bersama.
- BCLK → GPIO6; LRC/WS → GPIO7; DIN → GPIO10.
- Bypass supply dekat amplifier dengan kapasitor 10µF dan 0,1µF paralel antara VIN/VDD dan GND. Jika sudah terpasang pada breakout, jangan menambahkan lagi tanpa memeriksa skematik.
- Speaker hanya di antara OUT+ dan OUT−. Jangan sambungkan output speaker ke GND; output bersifat BTL.
- Jangan memberi daya amplifier dari GPIO. Periksa pin SD/EN; firmware tidak menetapkan GPIO kontrol SD/EN khusus.

Charger sense — hanya pembaca status, bukan pengendali charger:
- Gunakan USB VBUS/input charger 5V, bukan jalur baterai mentah.
- USB VBUS → resistor 82kΩ (atas) → titik tengah.
- Titik tengah → GPIO21.
- Titik tengah → resistor 100kΩ (bawah) → GND.
- GND sumber charger, divider, dan ESP32-C3 harus tersambung bersama.
- Pada 5V, titik tengah sekitar 2,75V. Ukur dengan multimeter sebelum menghubungkan GPIO21.
- GPIO21 tidak boleh menerima 5V langsung. Divider ini tidak boleh dipasang ke jalur arus motor/amplifier.
- Pastikan GPIO21 tersedia pada revisi board. Pada beberapa varian, pin ini juga terkait UART0 TX; firmware memakai USB CDC untuk Serial debug.

Deep Sleep v2.4:
- DS3231 INT/SQW GPIO3 membangunkan board dengan level LOW.
- Tombol manual GPIO3 ke GND mengikuti diagram DS3231 di atas.
- TTP223 GPIO4 bukan pin wake Deep Sleep pada profil ini.

5. LANGKAH PEMASANGAN BERURUTAN
1. Pilih satu profil firmware dari bagian 2, 3, atau 4. Cocokkan dengan versi yang akan di-flash.
2. Dengan semua daya terputus, pasang OLED: VCC, GND, SDA GPIO0, SCL GPIO1.
3. Jika profil memerlukan DS3231, pasang ke bus I²C yang sama, lalu sambungkan INT sesuai profil.
4. Jika profil memerlukan TTP223, pasang VCC/GND/OUT sesuai GPIO profil.
5. Jika profil memerlukan audio, pasang MAX98357A dan speaker. Periksa polaritas catu amplifier; speaker hanya ke OUT+/OUT−.
6. Jika profil v2.4 memakai motor, selesaikan driver MOSFET dan diode sebelum menyambungkan motor.
7. Jika profil v2.4 memakai charger-sense, rakit divider 82kΩ/100kΩ terpisah dan ukur titik GPIO21 sebelum disambungkan.
8. Periksa kontinuitas GND, pastikan tidak ada hubungan singkat antara 3V3 dan GND, lalu ukur semua tegangan.
9. Sambungkan USB, flash firmware yang cocok, lalu uji satu per satu: OLED → I²C/RTC → touch → audio → motor → charger detect.
10. Matikan daya sebelum mengubah kabel.

6. CHECKLIST SEBELUM MENYALAKAN
[ ] Hanya satu profil pin yang dipakai.
[ ] SDA OLED/DS3231 sama-sama ke GPIO0.
[ ] SCL OLED/DS3231 sama-sama ke GPIO1.
[ ] Semua GND modul tersambung ke GND sistem.
[ ] Tidak ada 5V pada GPIO atau rel 3V3.
[ ] Motor memakai MOSFET dan diode flyback.
[ ] Speaker hanya ke OUT+ dan OUT− MAX98357A.
[ ] GPIO21 menerima hasil divider, bukan 5V langsung.
[ ] Tidak ada kabel terkelupas atau short.
[ ] Versi firmware cocok dengan profil wiring.

CATATAN VALIDASI
Pin map dibaca dari firmware dan file wiring pada branch repository. Ini bukan pengganti pengukuran pada modul fisik. Revisi board ESP32-C3 SuperMini dan breakout pihak ketiga dapat berbeda. Pengujian hardware nyata tetap wajib sebelum robot dipakai tanpa pengawasan.
