# Mochi Buddy — Robot Companion (MOBOT) v3.0.0

**Mochi Buddy** adalah aplikasi pendamping untuk robot Mochi berbasis ESP32-C3. Aplikasi Android ini menggabungkan katalog ekspresi OLED, perawatan mood virtual, dashboard koneksi, dan navigasi GPX dalam satu tempat.

Profil perangkat: **ESP32-C3 SuperMini + satu OLED SSD1306 128×64 I²C**. Tidak menggunakan TFT.

## Fitur aplikasi

- **Galeri ekspresi** — 40 ekspresi aktif dan 4 perilaku fase mengantuk/tidur (44 entri firmware), mencakup gerak mata, emosi, reaksi perawatan, dan aksi lucu. Ekspresi acak tersedia bersama favorit dan riwayat ekspresi terakhir.
- **Favorit lokal** — tandai ekspresi dengan ikon bintang. Daftar favorit dan ekspresi terakhir disimpan di HP, tidak dikirim ke server.
- **RNG yang tidak monoton** — pemilihan idle menggunakan bobot sesuai fase aktif/ngantuk/tidur, menghindari lima ekspresi terakhir, dan memberi variasi durasi setiap pemutaran. Kedipan, lirik, getaran mikro, arah gerak, dan jeda aksi juga memakai RNG. Reaksi saat bangun, ketukan BOOT, dielus, diberi makan/minum, dan diajak bermain juga diundi dari kumpulan respons yang sesuai konteks.
- **Jurnal Mochi** — catatan lokal berisi aktivitas ekspresi, favorit, dan timer istirahat terakhir. Maksimal 12 entri ditampilkan/dipertahankan.
- **Timer istirahat** — pilihan 5, 10, atau 15 menit dengan hitung mundur di dalam aplikasi. Timer ini bukan alarm latar belakang terjadwal; biarkan aplikasi tetap aktif.
- **Kebutuhan dan mood** — simulasi lapar, haus, capek, kemarahan karena idle, serta tindakan makan/minum/bermain/istirahat.
- **Dashboard robot** — saat tombol uji koneksi digunakan, aplikasi membaca versi firmware, fase, ekspresi aktif, antrean, SSID, jumlah klien Wi-Fi, dan kebutuhan dari endpoint lokal.
- **Google Maps** — membuka aplikasi Google Maps eksternal di HP.
- **Maps via GPX** — impor file GPX, pratinjau jejak offline, pelacakan GPS foreground, dan pengiriman arah kompas serta jarak ke titik berikutnya ke OLED.
- **Nama pet saat pertama dipasang** — pengguna baru dapat memberi nama companion atau melewati langkah tersebut dan memakai nama default. Nama tersimpan lokal, tampil pada sapaan, dan bisa diganti dari kartu profil.
- **Audio ekspresif dan tenang** — bunyi klik tab/tombol dan TTS dihapus. Peristiwa penting memakai earcon sintetis lembut dengan pola nada naik/turun yang berbeda (sekitar 0,2–0,3 detik), bukan bunyi beep monoton. Audio bisa dimatikan.
- **Identitas visual** — ikon launcher, avatar, dan maskot memakai ilustrasi robot Mochi yang konsisten; foto potret lama tidak lagi dipakai. Palet navy-teal dengan aksen mint dan coral diterapkan ke kartu, tombol, dan tab.
- **Profil dan perangkat** — ringkasan fungsi dan wiring dapat dibuka dari kartu profil aplikasi.

## Identitas aplikasi

Nama launcher: **Mochi Buddy**  
Versi aplikasi: **3.0.0**  
Deskripsi: *Pendamping robot Mochi untuk ekspresi OLED, perawatan virtual, koneksi ESP32-C3, dan petualangan GPX.*

Favorit, ekspresi terakhir, dan jurnal disimpan lokal pada HP. Aplikasi tidak memerlukan akun atau server cloud.


## Design system

MOBOT's target UI language is **Mochi Material 3**: Material Design 3 semantic foundations with brand-protected Mochi cyan, pink and sprout-green accents. The specification and component contract are in [design-system/README.md](design-system/README.md), the semantic color/shape/type/motion tokens are in [design-system/tokens.json](design-system/tokens.json), and mode transition/SFX rules are in [design-system/motion-sfx.md](design-system/motion-sfx.md).

The design-system documents are the source of truth for future native UI migration. The current Java Views screens have not all been migrated to Material 3 yet; see [design-system/implementation.md](design-system/implementation.md) for the phased rollout and acceptance checklist.

## Wiring lengkap di aplikasi

Buka **Profil → Panduan perangkat** pada Mochi Buddy untuk langkah wiring lengkap, checklist sebelum power-on, dan profil pin dasar, firmware v2.3, serta v2.4. Semua profil berbagi OLED I²C GPIO0/GPIO1, tetapi pin touch, RTC, audio, motor, dan charger-sense berbeda. **Jangan mencampur pin map antarversi firmware.** File sumber panduan juga tersedia di [MOCHI_WIRING.md](android/app/src/main/assets/MOCHI_WIRING.md).

## Firmware RTC dan alarm (tahap v2.3)

Firmware menambahkan driver DS3231 tanpa library RTC eksternal, sinkronisasi jam lokal, 8 slot alarm mingguan/sekali jalan, getaran melalui MOSFET, dan TTP223 untuk menghentikan alarm. Pemetaan OLED GPIO0/1, tombol BOOT GPIO9, dan LED onboard GPIO8 tetap. Audio MAX98357A, upload ringtone, serta Deep Sleep belum tersedia pada tahap firmware ini. Kontrak endpoint berada di [docs/FIRMWARE_API.md](docs/FIRMWARE_API.md).

## Mood dan kebutuhan

