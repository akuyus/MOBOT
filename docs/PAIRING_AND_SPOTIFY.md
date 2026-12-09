# Pairing dan Spotify — MOBOT Android

## Pairing perangkat

- Tab **Pairing** menjadi tab kelima dan otomatis dibuka pada peluncuran pertama.
- Wizard mengarahkan pengguna menghubungkan Android ke access point ESP32-C3. SSID dan sandi bawaan firmware saat ini adalah `mobo` dan `12121212`.
- Tombol pengaturan Wi-Fi membuka halaman Wi-Fi Android; aplikasi tidak mencoba mengganti jaringan secara diam-diam.
- Alamat default robot `192.168.4.1` dapat diedit.
- Verifikasi membaca `GET /api/info` melalui Wi-Fi lokal yang aktif. Pairing ditandai berhasil hanya setelah respons firmware diterima.
- Pengguna dapat melewati setup dan kembali kapan saja melalui tab Pairing. Maps, GPX, dan riwayat tetap dapat dipakai tanpa robot.

## Alarm (fondasi sudah tersedia pada branch)

Alarm Android native terhubung ke RTC DS3231 melalui API firmware. Tersedia delapan slot alarm mingguan atau sekali-jalan, sinkronisasi jam ponsel, pilihan suara/getar, perpustakaan ringtone, volume, serta tombol TTP223 untuk menghentikan alarm yang sedang aktif. Slot kosong disembunyikan agar layar ringkas. Perangkat tetap perlu diuji secara fisik untuk memverifikasi RTC, amplifier, speaker, motor, dan catu daya.

## Spotify (tahap saat ini)

- Kartu Home membuka tautan resmi Spotify. Android akan memakai aplikasi Spotify bila tautan aplikasi tersedia; bila tidak, tautan dapat dibuka melalui browser.
- Musik tetap diputar oleh Spotify di ponsel. Pengguna dapat mengarahkan output ke speaker/earphone Bluetooth dari Android.
- Kartu saat ini belum menyediakan play/pause/next, metadata lagu, atau routing audio Spotify ke MAX98357A. Tidak ada kontrol semu yang ditampilkan.

## Kebutuhan untuk kontrol Spotify penuh

1. Daftarkan aplikasi MOBOT pada Spotify Developer Dashboard dan tetapkan Android package name, fingerprint aplikasi, Client ID, serta redirect URI.
2. Integrasikan Spotify Android App Remote SDK dan minta izin pengguna untuk scope `app-remote-control`. SDK resmi mengharuskan aplikasi Spotify terpasang dan pengguna melakukan otorisasi.
3. Setelah App Remote aktif, tambahkan kontrol play/pause/next/previous dan pembacaan metadata lagu.
4. Ubah firmware agar TTP223 membedakan sentuhan saat alarm tidak aktif dan mengirim event terstruktur ke aplikasi. Prioritas keselamatan tetap: saat alarm berbunyi, sentuhan harus menghentikan alarm terlebih dahulu.
5. Tambahkan mode ekspresi “Mochi mendengarkan”/headphone pada OLED. Mode tersebut belum ada di katalog 44 ekspresi firmware saat ini.

**Catatan:** Spotify App Remote mengontrol aplikasi Spotify yang berjalan pada ponsel, bukan menjadikan ESP32 sebagai Spotify Connect speaker. Memutar audio Spotify langsung lewat amplifier MAX98357A membutuhkan jalur streaming/audio tersendiri dan tidak termasuk perubahan ini.
