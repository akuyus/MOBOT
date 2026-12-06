# BOM dan pilihan hardware MOBOT v4

| Fungsi | Pilihan | Alasan |
|---|---|---|
| Charger / power-path | BQ24074 breakout | 1S Li-ion/LiPo 4,2 V dengan DPPM/power path |
| Regulator sistem | TPS63020 fixed 3,3 V buck-boost breakout | Rail 3,3 V tetap stabil ketika baterai bergerak dari penuh ke hampir habis |
| RTC | DS3231 | Jam real-time dengan alarm output untuk wake |
| Touch | TTP223 direct mode | Satu pad sentuh, arus sangat rendah |
| Audio amp | MAX98357A I²S | Amplifier digital ringkas untuk speaker alarm/ringtone |
| Speaker | 4 Ω 3 W | Headroom output; batasi volume firmware |
| Storage | MicroSD SPI 3,3 V | File ringtone yang diunggah |
| Battery | 1S Li-ion 1200 mAh protected pack | Tegangan nominal 3,7 V, penuh 4,2 V |

## Mengapa BQ24074

BQ24074 adalah charger linear 1 sel dengan tegangan charge 4,2 V, input 4,35–10,2 V, dan DPPM yang secara independen memasok beban sistem dan mengisi baterai. Dalam kondisi beban melebihi daya input, IC mengurangi arus pengisian; bila perlu, baterai menambah suplai sistem. Ini adalah perilaku power-path/load-sharing yang diinginkan, bukan sambungan baterai paralel langsung ke port USB.

OUT BQ24074 sekitar 4,4 V saat input tersedia. Karena itu OUT harus masuk ke regulator buck-boost 3,3 V, bukan pin 3V3 board. Pilih breakout yang benar-benar menggunakan BQ24074 (bukan BQ24072/75/79 yang mempunyai perilaku pin berbeda) dan pastikan nilai resistor ILIM/ISET/ITERM sesuai skema breakout.

## Catatan baterai 1200 mAh

Jangan menentukan arus charge berdasarkan kapasitas saja. Periksa datasheet atau label resmi sel. Untuk prototipe, gunakan pengaturan konservatif dan pantau suhu baterai, charger dan regulator. Jika tidak tersedia spesifikasi arus charge baterai, jangan mengasumsikan 1,5 A aman.

## Peran audio

MAX98357A + speaker digunakan untuk alarm, suara notifikasi, dan file ringtone lokal. Spotify dari HP dikendalikan melalui Android MediaSession; audio tetap keluar dari perangkat output Android. ESP32-C3 memiliki Bluetooth Low Energy, tidak Bluetooth Classic A2DP, sehingga jangan membeli MAX98357A dengan harapan ia menerima audio Spotify nirkabel dari C3.

## Kebutuhan file ringtone

Format awal yang disarankan untuk diuji: WAV PCM mono 16-bit 16 kHz. Upload ke Cloud, lalu device mengunduh file ke MicroSD ketika Wi-Fi aktif. Wajib sediakan fallback melodi sintetis bila file gagal dibaca.


## Flash partition requirement
The combined sketch plus secure TLS trust bundle exceeds the Arduino ESP32-C3 default 1.25 MiB app partition. The CI/build profile therefore uses **Huge APP (3 MB No OTA / 1 MB SPIFFS)**. This requires a genuine **4 MB flash** ESP32-C3 board and disables OTA firmware updates; firmware updates must be flashed over USB. Confirm the board's flash size before changing the partition layout. Do not select this profile on 2 MB flash variants.



## Catatan baterai cadangan RTC dan arus tidur
Periksa topologi modul DS3231 sebelum memasang baterai backup: modul dengan rangkaian pengisian LIR2032 tidak boleh diberi CR2032 non-rechargeable tanpa menonaktifkan rangkaian charging. Deep-sleep mengurangi konsumsi ESP32, tetapi bukan berarti semua modul mati; hitung/ukur arus gabungan regulator, RTC, TTP223, OLED, SD, dan amplifier.
