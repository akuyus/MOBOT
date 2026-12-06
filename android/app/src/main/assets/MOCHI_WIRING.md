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

Tiga bagian aplikasi:
1. EKSPRESI — katalog wajah, bar lapar/haus/capek, tombol rawat, sakelar otomatis.
2. GOOGLE MAPS — membuka Google Maps eksternal pada HP.
3. MAPS VIA GPX — impor rute GPX dan kirim arah/jarak ke OLED.
