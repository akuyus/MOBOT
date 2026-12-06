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
- Wi-Fi rumah menggunakan radio STA; hotspot pemulihan tetap aktif dalam mode AP+STA.
- SSID dan kata sandi router disimpan pada Preferences/NVS ESP32, tidak ditampilkan kembali oleh API pengaturan.
- Atur Wi-Fi rumah dari aplikasi saat HP tersambung ke hotspot pemulihan Mochi.
- Setelah Wi-Fi rumah tersimpan, radio tidak dimatikan oleh timer idle agar koneksi jaringan tetap tersedia.
- Pastikan router menyediakan jaringan 2,4 GHz; ESP32-C3 tidak dapat bergabung ke Wi-Fi 5 GHz.
- Untuk akses luar rumah, buat kode pada dashboard Mochi Cloud lalu masukkan dari aplikasi Android. Pairing memerlukan koneksi internet aktif pada STA rumah.

Koneksi HP pertama kali:
- Sambungkan Android ke hotspot pemulihan mobo.
- Kata sandi awal firmware lama: 12121212 (segera ganti melalui pengaturan hotspot setelah setup).
- Alamat konfigurasi robot: 192.168.4.1.
- Pilih tetap terhubung meski jaringan Wi-Fi tidak memiliki internet.

## Rencana catu daya baterai — BQ24074 USB-C Power-Path

Status: **konsep awal; jangan dirakit dahulu**. Modul charger belum dipilih dan terminal modul belum diverifikasi dari foto serta skema produsennya.

Target sistem:
- Satu baterai Li-ion/LiPo 1S, 3,7 V nominal, 1200 mAh, dengan proteksi bawaan.
- USB-C 5 V ke modul charger BQ24074 yang secara eksplisit mendukung input USB-C.
- Terminal BAT/BATT modul menuju baterai sesuai skema produsen.
- Terminal OUT/SYS menuju regulator 3,3 V yang sesuai.
- Keluaran regulator 3,3 V menjadi rel daya ESP32-C3 dan OLED.

**Peringatan keselamatan:**
- OUT/SYS BQ24074 dapat mencapai sekitar 4,4 V; jangan sambungkan langsung ke pin 3V3 ESP32-C3 atau OLED.
- Jangan sambungkan baterai langsung ke pin 3V3.
- Jangan mengganti BQ24074 power-path dengan TP4056 biasa untuk kebutuhan charge-and-play.
- Pertahankan proteksi bawaan baterai. Jangan menghubungkan terminal sel mentah atau melewati rangkaian proteksi.
- Jangan menebak terminal BAT, OUT, GND, TS/NTC, atau jumper arus dari bentuk/pinout modul lain.
- Arus pengisian belum ditetapkan. Cocokkan dengan lembar data baterai dan konfigurasi modul; jangan menganggap default modul aman.
- Rangkaian TS/NTC harus mengikuti skema produsen modul; jangan dibiarkan mengambang atau diberi resistor tebakan.
- Sebelum memasang ESP32, ukur polaritas dan tegangan keluaran dengan multimeter. Hentikan bila modul, baterai, atau kabel menjadi panas, menggembung, berbau, atau rusak.

## Urutan verifikasi sebelum wiring final

1. Beli/pilih modul USB-C BQ24074 dengan skema produsen yang dapat diakses.
2. Foto sisi atas dan bawah modul dengan tulisan terminal terbaca.
3. Cocokkan semua terminal dan jumper dengan skema tepat dari produsen.
4. Verifikasi apakah kabel baterai merah/hitam berasal dari keluaran proteksi baterai.
5. Tentukan regulator 3,3 V berdasarkan rentang input, arus puncak ESP32, OLED, dan periferal yang benar-benar digunakan.
6. Uji input USB-C, keluaran SYS, pengisian baterai, dan perpindahan sumber tanpa ESP32 terpasang.
7. Baru buat diagram kabel final berdasarkan modul fisik yang sudah diverifikasi.

## Langkah flashing

1. Pasang Arduino IDE.
2. Tambahkan board package `esp32:esp32` melalui Boards Manager.
3. Pasang library **Adafruit GFX Library** dan **Adafruit SSD1306**.
4. Dari menu **Rakit** aplikasi, ekspor `MochiRobot_v2.ino` ke penyimpanan HP lalu pindahkan ke komputer, atau ambil file dari folder firmware repositori.
5. Buka sketch `MochiRobot_v2.ino`, pilih board **ESP32C3 Dev Module** dan port USB yang sesuai.
6. Compile dahulu. Jika sukses, Upload. Jika board tidak terdeteksi, periksa kabel USB data dan prosedur BOOT sesuai board yang dimiliki.
7. Setelah restart, sambungkan HP ke hotspot pemulihan Mochi dan lakukan konfigurasi Wi-Fi rumah dari aplikasi.

## Batasan konfigurasi

- Rancangan ini hanya menetapkan ESP32-C3 SuperMini dan satu OLED SSD1306 I²C.
- GPIO0 dan GPIO1 dipakai untuk SDA/SCL. Jangan memakai ulang pin tersebut untuk modul lain.
- Belum ada pin tambahan yang disahkan untuk amplifier, speaker, SD card, sensor, motor, atau modul 12 V.
- Gunakan sumber daya USB yang sesuai untuk board. Jangan hubungkan baterai 12 V langsung ke pin 3V3 atau OLED.

Menu aplikasi:
1. **Mochi** — ekspresi dan perawatan.
2. **Maps** — membuka Google Maps eksternal.
3. **GPX** — impor dan ikuti rute.
4. **Riwayat** — rekaman perjalanan lokal.
5. **Rakit** — panduan wiring, checklist, dan ekspor firmware .ino.
