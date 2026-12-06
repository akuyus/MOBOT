# MOBOT ESP32-C3 API Simulator

Simulator ini meniru endpoint HTTP firmware MOBOT agar aplikasi Android dapat diuji sebelum board ESP32-C3 tersedia. Simulator **tidak** meniru sinyal Wi-Fi AP robot, OLED, sensor, atau perilaku listrik perangkat keras.

## Persiapan

- Laptop/PC dan HP Android berada pada jaringan Wi-Fi/router yang sama.
- Python 3 terpasang di laptop.
- Izinkan Python menerima koneksi pada jaringan Private ketika Windows Firewall bertanya.

## Menjalankan

Dari folder utama repository:

**Windows (PowerShell):**
```powershell
py -3 tools/mobot_simulator.py --port 8080
```

**macOS / Linux:**
```bash
python3 tools/mobot_simulator.py --port 8080
```

Cari alamat IPv4 laptop pada jaringan yang sama:
- Windows: `ipconfig` lalu cari IPv4 Address pada adapter Wi-Fi.
- macOS: System Settings > Wi-Fi > Details, atau `ipconfig getifaddr en0`.
- Linux: `hostname -I`.

Contoh alamat laptop `192.168.1.10`.

## Menghubungkan aplikasi Android

1. Biarkan simulator tetap berjalan.
2. Buka MOBOT di HP Android.
3. Pada kolom **Alamat robot**, masukkan IP laptop beserta port, contoh `192.168.1.10:8080`.
4. Tekan **Uji Koneksi ke Mochi**.
5. Jika berhasil, coba kirim ekspresi, ubah fase, dan uji kebutuhan pet.

Jika gagal, pastikan HP dan laptop berada di Wi-Fi yang sama, alamat IP benar, dan firewall mengizinkan koneksi TCP port 8080. Jangan gunakan alamat `127.0.0.1` pada HP karena itu menunjuk ke HP sendiri.

## Endpoint yang disimulasikan

- GET `/api/info`, `/api/efek`, `/api/pengaturan`
- POST `/api/pengaturan`, `/api/main`, `/api/aksi`, `/api/rawat`, `/api/gpx`, `/api/wifi`, `/api/reset`

Data simulator disimpan di memori dan kembali ke nilai awal saat proses dihentikan. Aksi Wi-Fi restart/mati dan reset hanya mengembalikan respons simulasi; tidak mengubah jaringan laptop.

## Batas pengujian

Simulator dapat memvalidasi bahwa aplikasi membentuk request HTTP, membaca JSON, dan menangani respons endpoint. Simulator tidak membuktikan koneksi langsung Android ↔ ESP32-C3, jangkauan/stabilitas Wi-Fi, konsumsi daya, GPIO, OLED, maupun timing firmware. Semua itu tetap perlu diuji pada perangkat fisik nanti.

Jalankan hanya pada jaringan lokal tepercaya. Server ini tidak memakai autentikasi.
