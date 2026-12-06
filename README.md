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
- **Menu Perakitan** — wiring ESP32-C3 dan OLED, komponen, checklist keselamatan yang tersimpan, langkah flashing Arduino IDE, pratinjau firmware offline, dan ekspor file `.ino`.

## Identitas aplikasi

Nama launcher: **Mochi Buddy**  
Versi aplikasi: **3.0.0**  
Deskripsi: *Pendamping robot Mochi untuk ekspresi OLED, perawatan virtual, koneksi ESP32-C3, dan petualangan GPX.*

Favorit, ekspresi terakhir, dan jurnal disimpan lokal pada HP. Kontrol lokal tidak memerlukan akun; kontrol jarak jauh opsional menggunakan akun Mochi Cloud dan token khusus perangkat.


## Design system

MOBOT's target UI language is **Mochi Material 3**: Material Design 3 semantic foundations with brand-protected Mochi cyan, pink and sprout-green accents. The specification and component contract are in [design-system/README.md](design-system/README.md), the semantic color/shape/type/motion tokens are in [design-system/tokens.json](design-system/tokens.json), and mode transition/SFX rules are in [design-system/motion-sfx.md](design-system/motion-sfx.md).

The design-system documents are the source of truth for future native UI migration. The current Java Views screens have not all been migrated to Material 3 yet; see [design-system/implementation.md](design-system/implementation.md) for the phased rollout and acceptance checklist.

## Menu Perakitan

Buka tab **Rakit** di navigasi bawah untuk melihat daftar komponen, diagram sambungan OLED, checklist pemeriksaan sebelum daya dinyalakan, dan petunjuk flashing. Checklist disimpan lokal pada HP. Tombol **Unduh firmware .ino** membuka pemilih lokasi penyimpanan Android dan mengekspor sumber lengkap dari aset aplikasi sebagai `MochiRobot_v2.ino`; pratinjau dan salin kode juga tersedia secara offline.

### Wiring OLED

| OLED SSD1306 | ESP32-C3 SuperMini |
|---|---|
| VCC | 3V3 |
| GND | GND |
| SDA | GPIO0 |
| SCL | GPIO1 |

Periksa tegangan dan label pin sebelum menyolder. Gunakan hanya wiring yang tercantum di sini untuk konfigurasi firmware ini; jangan mengasumsikan pin ekspansi lain sudah dialokasikan.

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

## Koneksi Wi-Fi rumah

- Mochi tetap menyediakan hotspot pemulihan `mobo` di `192.168.4.1` agar pengaturan dapat dibuka jika router rumah bermasalah.
- Pada aplikasi Android, buka **Koneksi robot → Sambungkan ke Wi-Fi rumah**, isi SSID dan kata sandi router, lalu tekan **Simpan dan sambungkan**.
- Kredensial router disimpan di Preferences/NVS ESP32-C3 dan tidak dikirim ke dashboard cloud.
- Saat SSID rumah tersimpan, ESP32 berjalan dalam mode AP+STA. Hotspot pemulihan tetap tersedia dan timer Wi-Fi idle tidak mematikan radio.
- Jika kata sandi router berubah, sambungkan ke hotspot pemulihan lalu masukkan kredensial baru.
- Hotspot awal pada firmware lama menggunakan sandi `12121212`; ganti sandi hotspot melalui panel firmware setelah instalasi.

## Kontrol jarak jauh melalui Mochi Cloud

1. Buka [Mochi Cloud](https://mochi-cloud-j0k9iu.v2.appdeploy.ai/) dan masuk dengan akun AppDeploy.
2. Buat kode pairing. Kode berlaku 10 menit dan hanya dapat dipakai sekali.
3. Sambungkan HP ke hotspot pemulihan Mochi, buka aplikasi Android, lalu atur SSID dan kata sandi Wi-Fi rumah 2,4 GHz.
4. Tetap sambungkan HP ke hotspot Mochi, masukkan kode pairing pada bagian **Aktifkan kontrol jarak jauh**, lalu tekan **Hubungkan ke Mochi Cloud**. Mochi menggunakan koneksi STA rumah untuk menukar kode dengan token perangkat.
5. Setelah pairing, aplikasi Android menyimpan token dengan Android Keystore; ESP32 menyimpannya di NVS. Server hanya menyimpan hash token. Pairing ulang akan mengganti token lama.
6. Aplikasi mencoba jalur lokal lebih dahulu. Jika robot tidak terjangkau langsung, perintah ekspresi, aksi, rawat, dan pembaruan GPX dikirim melalui HTTPS relay. ESP32 mengambil antrean perintah kira-kira setiap 5 detik dan mengirim heartbeat kira-kira setiap 30 detik.

Relay memakai HTTPS dengan verifikasi sertifikat, autentikasi token per perangkat, dan daftar rute yang diizinkan. Tidak perlu port forwarding router. Wi-Fi rumah tidak pernah dikirim ke cloud. Jika internet terputus, kontrol lokal tetap tersedia; perintah cloud menunggu robot online kembali. Status online dapat tertinggal hingga sekitar 90 detik setelah koneksi hilang.

## Build dan pemasangan

Saat pertama dibuka, aplikasi meminta nama pet. Pengaturan dan riwayat tetap lokal di HP.

Intro animasi dipersingkat menjadi kurang dari 3 detik dan avatar menggunakan ilustrasi native agar tidak mengunduh gambar eksternal. Workflow **Build MOBOT** berjalan melalui GitHub Actions pada push ke `main`. Unduh artifact `MOBOT-debug-apk` dari run terbaru yang sukses. APK dipasang pada Android, bukan iPhone.

Build CI bukan pengujian hardware. Uji OLED, hotspot, tombol, mood, GPS GPX, timer, dan Google Maps pada perangkat sebenarnya.


## Mode themes

Each mode now has its own visual identity: **Mochi Garden** (Ekspresi, pink), **Midnight Transit** (Maps, cyan), **Fern Trail** (GPX, leaf green), and **Warm Archive** (Riwayat, amber). The native app presents Riwayat as a dedicated destination and adds a fifth **Rakit** workspace for offline assembly and firmware export. See [design-system/mode-themes.md](design-system/mode-themes.md) and [design-system/tokens.json](design-system/tokens.json).
