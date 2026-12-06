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
