# Build APK MOBOT 2.2 OLED Pet

Workflow `.github/workflows/build.yml` membangun APK Android dan mengompilasi firmware ESP32-C3 pada push ke `main` atau saat dijalankan manual.

## Fitur
1. **Navigasi** — membuka Google Maps eksternal di HP.
2. **Kontrol OLED** — panel firmware asli di WebView.
3. **Kebutuhan virtual** — bar lapar/haus/capek, mood marah otomatis setelah 3 menit tanpa interaksi, serta tombol makan/minum/bermain/istirahat.
4. **Wiring & Kode** — diagram satu OLED dan source firmware tersedia di APK.
5. **Logo** — ikon dan avatar Mochi memakai aset foto proyek.

## Wiring
OLED SSD1306 128×64: VCC→3V3, GND→GND, SDA→GPIO0, SCL→GPIO1. TFT tidak digunakan.

## Unduh APK
1. Buka https://github.com/akuyus/MOBOT/actions
2. Buka run **Build MOBOT** terbaru.
3. Pastikan job Android dan ESP32-C3 sukses.
4. Unduh artifact **MOBOT-debug-apk** (ZIP), ekstrak, dan pasang `app-debug.apk` di Android.

## Catatan
Kebutuhan lapar/haus/capek adalah simulasi virtual, bukan hasil sensor fisik. Build CI belum menguji perangkat nyata.