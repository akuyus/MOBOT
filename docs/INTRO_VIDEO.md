# Video Intro MOCHI

## Asset yang digunakan

Video yang diberikan pengguna dipakai sebagai intro pertama kali aplikasi dibuka. Visualnya dipertahankan; file hanya dioptimalkan untuk ukuran APK Android.

- File resource yang harus berada di: `android/app/src/main/res/raw/mochi_intro.mp4`
- Sumber: `Mochi-Robot-Tidur-Batu.mp4`
- Hasil optimasi: portrait 360 × 640, 20 fps, H.264 + AAC, sekitar 175 KB, durasi sekitar 12 detik.
- Audio intro mengikuti pengaturan efek suara aplikasi.

## Perilaku aplikasi

1. Pada pemasangan/pertama kali dibuka, aplikasi memutar video intro satu kali.
2. Tombol **Lewati** ada di kanan atas.
3. Saat aplikasi berpindah ke background, video dijeda; saat kembali, pemutaran dilanjutkan.
4. Setelah video selesai atau dilewati, aplikasi menampilkan dialog nama pet.
5. Intro tidak diputar ulang pada startup berikutnya. Kunci preferensi: `intro_video_seen`.
6. Bila file resource belum tersedia atau decoder gagal, aplikasi memakai intro animasi Mochi lama sebagai fallback. Build tetap bisa dilakukan; video asli baru tampil setelah file MP4 ditambahkan ke jalur resource di atas.

## Menguji ulang intro

Hapus preferensi `intro_video_seen` pada data aplikasi atau lakukan clear storage, lalu buka aplikasi kembali. Uji di Android 11 (API 30) dan perangkat target; pastikan tombol Lewati dapat disentuh, suara mengikuti toggle efek suara, dan video tidak terus berjalan ketika aplikasi berada di background.
