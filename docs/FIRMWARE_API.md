# Firmware API — MOCHI v2.3 RTC Alarm Foundation

Dokumen ini melengkapi endpoint lama yang tetap dipertahankan. Endpoint baru ini ditujukan untuk aplikasi Android; halaman web tertanam tidak ditambah menu, tombol, atau alur baru.

## Clock

### GET /api/clock
Membaca waktu DS3231. Response memuat `available`, `valid`, `year`, `month`, `day`, `weekday`, `hour`, `minute`, dan `second`. Waktu RTC diperlakukan sebagai waktu lokal perangkat, bukan UTC.

### POST /api/clock
Form-urlencoded: `year`, `month`, `day`, `hour`, `minute`, opsional `second`. Aplikasi mengirim waktu lokal HP saat tersambung. Tanggal divalidasi termasuk tahun kabisat.

## Alarm

### GET /api/alarms
Mengembalikan 8 slot alarm dan status RTC. Tiap item memiliki `id`, `enabled`, `hour`, `minute`, `days`, `vibration`, `year`, `month`, dan `day`.

### POST /api/alarms
Form-urlencoded:
- `id`: 0–7.
- `enabled`: 0 atau 1.
- `hour`: 0–23.
- `minute`: 0–59.
- `days`: bitmask Minggu sampai Sabtu; bit 0=Minggu, bit 1=Senin, ... bit 6=Sabtu.
- `vibration`: 0 atau 1.
- `sound`: 0 atau 1.
- `ringtone`: ID dari katalog `/api/ringtones` (misalnya `mochi_bell`); diperlukan saat `sound=1`.
- Untuk alarm sekali jalan, `days=0` dan kirim `year`, `month`, `day`.

Untuk menghapus: `action=delete&id=N`.

RTC hanya memprogram alarm paling dekat ke Alarm 1 DS3231; seluruh slot disimpan pada NVS. Alarm sekali jalan otomatis dinonaktifkan setelah berbunyi. Alarm mingguan dihitung ulang setelah alarm aktif dihentikan.

### POST /api/alarms/stop
Menghentikan alarm yang sedang aktif. Ini juga fungsi TTP223 pada GPIO4. Touch hardware tetap menjadi kontrol fisik utama.


## Audio dan ringtone

### GET /api/audio
Mengembalikan `available`, `storageAvailable`, `volume`, dan `playing`.

### POST /api/audio
Form-urlencoded: `volume=10..90` untuk mengubah level digital, atau `action=stop` untuk menghentikan preview.

### GET /api/ringtones
Mengembalikan katalog ringtone bawaan dan file pengguna, status audio/penyimpanan, format file, serta batas unggahan.

### POST /api/ringtones
- `action=rename&id=user_old&name=Nama baru`
- `action=delete&id=user_old`

Ringtone bawaan tidak dapat dihapus atau diganti nama.

### POST /api/ringtones/preview
Form-urlencoded `id=...`; memutar pratinjau satu kali. Preview ditolak ketika alarm aktif.

### POST /api/ringtones/upload
Multipart file dengan field file. Hanya WAV PCM 16-bit mono, 16.000 Hz, ukuran maksimal 420 KB (sekitar 13 detik) yang diterima. Unggahan ditulis sebagai file sementara dan baru dipindah ke katalog setelah header WAV tervalidasi.

## Hardware
- OLED tetap SSD1306 128×64 pada GPIO0/1.
- ESP32-C3 SuperMini tetap digunakan.
- DS3231 INT/SQW ke GPIO3 (active-low).
- TTP223 OUT ke GPIO4 (active-high).
- MOSFET motor getar dikendalikan GPIO5 (active-high).
- Tombol BOOT GPIO9 dan LED onboard GPIO8 tidak diubah.
- Motor wajib memakai driver MOSFET; jangan hubungkan motor langsung ke GPIO.

## Batas kemampuan tahap ini
- `soundSupported=false`: MAX98357A/I2S belum diintegrasikan.
- `sound=1` pada POST alarm dibalas HTTP 501 agar aplikasi tidak menganggap audio tersedia.
- Deep Sleep belum diimplementasikan; alarm tahap ini berjalan selama perangkat aktif. Deep Sleep harus ditambahkan setelah RTC, wake GPIO3, rangkaian daya, dan pengisian diuji.
- Upload/perpustakaan ringtone belum tersedia.

## Kompatibilitas
Endpoint lama `/api/info`, `/api/efek`, `/api/pengaturan`, `/api/main`, `/api/aksi`, `/api/rawat`, `/api/gpx`, `/api/wifi`, dan `/api/reset` dipertahankan. Perubahan field di `/api/info` bersifat aditif. HTML/CSS/JavaScript web tertanam tidak diubah.