- Lapar bertambah 1 poin setiap 2 menit.
- Haus bertambah 1 poin setiap 90 detik.
- Capek naik saat Mochi terjaga dan turun 2 poin per menit ketika tidur.
- Setelah 3 menit tanpa interaksi, Mochi marah sampai pengguna berinteraksi kembali.
- Sakelar **Kebutuhan & mood otomatis Mochi** ON/OFF menghentikan atau melanjutkan perubahan otomatis; nilai terakhir tetap disimpan.
- Semua nilai merupakan simulasi virtual, bukan pembacaan sensor biologis.

## AOD

Pada panel Layar dan Tidur, setel **Layar mati setelah tidur** ke 0 agar OLED selalu menyala. Saat tidur, OLED tetap diredupkan.

## Maps via GPX

Importer membaca `trkpt`, lalu `rtept`, dan menggunakan `wpt` sebagai fallback. Pratinjau GPX adalah garis rute offline tanpa peta jalan/ubin. GPS HP menentukan arah kompas dan jarak menuju titik rute berikutnya; ringkasannya dikirim ke OLED melalui API lokal.

Pelacakan GPS berjalan selama aplikasi berada di depan. Saat aplikasi pindah ke latar belakang atau layar terkunci, pembaruan GPS dijeda; buka kembali aplikasi untuk melanjutkan. Izin lokasi diminta ketika pengguna memulai pelacakan GPX.

## Google Maps dan riwayat perjalanan

Google Maps tetap berjalan sebagai aplikasi eksternal dan tidak mengirim ringkasan belokan ke Mochi Buddy. Saat navigasi dimulai dari MOBOT, aplikasi meminta izin lokasi lalu menjalankan layanan foreground untuk merekam titik GPS ke file GPX lokal di HP. Rekaman dapat dihentikan dari aplikasi MOBOT atau notifikasi perekaman. Riwayat menampilkan waktu, jarak perkiraan, dan durasi; file berusia lebih dari 30 hari dibersihkan otomatis. Jika izin lokasi ditolak, Google Maps tetap dapat dibuka tetapi riwayat trip tidak direkam.

Pelacakan GPX juga menyimpan jejak GPS aktual selama layanan aktif. Petunjuk arah GPX pada OLED tetap memerlukan layar MOBOT berada di depan sesuai batasan pelacak navigasi yang sudah ada; layanan perekam riwayat berjalan terpisah.

Riwayat trip bersifat lokal di perangkat, tidak diunggah ke cloud. Akurasi jarak bergantung pada kualitas sinyal GPS dan izin lokasi yang diberikan.

## Koneksi

ESP32 membuat hotspot `mobo` di `192.168.4.1` dengan sandi `12121212`. Pada boot pertama firmware versi ini, kredensial lama diganti satu kali ke nilai tersebut; setelahnya, perubahan SSID/sandi melalui panel firmware akan tetap tersimpan. Sambungkan HP ke hotspot tersebut untuk kontrol lokal.

## Build dan pemasangan

Saat pertama dibuka, aplikasi meminta nama pet. Pengaturan dan riwayat tetap lokal di HP.

Intro animasi dipersingkat menjadi kurang dari 3 detik dan avatar menggunakan ilustrasi native agar tidak mengunduh gambar eksternal. Workflow **Build MOBOT** berjalan melalui GitHub Actions pada push ke `main`. Unduh artifact `MOBOT-debug-apk` dari run terbaru yang sukses. APK dipasang pada Android, bukan iPhone.

Build CI bukan pengujian hardware. Uji OLED, hotspot, tombol, mood, GPS GPX, timer, dan Google Maps pada perangkat sebenarnya.


## Mode themes

Each mode now has its own visual identity: **Mochi Garden** (Ekspresi, pink), **Midnight Transit** (Maps, cyan), **Fern Trail** (GPX, leaf green), and **Warm Archive** (Riwayat, amber). The native app presents Riwayat as a dedicated fourth destination. See [design-system/mode-themes.md](design-system/mode-themes.md) and [design-system/tokens.json](design-system/tokens.json).


## Firmware v2.4 — RTC, alarm, audio, dan penghematan daya

Firmware branch pengembangan menambahkan DS3231 dengan 8 slot alarm mingguan/sekali-jalan, TTP223 sebagai penghenti alarm, motor getar via MOSFET, dan output audio MAX98357A/I²S. Perpustakaan ringtone mendukung tiga chime bawaan serta WAV PCM 16-bit mono 16 kHz hingga 420 KB di LittleFS. Aplikasi Android mengelola alarm dan ringtone dari area Mochi tanpa menambah tab utama.

Deep Sleep manual dan otomatis memakai RTC/tombol wake di GPIO3. Auto sleep dapat diatur 0 atau 5–60 menit dan ditahan ketika charger terdeteksi pada GPIO21. Lihat [FIRMWARE_API.md](docs/FIRMWARE_API.md) dan [MOCHI_V2_WIRING.md](docs/MOCHI_V2_WIRING.md).

**Batas verifikasi:** CI membangun kode, tetapi pengujian audio, kapasitas LittleFS, arus, charger detection, wake RTC, dan wake tombol harus dilakukan pada unit ESP32-C3 SuperMini dan rangkaian fisik yang sebenarnya.


## Intro video aplikasi

Intro pertama kali memakai video Mochi yang diberikan pengguna, dengan tombol **Lewati** dan audio mengikuti pengaturan efek suara. File MP4 teroptimasi harus ditambahkan ke `android/app/src/main/res/raw/mochi_intro.mp4`. Bila asset belum tersedia, aplikasi tetap berjalan memakai animasi intro lama. Detail file dan pengujian ada di [docs/INTRO_VIDEO.md](docs/INTRO_VIDEO.md).
