# MOBOT v4 — Alarm, Touch, Music, Cloud, dan Power

Status dokumen: rancangan implementasi untuk ESP32-C3 SuperMini + Android companion.
Tujuan: menambah fitur tanpa menghilangkan katalog ekspresi, OLED, GPX, dan kontrol lokal yang sudah ada.

## Keputusan arsitektur

1. ESP32-C3 tetap menjadi pengendali ekspresi, sensor sentuh, RTC, alarm, speaker, dan Wi-Fi rumah.
2. Website Mochi Cloud menjadi panel akun, pairing, pengaturan jarak jauh, sinkronisasi alarm, dan pustaka ringtone.
3. Aplikasi Android Mochi Buddy menjadi jembatan ke sesi media Android. Musik Spotify/aplikasi eksternal dimainkan HP dan dirutekan ke output audio HP (misalnya headphone Bluetooth milik pengguna). ESP32-C3 hanya menampilkan ekspresi mendengarkan musik dan mengirim gestur kontrol.
4. TTP223 dipilih sebagai sensor sentuh eksternal. ESP32-C3 tidak memiliki touch-sensing bawaan.
5. DS3231 menjaga waktu dan mengeluarkan interrupt alarm. Alarm disimpan lokal pada robot sehingga tidak bergantung pada koneksi internet ketika waktunya tiba.
6. MAX98357A + speaker menjadi jalur audio lokal untuk alarm/ringtone. MicroSD menyimpan file audio yang diunggah. Audio Spotify tidak di-stream ke MAX98357A.
7. BQ24074 digunakan sebagai charger 1S dengan Dynamic Power Path Management. OUT bukan rail 3,3 V; gunakan regulator buck-boost 3,3 V tersendiri.

## Pemetaan gestur sentuhan

Waktu debounce awal: 35–50 ms. Jendela penggabungan multi-tap awal: 400 ms; dapat disetel setelah uji tangan nyata.

| Kondisi | Jumlah sentuhan | Aksi |
|---|---:|---|
| Alarm aktif | 1 atau lebih | Hentikan alarm terlebih dahulu; jangan kirim aksi musik |
| Musik aktif | 1 | Reaksi dielus / ekspresi senang |
| Musik aktif | 2 | Kirim NEXT ke sesi media Android |
| Musik aktif | 3 | Kirim STOP/PAUSE ke sesi media Android dan keluar dari mode musik |
| Musik tidak aktif | 1 | Reaksi dielus |
| Musik tidak aktif | 2–3 | Tidak mengubah lagu; dapat diberi umpan balik ekspresi agar tidak ada aksi tak sengaja |

Gestur multi-tap diputuskan setelah jendela 400 ms berakhir. Saat alarm aktif, satu sentuhan mendapat prioritas dan tidak menunggu jendela multi-tap.

## Mode musik

- Android meminta pengguna mengaktifkan Notification Access secara eksplisit.
- Android mengambil active media session melalui MediaSessionManager dan mengirim play/pause/next lewat MediaController.TransportControls.
- Lagu tetap berjalan di aplikasi sumber. Output dipilih oleh Android: speaker HP, headset kabel, atau headphone Bluetooth.
- Mochi menerima status metadata aman (judul/artis hanya bila tersedia dan diizinkan), lalu menampilkan headphone, mata mengikuti beat secara animatif, dan ekspresi santai.
- Saat MediaSession tidak tersedia atau izin belum diberikan, aplikasi menampilkan petunjuk izin dan membuka aplikasi musik yang dipilih; tidak mengklaim kontrol berhasil.
- Mode musik tidak boleh aktif bersamaan dengan deep-sleep. BLE LE dapat digunakan sebagai jalur gestur jarak dekat antara robot dan HP ketika sesi musik berjalan; Wi-Fi/cloud tetap jalur kontrol jarak jauh.

## Alarm dan deep-sleep

- RTC DS3231 adalah sumber waktu utama. Gunakan alarm harian/hari tertentu dan keluaran INT/SQW aktif-rendah.
- INT/SQW terhubung ke RTC GPIO4 dengan pull-up 10 kΩ ke 3V3. Saat alarm tiba, ESP32-C3 bangun, membersihkan flag alarm DS3231, membaca alarm aktif, dan memulai ringtone lokal.
- TTP223 OUT terhubung ke RTC GPIO3 agar sentuhan dapat membangunkan robot.
- ESP32-C3 menonaktifkan Wi-Fi/BLE, layar, I2S, dan suplai SD ketika memasuki deep-sleep. Wireless tidak dipertahankan ketika deep-sleep.
- Ketika bangun oleh RTC, alarm tetap berjalan tanpa Wi-Fi. Satu sentuhan TTP223 menghentikan audio dan menandai alarm selesai.
- RTC dan alarm harus tetap bekerja setelah router mati, HP offline, atau internet terputus.
- Alarm harus disimpan di Preferences/NVS dan disinkronkan dari Cloud sebelum robot tidur. Jangan menjadikan Cloud sebagai satu-satunya sumber jadwal alarm.

## Tiga mode daya

1. **Responsif** — Wi-Fi rumah tersambung, polling/status aktif, ekspresi OLED normal, tidak deep-sleep. Untuk kontrol jarak jauh cepat.
2. **Seimbang** — CPU 80 MHz, OLED redup saat idle, Wi-Fi memakai modem-sleep/duty-cycle atau dimatikan saat idle panjang; alarm lokal tetap aktif.
3. **Super Hemat** — setelah jadwal alarm tersinkron, Wi-Fi dan BLE mati; SD/audio/OLED dimatikan; deep-sleep dengan wake source RTC DS3231 (GPIO4) dan TTP223 (GPIO3). Tidak ada kontrol cloud instan ketika sedang tidur.

## Upload ringtone

- Website menerima file audio dengan batas ukuran dan tipe yang eksplisit.
- Cloud menyimpan file dan metadata, bukan menyimpan base64 audio di record database.
- Ketika robot online/terjaga, firmware mengunduh file yang dipilih melalui HTTPS dan menyimpannya ke MicroSD.
- Ringtone bawaan berupa 6–8 melodi original yang dibuat khusus proyek (bukan salinan lagu komersial).
- File unggahan dikonversi/diterima sebagai WAV PCM mono 16-bit 16 kHz atau format decoder yang benar-benar diuji.
- Jika SD tidak terpasang atau file rusak, firmware memakai melodi bawaan sintetis sebagai fallback.

## Batasan hardware penting

- ESP32-C3 mendukung Wi-Fi dan Bluetooth Low Energy, bukan Bluetooth Classic A2DP. Spotify tidak dapat dialirkan langsung ke C3 sebagai speaker Bluetooth.
- MAX98357A hanya untuk audio lokal yang dibaca ESP32 dari MicroSD (alarm/ringtone). Speaker output MAX98357A adalah bridge-tied load: kedua terminal speaker harus ke SPK+ dan SPK−; jangan hubungkan salah satu terminal speaker ke GND.
- TTP223 disuplai 3,3 V agar output aman untuk GPIO ESP32. Konfigurasikan direct mode dan active-high.
- Baterai harus 1S Li-ion/LiPo 3,7 V nominal / 4,2 V maksimum dengan PCM/protection yang sesuai. Arus pengisian BQ24074 ditetapkan dari datasheet baterai, bukan hanya dari kapasitas 1200 mAh.
- BQ24074 adalah charger linear dengan power path; modul breakout harus benar-benar menyediakan pin IN, BAT, OUT dan konfigurasi arus yang jelas.
- OUT BQ24074 (sekitar 4,4 V ketika input tersedia untuk varian ini) tidak boleh disambungkan langsung ke pin 3V3 ESP32. Gunakan buck-boost 3,3 V yang stabil dan cukup kuat untuk lonjakan arus Wi-Fi.
- Jangan melakukan uji bypass charging pada baterai tanpa protection/NTC yang sesuai atau saat rangkaian masih terbuka di atas permukaan konduktif.

## Acceptance checklist

- [ ] Firmware mempertahankan semua ekspresi, OLED, Wi-Fi lokal, endpoint lama, dan GPX.
- [ ] Alarm tetap berbunyi pada waktu tepat walau internet/router mati.
- [ ] Deep-sleep dapat dibangunkan oleh DS3231 dan TTP223.
- [ ] Sentuhan tunggal menghentikan alarm.
- [ ] Gestur 1/2/3 saat musik berjalan melakukan aksi yang benar tanpa false double/triple.
- [ ] Android 11 dapat mengakses sesi media setelah izin Notification Access diberikan.
- [ ] Perintah next/pause dikirim ke aplikasi media aktif dan UI menampilkan kegagalan bila tidak didukung.
- [ ] Upload ringtone tervalidasi, tersimpan di MicroSD, dapat dipilih, dan ada fallback.
- [ ] Tiga mode daya diuji dengan pengukuran arus nyata, bukan klaim angka teoritis.
- [ ] Sistem bekerja aman saat charger masuk/keluar dan saat speaker berbunyi ketika mengisi daya.
