/*
  MOCHI ROBOT v1.0 - gantungan kunci ESP32-C3 SuperMini + OLED 0,96"
  ====================================================================
  Board   : ESP32C3 Dev Module (ESP32-C3 SuperMini), USB CDC On Boot = Enabled
  Library : Adafruit SSD1306 + Adafruit GFX  (WiFi, WebServer, Preferences = bawaan core ESP32)
  Wiring  : OLED VCC->3V3, GND->GND, SDA->GPIO0, SCL->GPIO1

  Pemakaian singkat
   - Robot hidup -> mata terbuka -> sekitar 2 detik kemudian layar menampilkan nama WiFi,
     sandi, dan alamat (bawaan: mobo / 12121212 / 192.168.4.1).
   - iPhone: Pengaturan > WiFi > Mochi-XXXX, lalu Safari ke http://192.168.4.1
   - Tombol BOOT: ketuk = kaget | tahan = senang | tahan 3 dtk = WiFi hidup/mati | tahan 10 dtk = reset
   - WiFi mati sendiri setelah 10 menit ditinggal (atur di halaman) supaya baterai awet.

  Peta file (cari "=== N." untuk lompat ke bagian)
    1 tipe data dan struct pengaturan      10 siklus energi (aktif - ngantuk - tidur)
    2 pin, OLED, variabel dasar            11 pengaturan tersimpan (NVS)
    3 utilitas (acak, waktu aman)          12 WiFi + server web + API
    4 OLED (mulai, kecerahan, hash layar)  13 susun target wajah + haluskan (tiap frame)
    5 menggambar wajah + layar info WiFi   14 tombol BOOT
    6 kedip acak (RNG)                     15 tes lewat Serial Monitor
    7 lirik acak (RNG)                     16 setup + loop
    8 KATALOG EFEK (tambah efek di sini)   17 halaman kontrol (HTML/CSS/JS)
    9 pelari efek + sutradara idle

  Ingin mengubah bawaan? Lihat struct Pengaturan (bagian 1) dan konstanta CPU_MHZ (bagian 2).
  Ingin menambah efek? Tulis fungsi fxNamaku(t) dan satu baris di tabel EFEK (bagian 8).
*/
#include <Wire.h>
#include <Adafruit_GFX.h>
#include <Adafruit_SSD1306.h>
#include <esp_random.h>
#include <stdarg.h>
#include <WiFi.h>
#include <WebServer.h>
#include <ESPmDNS.h>
#include <Preferences.h>
#include <WiFiClientSecure.h>
#include <HTTPClient.h>
#include <ArduinoJson.h>
#include <time.h>
#include <ESP_I2S.h>
#include <esp_sleep.h>

// ======================= 1. TIPE DATA (taruh di atas semua fungsi) =======================
enum Fase   : uint8_t { F_AKTIF, F_NGANTUK, F_TIDUR, F_LAYAR_MATI };
enum Bentuk : uint8_t { B_KOTAK, B_BUSUR, B_HATI, B_BINTANG, B_SPIRAL, B_X, B_PUTAR };
enum Kategori : uint8_t { K_UMUM, K_EMOSI, K_LUCU, K_TIDUR };
enum Notif    : uint8_t { N_TIDAK, N_WIFI_ON, N_WIFI_OFF, N_RESET };   // layar info yang menggantikan wajah

// Parameter wajah. Pasangan kiri/kanan berurutan supaya bisa diisi sekaligus (set2).
enum Param : uint8_t {
  P_GX, P_GY,               // arah pandang -1..1
  P_GAP, P_R,               // jarak antar mata, radius sudut
  P_WL, P_WR,               // lebar mata
  P_HL, P_HR,               // tinggi mata
  P_BL, P_BR,               // bukaan kelopak 0..1
  P_TL, P_TR,               // kelopak atas miring: + marah, - sedih
  P_UL, P_UR,               // kelopak bawah naik 0..1 (pipi senang)
  P_XL, P_YL, P_XR, P_YR,   // geser per mata (px)
  P_JUMLAH
};

const uint8_t F_KEDIP = 1;  // efek membiarkan kedip acak tetap jalan
const uint8_t F_LIRIK = 2;  // efek membiarkan lirik acak tetap jalan

struct DefEfek {
  const char *kode;         // id singkat (dipakai HP di Bagian 4)
  const char *nama;         // nama untuk daftar/menu
  uint8_t     kat;          // Kategori: K_UMUM, K_EMOSI, K_LUCU, K_TIDUR
  uint16_t    durasi;       // ms
  uint8_t     bobot[3];     // bobot undian idle: [aktif, ngantuk, tidur]
  uint8_t     flags;
  void      (*langkah)(uint32_t t);   // isi target wajah menurut t (ms sejak efek mulai)
  void      (*lapisan)(uint32_t t);   // hiasan gambar di atas wajah (boleh nullptr)
};
extern const DefEfek EFEK[];            // didefinisikan di bagian 8, dipakai oleh bagian menggambar

struct Pengaturan {
  uint8_t  kecerahan      = 207;   // 5..255 (kontras OLED)
  uint8_t  aktivitas      = 3;     // 1 tenang .. 5 lincah: seberapa sering aksi idle
  uint8_t  frekKedip      = 3;     // 1 jarang .. 5 sering
  uint16_t ngantukDetik   = 120;   // diam sekian detik -> ngantuk (0 = tidak pernah tidur)
  uint16_t tidurDetik     = 180;   // diam sekian detik -> tidur
  uint16_t layarMatiDetik = 0;     // tidur sekian detik -> layar mati (0 = tidak pernah)
  bool     putarLayar     = false; // true kalau OLED terpasang terbalik
  bool     wifiAwal       = true;  // WiFi menyala saat robot dihidupkan
  uint8_t  wifiMenit      = 10;    // WiFi mati otomatis setelah ditinggal sekian menit (0 = tidak pernah)
  bool     ledWifi        = false; // LED biru bawaan menyala saat WiFi aktif
  bool     petAktif       = true;  // kebutuhan dan mood otomatis bisa dimatikan dari aplikasi
  uint64_t maskIdle       = ~0ULL;          // bit ke-i = efek nomor i boleh muncul sendiri, hingga 63 efek
  char     ssid[16]       = "mobo"; // SSID hotspot default
  char     sandi[16]      = "12121212";
  char     homeSsid[33]   = "";
  char     homePass[65]   = "";
};
Pengaturan cfg;
char cloudDeviceId[68] = "";
char cloudToken[65] = "";
uint8_t modeDaya = 1; // 0 responsif, 1 seimbang, 2 hemat (belum deep-sleep)


// ======================= 2. PIN, OLED, DATA DASAR =======================
const int PIN_SDA    = 0;   // OLED SDA
const int PIN_SCL    = 1;   // OLED SCL
const int PIN_TOMBOL = 9;   // tombol BOOT bawaan (LOW saat ditekan)
const int PIN_LED    = 8;   // LED biru bawaan (menyala saat LOW)

const int PIN_TTP223 = 3;   // TTP223 active-high
const int PIN_RTC_INT = 4;  // DS3231 INT/SQW (active LOW)
const int PIN_I2S_BCLK = 5, PIN_I2S_LRCK = 6, PIN_I2S_DOUT = 7;
const uint32_t WAKTU_KETUK_MS = 420;
bool rtcReady = false;
bool ntpStarted = false;
uint32_t tNtpSync = 0, tNtpAttempt = 0;
String alarmStore = "[]";
String alarmRingtoneId = "builtin-1";
String alarmPlayingTone = "builtin-1";
time_t nextAlarmEpoch = 0;
bool alarmAktif = false, alarmAudioReady = false, wakeFromTouch = false;
uint32_t tAlarmStart = 0, tAlarmAudioTick = 0;
float alarmAudioPhase = 0.0f;
I2SClass alarmI2S;
bool musikCompanion = false;
bool sentuhRaw = false, sentuhStabil = false;
uint32_t tSentuhRaw = 0, tSentuhTerakhir = 0;
uint8_t jumlahKetuk = 0, gesturSentuh = 0;
uint32_t urutanSentuh = 0;

Adafruit_SSD1306 oled(128, 64, &Wire, -1);
uint8_t kebutuhanLapar=18, kebutuhanHaus=14, kebutuhanCapek=8;
bool mochiMarah=false, kebutuhanKotor=false;
uint32_t tTambahLapar=0, tTambahHaus=0, tTambahCapek=0, tSimpanKebutuhan=0, tMarahBerikutnya=0;
const uint32_t DIAM_MARAH_MS=180000UL;
bool gpxAktif=false;
char gpxArah[8]="N";
uint16_t gpxJarak=0, gpxTitik=0, gpxTotal=0;
uint8_t alamatOled=0x3C;
uint32_t hashLayar = 0;
uint8_t  kecerahanSekarang = 255;

//                               GX GY GAP R   WL  WR  HL  HR  BL BR TL TR UL UR XL YL XR YR
const float NILAI_DASAR[P_JUMLAH] = { 0, 0, 18, 10, 34, 34, 38, 38, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0 };
const float K_DASAR[P_JUMLAH]     = { .25f, .25f, .25f, .3f, .3f, .3f, .3f, .3f, .5f, .5f,
                                      .3f, .3f, .3f, .3f, .3f, .3f, .3f, .3f };
const uint32_t CPU_MHZ = 80;                        // 80 MHz hemat arus dibanding 160 MHz (WiFi tetap jalan). 0 = bawaan
const float SKALA_AKSI[5]  = { 2.0f, 1.4f, 1.0f, 0.7f, 0.45f };    // makin besar level, makin sering
const float SKALA_KEDIP[5] = { 1.7f, 1.3f, 1.0f, 0.75f, 0.55f };

float cur[P_JUMLAH], tgt[P_JUMLAH], kk[P_JUMLAH];   // nilai sekarang, target, kecepatan haluskan
Bentuk   bentuk = B_KOTAK;
Fase     fase = F_AKTIF;
uint32_t kini = 0;                                  // "sekarang": diambil sekali per putaran loop
uint32_t tMasukFase = 0, tAktif = 0;

// kedip
uint8_t  kdTahap = 0, kdJenis = 0, kdSisa = 0;      // tahap: 0 menunggu, 1 menutup, 2 membuka
uint16_t kdTutup = 110, kdBuka = 120;
float    kdTargetTutup = 0, kdKTutup = .5f, kdKBuka = .5f;
uint32_t tKedip = 0, kdWaktu = 0;

// lirik
float    lirikX = 0, lirikY = 0, getarX = 0, getarY = 0;
uint32_t tLirik = 0, tGetar = 0;

// efek
int      efekAktif = -1, efekTerakhir = -1, antrian[4], nAntri = 0;
uint32_t efekMulai = 0, tAksi = 0;
uint16_t efekDurasiAktif = 0;
int efekRiwayat[5] = {-1, -1, -1, -1, -1};
uint8_t jumlahEfekRiwayat = 0, posisiEfekRiwayat = 0;
uint8_t  efekVar = 0;                               // angka acak per pemutaran (variasi arah, dll.)
uint32_t tEfek = 0;                                 // ms sejak efek aktif mulai (untuk animasi gambar)
int      idxKaget = -1, idxSenang = -1, idxMarah = -1;
bool     efekAcak = false;                          // efek aktif berasal dari undian idle (bukan perintah)
bool     wifiAktif = false;
Notif    notif = N_TIDAK;                           // layar info yang menggantikan wajah sebentar
uint32_t notifSampai = 0, tInfoAwal = 0, tWifiAwal = 0;
int      notifDetik = 0;

// ======================= 3. UTILITAS =======================
bool  sudah(uint32_t now, uint32_t t) { return (int32_t)(now - t) >= 0; }   // aman saat millis() berputar
uint32_t sejak(uint32_t now, uint32_t t) { int32_t d = (int32_t)(now - t); return d < 0 ? 0 : (uint32_t)d; }
int   rnd(int a, int b) { return (int)random(a, b + 1); }                  // acak bulat, a..b inklusif
float rndf(float a, float b) { return a + (b - a) * (random(0, 10001) / 10000.0f); }
float klem(float v, float a, float b) { return v < a ? a : (v > b ? b : v); }
void  set2(int p, float v)  { tgt[p] = v; tgt[p + 1] = v; }                // isi mata kiri + kanan
void  setK2(int p, float v) { kk[p]  = v; kk[p + 1]  = v; }
float noise(uint32_t k) {                             // acak deterministik -1..1 (getar, percikan)
  uint32_t h = k * 2654435761u; h ^= h >> 15; h *= 2246822519u; h ^= h >> 13;
  return ((h & 1023) / 511.5f) - 1.0f;
}
float segitiga(float x) { x -= floorf(x); return x < 0.5f ? x * 2 : 2 - x * 2; }   // 0..1..0 tiap 1.0
int pusatX(int e) {                                   // pusat mata e (0 kiri, 1 kanan) di layar
  int s = (e == 0) ? -1 : 1;
  return (int)lroundf(64 + s * (cur[P_GAP] / 2 + cur[P_WL + e] / 2) + cur[P_GX] * 16 + cur[P_XL + 2 * e]);
}
int pusatY(int e) { return (int)lroundf(32 + cur[P_GY] * 8 + cur[P_YL + 2 * e]); }

// ======================= 4. OLED =======================
bool mulaiOled() {                                    // coba 3 kali: sebagian modul OLED butuh waktu setelah dinyalakan
  const uint8_t kandidat[2] = {0x3C, 0x3D};
  for (int coba = 0; coba < 3; coba++) {
    for (int i = 0; i < 2; i++) {
      if (oled.begin(SSD1306_SWITCHCAPVCC, kandidat[i])) { alamatOled = kandidat[i]; return true; }
    }
    delay(100);
  }
  return false;
}

void galatOled() {
  Serial.println("OLED tidak terdeteksi (alamat 0x3C / 0x3D). Cek kabel VCC, GND, SDA, SCL.");
  while (true) {                                      // LED kedip cepat = OLED bermasalah
    for (int i = 0; i < 4; i++) { digitalWrite(PIN_LED, LOW); delay(100); digitalWrite(PIN_LED, HIGH); delay(100); }
    if (mulaiOled()) ESP.restart();                   // OLED akhirnya terbaca (mis. kabel baru dicolok): mulai ulang bersih
  }
}

void aturKecerahan(uint8_t v) {
  if (v == kecerahanSekarang) return;
  kecerahanSekarang = v;
  oled.ssd1306_command(SSD1306_SETCONTRAST);
  oled.ssd1306_command(v);
}
uint8_t redup(uint8_t v, uint8_t bagi) { uint8_t r = v / bagi; return r < 2 ? 2 : r; }

uint8_t kecerahanFase() {                             // kecerahan layar sesuai fase (ngantuk/tidur lebih redup)
  if (fase == F_AKTIF) return cfg.kecerahan;
  return redup(cfg.kecerahan, fase == F_NGANTUK ? 2 : 8);
}

// kirim ke layar hanya kalau gambarnya berubah (hemat waktu I2C dan baterai)
void tampilkanBilaBerubah() {
  const uint8_t *b = oled.getBuffer();
  uint32_t h = 2166136261u;
  for (int i = 0; i < 1024; i++) { h ^= b[i]; h *= 16777619u; }
  if (h != hashLayar) { hashLayar = h; oled.display(); }
}

void sapaLayar() {
  oled.clearDisplay();
  oled.setTextColor(SSD1306_WHITE);
  oled.setTextSize(3);
  oled.setCursor(19, 2);  oled.print("MOCHI");
  oled.setCursor(19, 28); oled.print("ROBOT");
  oled.setTextSize(1);
  oled.setCursor(28, 56); oled.print("OLED OK 0x"); oled.print(alamatOled, HEX);
  oled.display();
  delay(900);
  hashLayar = 0;
}

void salinTeksAscii(char *tujuan, size_t kapasitas, const String &sumber) {
  if (!kapasitas) return;
  size_t n=0;
  for (size_t i=0; i<sumber.length() && n+1<kapasitas; i++) {
    char c=sumber[i];
    if (c>=32 && c<=126) tujuan[n++]=c;
  }
  tujuan[n]=0;
}

// ======================= 5. MENGGAMBAR WAJAH =======================
void gambarZ(int x, int y, int s) {                   // huruf Z dari tiga garis
  oled.drawLine(x, y, x + s, y, SSD1306_WHITE);
  oled.drawLine(x + s, y, x, y + s, SSD1306_WHITE);
  oled.drawLine(x, y + s, x + s, y + s, SSD1306_WHITE);
}

void miniHati(int x, int y, int sk) {                 // hati kecil 5x4 piksel, diperbesar sk kali
  static const uint8_t pola[4] = {0x0A, 0x1F, 0x0E, 0x04};
  for (int r = 0; r < 4; r++)
    for (int c = 0; c < 5; c++)
      if (pola[r] & (0x10 >> c)) oled.fillRect(x + c * sk, y + r * sk, sk, sk, SSD1306_WHITE);
}

void tetes(int x, int y) {                            // tetes air, ujung runcing di atas
  oled.fillCircle(x, y, 2, SSD1306_WHITE);
  oled.fillTriangle(x, y - 5, x - 2, y - 1, x + 2, y - 1, SSD1306_WHITE);
}

void kilau(int x, int y, int r) {                     // bintang kecil 4 sudut
  oled.drawFastHLine(x - r, y, 2 * r + 1, SSD1306_WHITE);
  oled.drawFastVLine(x, y - r, 2 * r + 1, SSD1306_WHITE);
  if (r >= 3) {
    oled.drawPixel(x - 1, y - 1, SSD1306_WHITE); oled.drawPixel(x + 1, y - 1, SSD1306_WHITE);
    oled.drawPixel(x - 1, y + 1, SSD1306_WHITE); oled.drawPixel(x + 1, y + 1, SSD1306_WHITE);
  }
}

void tandaSeru(int x, int y) {                        // tanda seru ! (3 px lebar)
  oled.fillRect(x, y, 3, 8, SSD1306_WHITE);
  oled.fillRect(x, y + 10, 3, 3, SSD1306_WHITE);
}

void tandaMarah(int x, int y) {                       // empat siku tebal, seperti simbol urat marah
  uint16_t c = SSD1306_WHITE;
  for (int d = 0; d < 2; d++) {
    oled.drawFastHLine(x - 6, y - 6 + d, 5, c); oled.drawFastVLine(x - 6 + d, y - 6, 5, c);
    oled.drawFastHLine(x + 2, y - 6 + d, 5, c); oled.drawFastVLine(x + 5 + d, y - 6, 5, c);
    oled.drawFastHLine(x - 6, y + 5 + d, 5, c); oled.drawFastVLine(x - 6 + d, y + 2, 5, c);
    oled.drawFastHLine(x + 2, y + 5 + d, 5, c); oled.drawFastVLine(x + 5 + d, y + 2, 5, c);
  }
}

void garisPipi(int x, int y) {                        // tiga garis miring /// tanda pipi merona
  for (int i = 0; i < 3; i++) oled.drawLine(x - 4 + i * 6, y, x - 7 + i * 6, y + 4, SSD1306_WHITE);
}

// ---- bentuk mata khusus (cx, cy = pusat mata) ----
void gambarBusur(int cx, int cy, int W) {             // mata senang ^ ^ : setengah cincin tebal 6 px
  int R = W / 2;
  oled.fillCircle(cx, cy, R, SSD1306_WHITE);
  oled.fillCircle(cx, cy, R - 6, SSD1306_BLACK);
  oled.fillRect(cx - R, cy + 1, 2 * R + 1, R, SSD1306_BLACK);
}

void gambarHati(int cx, int cy, int a) {              // a = setengah lebar hati
  int r = a / 2; if (r < 3) r = 3;
  int cyc = cy - r;
  oled.fillCircle(cx - r, cyc, r, SSD1306_WHITE);
  oled.fillCircle(cx + r, cyc, r, SSD1306_WHITE);
  oled.fillTriangle(cx - 2 * r + 1, cyc + r / 3, cx + 2 * r - 1, cyc + r / 3, cx, cyc + 3 * r, SSD1306_WHITE);
}

void gambarBintang(int cx, int cy, int R, float rot) {
  int px[10], py[10];
  for (int k = 0; k < 10; k++) {    float a = rot + k * PI / 5.0f - PI / 2.0f;
    float rr = (k % 2 == 0) ? R : R * 0.45f;
    px[k] = cx + (int)lroundf(rr * cosf(a));
    py[k] = cy + (int)lroundf(rr * sinf(a));
  }
  for (int k = 0; k < 10; k++) oled.fillTriangle(cx, cy, px[k], py[k], px[(k + 1) % 10], py[(k + 1) % 10], SSD1306_WHITE);
}

void gambarSpiral(int cx, int cy, int R, float putar) {  // spiral 3,5 putaran, berputar
  const float total = 7.0f * PI;
  int px = cx, py = cy;
  for (float a = 0; a <= total; a += 0.3f) {
    float r = 1.0f + a * (R - 1.0f) / total;
    int x = cx + (int)lroundf(r * cosf(a + putar)), y = cy + (int)lroundf(r * sinf(a + putar));
    if (a > 0) { oled.drawLine(px, py, x, y, SSD1306_WHITE); oled.drawLine(px + 1, py, x + 1, y, SSD1306_WHITE); }
    px = x; py = y;
  }
}

void gambarX(int cx, int cy, int a) {                 // mata X tebal
  for (int d = -1; d <= 1; d++) {
    oled.drawLine(cx - a + d, cy - a, cx + a + d, cy + a, SSD1306_WHITE);
    oled.drawLine(cx + a + d, cy - a, cx - a + d, cy + a, SSD1306_WHITE);
    oled.drawLine(cx - a, cy - a + d, cx + a, cy + a + d, SSD1306_WHITE);
    oled.drawLine(cx + a, cy - a + d, cx - a, cy + a + d, SSD1306_WHITE);
  }
}

void gambarPutar(int cx, int cy, int R, uint32_t t, int geser) {   // 8 titik berputar seperti loading
  static const uint8_t ukuran[8] = {3, 3, 2, 2, 1, 1, 0, 0};      // 0 = satu piksel
  int kepala = (int)((t / 85) % 8) + geser;
  for (int k = 0; k < 8; k++) {
    int rank = ((kepala - k) % 8 + 8) % 8;            // 0 = kepala, makin besar makin pudar
    float a = k * (PI / 4.0f) - PI / 2.0f;
    int x = cx + (int)lroundf(R * cosf(a)), y = cy + (int)lroundf(R * sinf(a));
    if (ukuran[rank] == 0) oled.drawPixel(x, y, SSD1306_WHITE);
    else oled.fillCircle(x, y, ukuran[rank], SSD1306_WHITE);
  }
}

void gambarWajah(uint32_t now) {
  oled.clearDisplay();
  for (int e = 0; e < 2; e++) {                       // e = 0 mata kiri, 1 mata kanan
    float h = cur[P_HL + e];
    int   W  = (int)lroundf(cur[P_WL + e]);
    int   cx = pusatX(e), cy = pusatY(e);

    switch (bentuk) {                                 // bentuk khusus menggantikan kotak
      case B_BUSUR:   gambarBusur(cx, cy + 8, W); continue;
      case B_HATI:    gambarHati(cx, cy, W * 9 / 20); continue;
      case B_BINTANG: gambarBintang(cx, cy, W * 9 / 20, tEfek / 400.0f); continue;
      case B_SPIRAL:  gambarSpiral(cx, cy, W * 47 / 100, tEfek / 140.0f); continue;
      case B_X:       gambarX(cx, cy, W * 7 / 20); continue;
      case B_PUTAR:   gambarPutar(cx, cy, W * 2 / 5, tEfek, e * 4); continue;
      default: break;
    }

    int hh = max(4, (int)lroundf(h * cur[P_BL + e]));
    int r  = min((int)lroundf(cur[P_R]), hh / 2);
    int x  = cx - W / 2, y = cy - hh / 2;
    oled.fillRoundRect(x, y, W, hh, r, SSD1306_WHITE);

    float tl = cur[P_TL + e];                         // kelopak atas miring
    if (tl > 0.03f || tl < -0.03f) {
      int d    = (int)lroundf(fabsf(tl) * hh * 0.7f);
      int xin  = (e == 0) ? x + W - 1 : x;            // sisi dekat hidung
      int xout = (e == 0) ? x : x + W - 1;
      if (tl > 0) oled.fillTriangle(xout, y - 1, xin, y - 1, xin, y + d, SSD1306_BLACK);    // marah
      else        oled.fillTriangle(xin, y - 1, xout, y - 1, xout, y + d, SSD1306_BLACK);   // sedih
    }
    float ul = cur[P_UL + e];                         // kelopak bawah naik (pipi)
    if (ul > 0.03f) {
      int off = (int)lroundf(ul * hh * 0.8f);
      oled.fillRoundRect(x - 1, y + hh - off, W + 2, hh, r, SSD1306_BLACK);
    }
  }

  if (fase == F_TIDUR && cur[P_BL] < 0.25f && sudah(now, tMasukFase + 900)) {   // Z melayang saat mata menutup
    uint32_t tt = (now / 150) * 150;                  // dikuantisasi: layar tak perlu dikirim tiap frame
    for (int i = 0; i < 3; i++) {
      float q = ((tt + i * 900UL) % 2700UL) / 2700.0f;
      gambarZ(100 + (int)(q * 14), 22 - (int)(q * 20), 5 + (int)(q * 4));
    }
  }
  if (efekAktif >= 0 && EFEK[efekAktif].lapisan) EFEK[efekAktif].lapisan(tEfek);
  const char *pesan=nullptr; char petunjuk[24];
  if(gpxAktif){snprintf(petunjuk,sizeof petunjuk,"GPX %s %um",gpxArah,(unsigned)gpxJarak);pesan=petunjuk;}
  else if(cfg.petAktif && mochiMarah) pesan="MARAH! AJAK MAIN";
  else if(cfg.petAktif && kebutuhanLapar>=70) pesan="LAPAR - BERI MAKAN";
  else if(cfg.petAktif && kebutuhanHaus>=70) pesan="HAUS - BERI MINUM";
  else if(cfg.petAktif && kebutuhanCapek>=75) pesan="CAPEK - ISTIRAHAT";
  if(pesan){oled.fillRect(0,55,128,9,SSD1306_BLACK);oled.setTextSize(1);oled.setTextColor(SSD1306_WHITE);oled.setCursor(1,56);oled.print(pesan);}
  if (musikCompanion) {
    oled.drawLine(24,17,26,10,SSD1306_WHITE); oled.drawLine(26,10,34,5,SSD1306_WHITE);
    oled.drawLine(34,5,48,3,SSD1306_WHITE); oled.drawLine(48,3,80,3,SSD1306_WHITE);
    oled.drawLine(80,3,94,5,SSD1306_WHITE); oled.drawLine(94,5,102,10,SSD1306_WHITE);
    oled.drawLine(102,10,104,17,SSD1306_WHITE);
    oled.fillRoundRect(17,17,9,20,3,SSD1306_WHITE);
    oled.fillRoundRect(102,17,9,20,3,SSD1306_WHITE);
    oled.setTextSize(1); oled.setTextColor(SSD1306_WHITE); oled.setCursor(111,0); oled.print("♫");
  }
  tampilkanBilaBerubah();
}

// ---- layar info WiFi / reset (menggantikan wajah sebentar) ----
void busurWifi(int cx, int cy, int r) {               // busur 90 derajat menghadap atas (lambang WiFi)
  for (float a = -2.356f; a <= -0.785f; a += 0.035f)
    oled.drawPixel(cx + (int)lroundf(r * cosf(a)), cy + (int)lroundf(r * sinf(a)), SSD1306_WHITE);
}

void ikonWifi(int cx, int cy, bool coret) {
  oled.fillCircle(cx, cy, 2, SSD1306_WHITE);
  for (int k = 1; k <= 3; k++) { busurWifi(cx, cy, 4 + k * 5); busurWifi(cx, cy, 5 + k * 5); }
  if (coret) {
    oled.drawLine(cx - 14, cy - 20, cx + 14, cy + 6, SSD1306_WHITE);
    oled.drawLine(cx - 14, cy - 19, cx + 14, cy + 7, SSD1306_WHITE);
  }
}

bool gambarNotif(uint32_t now) {                      // true = layar sedang menampilkan info, wajah ditunda
  if (notif == N_TIDAK) return false;
  if (notif != N_RESET && sudah(now, notifSampai)) { notif = N_TIDAK; hashLayar = 0; return false; }
  oled.clearDisplay();
  oled.setTextColor(SSD1306_WHITE);
  if (notif == N_WIFI_ON) {
    ikonWifi(112, 22, false);
    oled.setTextSize(2); oled.setCursor(0, 0); oled.print("WiFi ON");
    oled.setTextSize(1);
    oled.setCursor(0, 26); oled.print("Nama : "); oled.print(cfg.ssid);
    oled.setCursor(0, 37); oled.print("Sandi: "); oled.print(cfg.sandi);
    oled.setCursor(0, 48); oled.print("Buka : 192.168.4.1");
  } else if (notif == N_WIFI_OFF) {
    ikonWifi(36, 44, true);
    oled.setTextSize(2);
    oled.setCursor(66, 18); oled.print("WiFi");
    oled.setCursor(66, 38); oled.print("OFF");
  } else {                                            // hitung mundur reset
    oled.setTextSize(2); oled.setCursor(0, 0); oled.print("RESET?");
    oled.setTextSize(1);
    oled.setCursor(0, 20); oled.print("Tahan terus = reset");
    oled.setCursor(0, 30); oled.print("Lepas = batal");
    oled.setTextSize(4); oled.setCursor(96, 28); oled.print(notifDetik);
  }
  tampilkanBilaBerubah();
  return true;
}

// ======================= 6. KEDIP ACAK (RNG) =======================
uint32_t intervalKedip() {
  float ms = (random(100) < 10) ? rndf(6500, 9500)    // 10%: menatap lama tanpa kedip
                                : rndf(2200, 5800);   // selebihnya 2,2 - 5,8 detik
  if (fase == F_NGANTUK) ms = rndf(3000, 6000);
  return (uint32_t)(ms * SKALA_KEDIP[(int)klem(cfg.frekKedip, 1, 5) - 1]);
}

void pilihKedip() {
  int r = random(100);
  if (fase == F_NGANTUK) {                            // ngantuk: kedip berat dan lambat
    kdJenis = 2; kdSisa = 1; kdTutup = rnd(260, 420); kdBuka = 350;
    kdTargetTutup = 0; kdKTutup = .18f; kdKBuka = .15f;
  } else if (r < 70) {                                // 70% kedip biasa
    kdJenis = 0; kdSisa = 1; kdTutup = rnd(80, 140); kdBuka = 120;
    kdTargetTutup = 0; kdKTutup = .5f; kdKBuka = .5f;
  } else if (r < 85) {                                // 15% kedip ganda
    kdJenis = 1; kdSisa = 2; kdTutup = rnd(70, 110); kdBuka = rnd(90, 130);
    kdTargetTutup = 0; kdKTutup = .5f; kdKBuka = .5f;
  } else if (r < 93) {                                // 8% kedip pelan (seperti kucing)
    kdJenis = 2; kdSisa = 1; kdTutup = rnd(220, 320); kdBuka = 400;
    kdTargetTutup = 0; kdKTutup = .2f; kdKBuka = .18f;
  } else {                                            // 7% kedip setengah
    kdJenis = 3; kdSisa = 1; kdTutup = rnd(120, 180); kdBuka = 160;
    kdTargetTutup = .45f; kdKTutup = .4f; kdKBuka = .4f;
  }
}

void kontrolKedip(uint32_t now) {
  if (fase >= F_TIDUR) { kdTahap = 0; return; }
  switch (kdTahap) {
    case 0:
      if (sudah(now, tKedip)) { pilihKedip(); kdTahap = 1; kdWaktu = now; }
      break;
    case 1:
      if (sejak(now, kdWaktu) >= kdTutup) { kdTahap = 2; kdWaktu = now; }
      break;
    case 2:
      if (sejak(now, kdWaktu) >= kdBuka) {
        if (--kdSisa > 0) { kdTahap = 1; kdWaktu = now; }          // kedip kedua pada kedip ganda
        else { kdTahap = 0; tKedip = now + intervalKedip(); }
      }
      break;
  }
}

// ======================= 7. LIRIK ACAK (RNG) =======================
void kontrolLirik(uint32_t now) {
  if (fase >= F_TIDUR) { lirikX = 0; lirikY = 0.25f; getarX = getarY = 0; return; }
  if (sudah(now, tLirik)) {
    if (fase == F_NGANTUK) {
      lirikX = rndf(-0.4f, 0.4f); lirikY = rndf(0.15f, 0.45f);
      tLirik = now + rnd(2500, 5000);
    } else {
      int r = random(100);
      if (r < 30)      { lirikX = rndf(-0.25f, 0.25f); lirikY = rndf(-0.15f, 0.15f); }                // dekat tengah
      else if (r < 60) { lirikX = (random(2) ? 1 : -1) * rndf(0.5f, 1.0f); lirikY = rndf(-0.2f, 0.2f); } // ke samping
      else if (r < 75) { lirikX = rndf(-0.6f, 0.6f); lirikY = rndf(-0.5f, -0.3f); }                    // ke atas
      else if (r < 85) { lirikX = rndf(-0.6f, 0.6f); lirikY = rndf(0.3f, 0.5f); }                      // ke bawah
      else             { lirikX = rndf(-1.0f, 1.0f); lirikY = rndf(-0.5f, 0.5f); }                     // acak bebas
      tLirik = now + rnd(1500, 4000);
    }
  }
  if (sudah(now, tGetar)) {                           // getar kecil saat menatap (1 px)
    getarX = rndf(-0.06f, 0.06f); getarY = rndf(-0.06f, 0.06f);
    tGetar = now + rnd(350, 1100);
  }
}
// ======================= 8. KATALOG EFEK =======================
// Setiap efek = fungsi waktu murni: isi target (tgt[]) menurut t (ms sejak mulai).
// Yang tidak diisi otomatis kembali ke nilai dasar, jadi setelah selesai wajah
// kembali ke idle normal. "lapisan" = gambar tambahan di atas wajah (boleh nullptr).

// ---- umum ----
void fxCelingak(uint32_t t) {                         // 2600 ms: celingak-celinguk
  float arah = (efekVar & 1) ? 1.0f : -1.0f;
  float x = 0;
  if (t >= 200 && t < 1100) x = arah; else if (t >= 1100 && t < 2000) x = -arah;
  tgt[P_GX] = x; tgt[P_GY] = (x != 0) ? -0.1f : 0.0f;
}

void fxMikir(uint32_t t) {                            // 2400 ms: melirik ke atas, berpikir
  float arah = (efekVar & 1) ? 1.0f : -1.0f;
  if (t >= 150 && t < 1900) {
    tgt[P_GX] = 0.8f * arah; tgt[P_GY] = -0.9f;
    set2(P_HL, 32);
    tgt[P_HL + ((efekVar & 1) ? 0 : 1)] = 28;         // mata yang jauh sedikit mengecil
  }
}

void fxPenasaran(uint32_t t) {                        // 2800 ms: mata sisi luar membesar
  float arah = (efekVar & 1) ? 1.0f : -1.0f;
  if (t >= 2400) return;
  if (t >= 1300) arah = -arah;                        // setelah itu menoleh ke sisi lain
  if (t >= 200) {
    int luar = (arah > 0) ? 1 : 0, dalam = 1 - luar;
    tgt[P_GX] = 0.8f * arah;
    tgt[P_HL + luar] = 46; tgt[P_WL + luar] = 36;
    tgt[P_HL + dalam] = 34; tgt[P_WL + dalam] = 32;
  }
}

void fxFokus(uint32_t t) {                            // 2000 ms: menyipit, fokus
  float arah = (efekVar & 1) ? 1.0f : -1.0f;
  if (t >= 150 && t < 1700) {
    set2(P_TL, 0.45f); set2(P_BL, 0.75f);
    tgt[P_GX] = 0.35f * arah; tgt[P_GY] = -0.05f;
  }
}

void fxSinis(uint32_t t) {                            // 2400 ms: lirikan sinis ke samping
  float arah = (efekVar & 1) ? 1.0f : -1.0f;
  if (t >= 150 && t < 2100) {
    set2(P_BL, 0.5f); set2(P_TL, 0.12f);
    tgt[P_GX] = ((t < 1200) ? 1.0f : -0.6f) * arah; tgt[P_GY] = 0.05f;
    tgt[P_WL + ((arah > 0) ? 0 : 1)] = 30;            // mata yang dekat sedikit lebih kecil
  }
}

void fxMelamun(uint32_t t) {                          // 3600 ms: melamun, menatap kejauhan
  float arah = (efekVar & 1) ? 1.0f : -1.0f;
  if (t >= 200 && t < 3300) {
    set2(P_BL, 0.62f);
    tgt[P_GX] = (0.55f + 0.2f * sinf(t / 600.0f)) * arah; tgt[P_GY] = -0.55f;
  }
}
void lyMelamun(uint32_t t) {                          // gelembung pikiran bertambah satu per satu
  if (t < 500 || t >= 3300) return;
  int n = (int)((t - 500) / 400) + 1; if (n > 3) n = 3;
  int sx = (efekVar & 1) ? 1 : -1;
  for (int k = 0; k < n; k++) {
    int bx = 64 + sx * (36 + k * 8), by = 24 - k * 9;
    oled.fillCircle(bx, by, 2 + k, SSD1306_BLACK);    // lingkar hitam supaya terlihat di atas mata
    oled.drawCircle(bx, by, 1 + k, SSD1306_WHITE);
  }
}

void bolaPos(uint32_t t, int &bx, int &by) {          // lintasan bola memantul
  float u = t / 1000.0f;
  bx = 64 + (int)(54 * sinf(u * 2.1f));
  by = 56 - (int)(44 * fabsf(sinf(u * 4.2f)));
}
void fxBola(uint32_t t) {                             // 3400 ms: mata mengikuti bola
  int bx, by; bolaPos(t, bx, by);
  tgt[P_GX] = klem((bx - 64) / 54.0f, -1, 1);
  tgt[P_GY] = klem((by - 34) / 28.0f, -0.6f, 0.6f);
}
void lyBola(uint32_t t) {
  int bx, by; bolaPos(t, bx, by);
  oled.fillCircle(bx, by, 5, SSD1306_BLACK);          // lingkar hitam supaya terlihat di atas mata
  oled.fillCircle(bx, by, 3, SSD1306_WHITE);
}

void fxKedipCepat(uint32_t t) {                       // 1500 ms: kedip-kedip genit
  if (t < 1300) {
    set2(P_BL, ((t % 220) < 100) ? 0.0f : 1.0f); setK2(P_BL, 0.7f);
    set2(P_UL, 0.25f);
  }
}

void fxPutarMata(uint32_t t) {                        // 2200 ms: memutar bola mata
  if (t >= 250 && t < 2000) {
    float a = (t - 250) / 1750.0f * 2.0f * PI - PI / 2.0f;
    tgt[P_GX] = cosf(a); tgt[P_GY] = sinf(a) * 0.9f; set2(P_BL, 0.7f);
  }
}

// ---- emosi ----
void fxSenang(uint32_t t) {                           // 2200 ms: mata ^ ^ sambil bergoyang
  bentuk = B_BUSUR;
  float b = sinf(t / 110.0f) * 2.0f;
  tgt[P_YL] = b; tgt[P_YR] = b;
}

void fxKaget(uint32_t t) {                            // 1200 ms: mata membesar
  set2(P_WL, 40); set2(P_HL, (t < 150) ? 48 : 44);
  set2(P_BL, 1.0f); setK2(P_BL, 0.6f);
  tgt[P_GX] = 0; tgt[P_GY] = -0.1f;
}
void lyKaget(uint32_t t) { if (t < 800) tandaSeru(62, 0); }

void fxCinta(uint32_t t) {                            // 3200 ms: mata hati berdenyut
  bentuk = B_HATI;
  set2(P_WL, 34 + 4 * sinf(t / 130.0f));
  tgt[P_GY] = -0.05f;
}
void lyCinta(uint32_t t) {                            // hati kecil melayang naik
  for (int i = 0; i < 3; i++) {
    float q = ((t + i * 900UL) % 2700UL) / 2700.0f;
    int x = (i == 0) ? 6 : (i == 1 ? 60 : 112);
    miniHati(x + (int)(sinf(q * 9 + i) * 3), 58 - (int)(q * 54), (i == 1) ? 1 : 2);
  }
}

void fxBintang(uint32_t t) {                          // 2800 ms: mata bintang berputar
  bentuk = B_BINTANG;
  set2(P_WL, 34 + 3 * sinf(t / 100.0f));
}
void lyBintang(uint32_t t) {                          // kilau berkedip di sekitar
  static const int8_t pos[5][2] = {{8, 10}, {118, 12}, {10, 54}, {116, 52}, {64, 6}};
  for (int i = 0; i < 5; i++) kilau(pos[i][0], pos[i][1], 1 + (int)(segitiga(t / 500.0f + i * 0.27f) * 3));
}

void fxKetawa(uint32_t t) {                           // 2400 ms: terpingkal-pingkal
  bentuk = B_BUSUR;
  float b = -fabsf(sinf(t / 85.0f)) * 3.5f;
  tgt[P_YL] = b; tgt[P_YR] = b; kk[P_YL] = kk[P_YR] = 0.7f;
}

void fxMalu(uint32_t t) {                             // 2800 ms: malu-malu
  if (t >= 150 && t < 2600) {
    set2(P_WL, 30); set2(P_HL, 32); set2(P_UL, 0.55f); set2(P_BL, 0.8f);
    tgt[P_GX] = -0.7f + 0.15f * sinf(t / 300.0f); tgt[P_GY] = 0.5f;
  }
}
void lyMalu(uint32_t t) {                             // garis pipi merona
  if (t < 350 || t >= 2500) return;
  for (int e = 0; e < 2; e++) garisPipi(pusatX(e), pusatY(e) + 15);
}

void fxGugup(uint32_t t) {                            // 2600 ms: gugup, mata gelisah
  if (t >= 150 && t < 2400) {
    set2(P_WL, 30); set2(P_HL, 32); set2(P_TL, -0.2f);
    tgt[P_GX] = noise(t / 130 + efekVar) * 0.9f; tgt[P_GY] = noise(t / 130 + efekVar + 50) * 0.3f;
    kk[P_GX] = kk[P_GY] = 0.6f;
  }
}
void lyGugup(uint32_t t) {                            // keringat dingin menetes
  if (t < 400 || t >= 2400) return;
  float q = ((t - 400) % 900) / 900.0f;
  tetes(104, 8 + (int)(q * 26));
}

void fxMarah(uint32_t t) {                            // 2400 ms: marah, gemetar menahan
  set2(P_TL, 0.7f); set2(P_BL, 0.85f); tgt[P_GAP] = 16;
  if (t >= 200 && t < 2000) {
    float g = ((t / 45) % 2) ? 2.0f : -2.0f;
    tgt[P_XL] = g; tgt[P_XR] = g; kk[P_XL] = kk[P_XR] = 0.9f;
  }
}
void lyMarah(uint32_t t) { if (t >= 150 && t < 2100 && ((t / 220) % 2 == 0)) tandaMarah(110, 9); }

void fxSedih(uint32_t t) {                            // 3200 ms: sedih, menangis
  set2(P_TL, -0.6f); set2(P_BL, 0.85f); tgt[P_GY] = 0.45f;
  if (t % 1000 > 800) { tgt[P_YL] = 1.0f; tgt[P_YR] = 1.0f; }     // sesenggukan
}
void lySedih(uint32_t t) {                            // air mata jatuh dari satu mata
  if (t < 700) return;
  int e = efekVar & 1;
  float q = ((t - 700) % 1300) / 1300.0f;
  int y0 = pusatY(e) + (int)(cur[P_HL + e] * cur[P_BL + e] / 2) - 2;
  tetes(pusatX(e) + (e == 0 ? -8 : 8), y0 + (int)(q * (60 - y0)));
}

// ---- lucu / robot ----
void fxPusing(uint32_t t) {                           // 3200 ms: pusing, mata spiral
  bentuk = B_SPIRAL;
  tgt[P_GX] = sinf(t / 350.0f) * 0.5f; tgt[P_GY] = 0.1f * cosf(t / 350.0f);
  set2(P_WL, 32);
}
void lyPusing(uint32_t t) {                           // tiga bintang berputar di atas kepala
  for (int i = 0; i < 3; i++) {
    float a = t / 260.0f + i * 2.0944f;
    kilau(64 + (int)(30 * cosf(a)), 6 + (int)(3 * sinf(a)), 2);
  }
}

void fxMati(uint32_t t) {                             // 2000 ms: mata X lalu hidup lagi
  if (t < 1500) {
    bentuk = B_X;
    float g = (t < 400) ? (((t / 40) % 2) ? 2.0f : -2.0f) : 0.0f;
    tgt[P_XL] = g; tgt[P_XR] = g; kk[P_XL] = kk[P_XR] = 0.9f;
  } else if (t < 1800) {
    set2(P_WL, 38); set2(P_HL, 42); setK2(P_BL, 0.6f);
  }
}

void fxGlitch(uint32_t t) {                           // 1600 ms: gangguan sinyal
  float n1 = noise(t / 40 + efekVar), n2 = noise(t / 40 + efekVar + 99);
  tgt[P_XL] = n1 * 4; tgt[P_XR] = n2 * 4; kk[P_XL] = kk[P_XR] = 0.9f;
  tgt[P_HL] = 38 + n2 * 6; tgt[P_HR] = 38 + n1 * 6; kk[P_HL] = kk[P_HR] = 0.9f;
  if ((t / 80) % 5 == 3) { set2(P_BL, 0.15f); setK2(P_BL, 0.9f); }
}
void lyGlitch(uint32_t t) {                           // geser baris layar secara acak
  (void)t;
  uint8_t *b = oled.getBuffer();
  for (int p = 0; p < 8; p++) {
    if (random(100) >= 40) continue;
    int dx = rnd(-12, 12);
    uint8_t *row = b + p * 128;
    if (dx > 0)      { memmove(row + dx, row, 128 - dx); memset(row, 0, dx); }
    else if (dx < 0) { memmove(row, row - dx, 128 + dx); memset(row + 128 + dx, 0, -dx); }
    if (random(100) < 8) for (int x = 0; x < 128; x++) row[x] ^= 0xFF;
  }
}

void fxBersin(uint32_t t) {                           // 2600 ms: ah... ah... hachoo!
  if (t < 900) {
    tgt[P_GY] = -0.5f; set2(P_BL, 0.7f + 0.3f * (t / 900.0f));
    float g = ((t / 90) % 2) ? 0.8f : -0.8f; tgt[P_XL] = g; tgt[P_XR] = g;
  } else if (t < 1900) {
    set2(P_BL, 0.05f); setK2(P_BL, 0.8f); tgt[P_GY] = 0.9f;
  }
}
void lyBersin(uint32_t t) {                           // percikan keluar
  if (t < 900 || t >= 1700) return;
  float k = (t - 900) / 800.0f;
  for (int i = 0; i < 9; i++) {
    float a = PI / 2.0f + noise(i * 31 + 7) * 1.2f;
    float v = 20 + 25 * fabsf(noise(i * 13 + 3));
    oled.fillRect(64 + (int)(cosf(a) * v * k * 1.6f), 40 + (int)(sinf(a) * v * k), 2, 2, SSD1306_WHITE);
  }
}

void fxMenguap(uint32_t t) {                          // 3200 ms: menguap
  float b;
  if (t < 1000)      b = 0.6f - 0.55f * (t / 1000.0f);
  else if (t < 2200) b = 0.05f;
  else               b = 0.05f + (t - 2200) / 1000.0f * 0.95f;
  set2(P_BL, klem(b, 0.05f, 1.0f)); setK2(P_BL, 0.5f);
  tgt[P_GY] = -0.2f;
  if (t >= 1000 && t < 2200) { float g = ((t / 70) % 2) ? 0.6f : -0.6f; tgt[P_XL] = g; tgt[P_XR] = g; }
}
void lyMenguap(uint32_t t) {                          // mulut ternganga lalu menutup
  float q = 0;
  if (t >= 500 && t < 1300)       q = (t - 500) / 800.0f;
  else if (t >= 1300 && t < 1900) q = 1.0f;
  else if (t >= 1900 && t < 2600) q = 1.0f - (t - 1900) / 700.0f;
  if (q <= 0) return;
  int h = 3 + (int)(q * 13);
  oled.fillRoundRect(55, 62 - h, 18, h, h / 2, SSD1306_WHITE);
}

void fxNgumpet(uint32_t t) {                          // 3600 ms: petak umpet
  float oy = 52, gx = 0;
  if (t < 500)        oy = 52;
  else if (t < 1100)  oy = 20;                        // mengintip dari bawah layar
  else if (t < 1900)  { oy = 20; gx = (t < 1500) ? -1.0f : 1.0f; }
  else if (t < 2500)  oy = 52;                        // sembunyi lagi
  else if (t < 3300)  { oy = 0; bentuk = B_BUSUR; }   // muncul: "baa!"
  else                oy = 0;
  tgt[P_YL] = oy; tgt[P_YR] = oy; tgt[P_GX] = gx;
  kk[P_YL] = kk[P_YR] = 0.3f;
}

void fxLoading(uint32_t t) {                          // 2600 ms: mata jadi indikator loading
  (void)t;
  bentuk = B_PUTAR;
  set2(P_WL, 34);
}

float scanX(uint32_t t) { return 6 + segitiga(t / 1500.0f) * 116; }
void fxScan(uint32_t t) {                             // 3000 ms: memindai, mata mengikuti garis
  set2(P_BL, 0.2f);
  tgt[P_GX] = klem((scanX(t) - 64) / 50.0f, -1, 1); tgt[P_GY] = 0;
}
void lyScan(uint32_t t) {
  int x = (int)scanX(t);
  oled.drawFastVLine(x, 0, 64, SSD1306_WHITE); oled.drawFastVLine(x + 1, 0, 64, SSD1306_WHITE);
  oled.drawFastHLine(x - 4, 0, 10, SSD1306_WHITE); oled.drawFastHLine(x - 4, 63, 10, SSD1306_WHITE);
}

void fxKedipSebelah(uint32_t t) {                     // 1400 ms: kedip sebelah mata
  int m = efekVar & 1;                                // 0 = kiri berkedip, 1 = kanan
  if (t >= 200 && t < 1000) {
    tgt[P_BL + m] = 0.05f; kk[P_BL + m] = 0.6f;
    tgt[P_UL + (1 - m)] = 0.4f;                       // mata satunya ikut tersenyum
  }
}
void lyKedipSebelah(uint32_t t) {
  if (t >= 250 && t < 1100) {
    int m = efekVar & 1;
    kilau(pusatX(m) + (m ? 24 : -24), 9, 2 + (int)(segitiga(t / 300.0f) * 2));
  }
}

// ---- khusus fase ngantuk / tidur ----
void fxTerkantuk(uint32_t t) {                        // 2400 ms: terkantuk-kantuk lalu tersentak
  if (t < 900) {
    set2(P_BL, 0.1f); setK2(P_BL, 0.12f); tgt[P_GY] = 0.6f;
  } else if (t < 1300) {
    set2(P_BL, 1.0f); setK2(P_BL, 0.6f); tgt[P_GY] = -0.3f;
    set2(P_WL, 38); set2(P_HL, 42);
  }
}

void fxTersentak(uint32_t t) {                        // 900 ms (saat tidur): terkejut sebentar
  if (t < 450) { set2(P_BL, 0.55f); setK2(P_BL, 0.5f); tgt[P_GY] = -0.1f; }
}

void fxMengintip(uint32_t t) {                        // 2600 ms (saat tidur): mengintip celah kecil
  float arah = (efekVar & 1) ? 1.0f : -1.0f;
  if (t >= 300 && t < 2000) {
    set2(P_BL, 0.3f); setK2(P_BL, 0.25f);
    tgt[P_GX] = (t < 1100) ? 0.7f * arah : -0.7f * arah; tgt[P_GY] = 0.1f;
  }
}

void fxMimpi(uint32_t t) {                            // 2000 ms (saat tidur): mimpi indah
  if (t >= 200 && t < 1700) bentuk = B_BUSUR;
}


void fxBingung(uint32_t t) {                        // ragu: alis tidak simetris, pandangan berpindah
  float arah = (efekVar & 1) ? 1.0f : -1.0f;
  tgt[P_TL] = 0.28f; tgt[P_TR] = -0.22f;
  set2(P_HL, 35); set2(P_WL, 32);
  tgt[P_GX] = (t < 900) ? 0.55f * arah : (t < 1750 ? -0.65f * arah : 0.1f);
  tgt[P_GY] = -0.15f;
}
void lyBingung(uint32_t t) {
  if (t > 1900) return;
  oled.setTextColor(SSD1306_WHITE); oled.setTextSize(2);
  oled.setCursor(108, 3 + (int)(2 * sinf(t / 180.0f))); oled.print("?");
  oled.setTextSize(1);
}

void fxBangga(uint32_t t) {                         // bangga: mata tersenyum, dagu sedikit terangkat
  bentuk = B_BUSUR;
  set2(P_UL, 0.18f); set2(P_WL, 32);
  tgt[P_GY] = -0.48f;
  tgt[P_GX] = 0.10f * sinf(t / 430.0f);
  tgt[P_YL] = tgt[P_YR] = -1.5f * sinf(t / 260.0f);
}
void lyBangga(uint32_t t) {
  if (t < 250 || t > 2000) return;
  kilau(108, 9, 2 + (int)(segitiga(t / 420.0f) * 2));
}

void fxSemangat(uint32_t t) {                       // antusias: mata membesar dan memantul
  float bounce = sinf(t / 105.0f);
  set2(P_HL, 43.0f + 3.0f * fabsf(bounce));
  set2(P_WL, 37);
  set2(P_BL, 1.0f);
  tgt[P_GY] = -0.35f + 0.12f * bounce;
  tgt[P_YL] = tgt[P_YR] = -2.0f * fabsf(bounce);
}
void lySemangat(uint32_t t) {
  if (t < 250 || t > 2100) return;
  kilau(12, 12 + (int)(3 * sinf(t / 120.0f)), 2);
  kilau(116, 18 + (int)(4 * cosf(t / 150.0f)), 2);
}

void fxCemas(uint32_t t) {                          // cemas: mata agak turun, gerak kecil tidak stabil
  if (t >= 2500) return;
  set2(P_WL, 31); set2(P_HL, 34);
  set2(P_TL, -0.22f); set2(P_BL, 0.88f);
  tgt[P_GX] = noise(t / 210 + efekVar) * 0.48f;
  tgt[P_GY] = 0.38f + noise(t / 240 + efekVar + 31) * 0.12f;
  kk[P_GX] = kk[P_GY] = 0.48f;
}
void lyCemas(uint32_t t) {
  if (t < 550 || t > 2300) return;
  float q = ((t - 550) % 1200) / 1200.0f;
  tetes(112, 9 + (int)(q * 24));
  if ((t / 350) % 2 == 0) oled.drawPixel(14, 11, SSD1306_WHITE);
}

void fxJengkel(uint32_t t) {                        // kesal: satu alis turun, mata menyipit ke samping
  float arah = (efekVar & 1) ? 1.0f : -1.0f;
  set2(P_WL, 31); set2(P_HL, 30);
  tgt[P_TL] = 0.48f; tgt[P_TR] = 0.18f;
  set2(P_BL, 0.72f);
  tgt[P_GX] = (t < 1150 ? 0.82f : -0.35f) * arah;
  tgt[P_GY] = 0.16f;
  if (t > 1500) { tgt[P_XL] = tgt[P_XR] = 1.2f * sinf(t / 80.0f); }
}

void fxMager(uint32_t t) {                          // malas: kelopak berat, lirikan pelan
  set2(P_BL, 0.52f); set2(P_HL, 31);
  set2(P_TL, -0.12f);
  tgt[P_GY] = 0.55f + 0.08f * sinf(t / 500.0f);
  tgt[P_GX] = 0.28f * sinf(t / 650.0f + (efekVar & 7));
  setK2(P_BL, 0.18f);
}

void fxKedipSenyum(uint32_t t) {                     // kedip genit lalu senyum kedua mata
  int m = efekVar & 1;
  bentuk = (t > 900) ? B_BUSUR : B_KOTAK;
  if (t >= 180 && t < 850) {
    tgt[P_BL + m] = 0.04f; kk[P_BL + m] = 0.72f;
    tgt[P_UL + (1 - m)] = 0.28f;
  } else if (t >= 1050) {
    set2(P_UL, 0.3f); set2(P_BL, 0.92f);
  }
}
void lyKedipSenyum(uint32_t t) {
  if (t > 1000 && t < 1500) miniHati((efekVar & 1) ? 108 : 10, 12, 2);
}

void fxPanik(uint32_t t) {                           // panik: mata melebar, arah pandang cepat berubah
  float arah = (efekVar & 1) ? 1.0f : -1.0f;
  set2(P_WL, 39); set2(P_HL, 44);
  set2(P_BL, ((t / 260) % 4 == 2) ? 0.18f : 1.0f);
  tgt[P_GX] = ((t / 330) % 2) ? 0.9f * arah : -0.9f * arah;
  tgt[P_GY] = (t < 800) ? -0.55f : 0.28f;
  set2(P_TL, -0.28f);
}
void lyPanik(uint32_t t) {
  if (t < 1000 || t > 1750) return;
  tandaSeru(8, 8); tandaSeru(115, 8);
}

void fxHiper(uint32_t t) {                           // terlalu bersemangat: pantulan mata asimetris
  float a = sinf(t / 92.0f + (efekVar & 7));
  set2(P_WL, 34 + 4 * fabsf(a));
  tgt[P_HL] = 39 + 5 * a; tgt[P_HR] = 39 - 5 * a;
  tgt[P_GX] = 0.42f * sinf(t / 145.0f);
  tgt[P_GY] = 0.38f * cosf(t / 125.0f);
  kk[P_GX] = kk[P_GY] = 0.72f;
}
void lyHiper(uint32_t t) {
  if (t > 2400) return;
  kilau(8 + (int)(5 * segitiga(t / 170.0f)), 10, 2);
  kilau(119 - (int)(5 * segitiga(t / 190.0f)), 52, 2);
}

void fxLapar(uint32_t t) {                           // lapar: mata menunduk dan mengecil
  set2(P_HL, 29); set2(P_WL, 32);
  set2(P_BL, 0.72f); set2(P_TL, -0.18f);
  tgt[P_GY] = 0.62f;
  tgt[P_GX] = 0.16f * sinf(t / 380.0f);
}
void lyLapar(uint32_t t) {
  if (t < 300 || t > 2450) return;
  // piring kecil dan bentuk onigiri sederhana
  oled.drawRoundRect(99, 43, 25, 12, 3, SSD1306_WHITE);
  oled.fillTriangle(105, 41, 112, 26, 119, 41, SSD1306_WHITE);
  oled.drawTriangle(108, 39, 112, 30, 116, 39, SSD1306_BLACK);
}

void fxHaus(uint32_t t) {                            // haus: mata mengikuti tetes dari bawah
  set2(P_HL, 34); set2(P_WL, 32);
  set2(P_BL, 0.82f);
  tgt[P_GY] = (t < 1000) ? 0.52f : -0.28f;
  tgt[P_GX] = 0.18f * sinf(t / 300.0f);
  if (t > 1400 && t < 1900) set2(P_BL, 0.22f);
}
void lyHaus(uint32_t t) {
  if (t < 200 || t > 2500) return;
  float q = fmodf(t / 650.0f, 1.0f);
  tetes(110, 8 + (int)(q * 38));
}

void fxSakit(uint32_t t) {                           // kurang sehat: mata berat dan getar halus
  set2(P_HL, 30); set2(P_BL, 0.66f);
  tgt[P_TL] = -0.32f; tgt[P_TR] = -0.08f;
  tgt[P_GY] = 0.42f;
  tgt[P_GX] = 0.12f * sinf(t / 75.0f);
  kk[P_GX] = 0.68f;
}
void lySakit(uint32_t t) {
  if (t > 2300) return;
  // tanda plus kecil di sudut layar
  oled.drawFastHLine(109, 10, 10, SSD1306_WHITE);
  oled.drawFastVLine(114, 5, 10, SSD1306_WHITE);
}

void fxCuriga(uint32_t t) {                           // curiga: satu mata menyipit, lalu menatap balik
  int m = efekVar & 1;
  set2(P_WL, 33); set2(P_HL, 37);
  tgt[P_HL + m] = 25;
  tgt[P_TL + m] = 0.32f;
  tgt[P_GX] = (t < 900) ? ((m == 0) ? -0.78f : 0.78f) : ((m == 0) ? 0.3f : -0.3f);
  tgt[P_GY] = 0.02f;
}
void lyCuriga(uint32_t t) {
  if (t > 1750) return;
  oled.drawCircle(112, 12, 5, SSD1306_WHITE);
  oled.drawLine(116, 16, 122, 22, SSD1306_WHITE);
}

//  kode            nama                kategori  ms   bobot {aktif,ngantuk,tidur}  flags    langkah          lapisan
const DefEfek EFEK[] = {
  { "celingak",     "Celingak-celinguk", K_UMUM,  2600, {8, 0, 0}, F_KEDIP, fxCelingak,     nullptr },
  { "mikir",        "Berpikir",          K_UMUM,  2400, {6, 0, 0}, F_KEDIP, fxMikir,        nullptr },
  { "penasaran",    "Penasaran",         K_UMUM,  2800, {6, 0, 0}, F_KEDIP, fxPenasaran,    nullptr },
  { "fokus",        "Menyipit fokus",    K_UMUM,  2000, {4, 0, 0}, 0,       fxFokus,        nullptr },
  { "sinis",        "Lirikan sinis",     K_UMUM,  2400, {4, 0, 0}, 0,       fxSinis,        nullptr },
  { "melamun",      "Melamun",           K_UMUM,  3600, {4, 0, 0}, F_KEDIP, fxMelamun,      lyMelamun },
  { "bola",         "Ikuti bola",        K_UMUM,  3400, {3, 0, 0}, 0,       fxBola,         lyBola },
  { "kedipcepat",   "Kedip-kedip",       K_UMUM,  1500, {4, 0, 0}, 0,       fxKedipCepat,   nullptr },
  { "putarmata",    "Putar mata",        K_UMUM,  2200, {3, 0, 0}, 0,       fxPutarMata,    nullptr },
  { "senang",       "Senang",            K_EMOSI, 2200, {5, 0, 0}, 0,       fxSenang,       nullptr },
  { "kaget",        "Kaget",             K_EMOSI, 1200, {2, 0, 0}, 0,       fxKaget,        lyKaget },
  { "cinta",        "Mata hati",         K_EMOSI, 3200, {3, 0, 0}, 0,       fxCinta,        lyCinta },
  { "bintang",      "Mata bintang",      K_EMOSI, 2800, {3, 0, 0}, 0,       fxBintang,      lyBintang },
  { "ketawa",       "Ketawa",            K_EMOSI, 2400, {4, 0, 0}, 0,       fxKetawa,       nullptr },
  { "malu",         "Malu-malu",         K_EMOSI, 2800, {3, 0, 0}, 0,       fxMalu,         lyMalu },
  { "gugup",        "Gugup",             K_EMOSI, 2600, {2, 0, 0}, 0,       fxGugup,        lyGugup },
  { "marah",        "Marah",             K_EMOSI, 2400, {2, 0, 0}, 0,       fxMarah,        lyMarah },
  { "sedih",        "Sedih",             K_EMOSI, 3200, {2, 0, 0}, 0,       fxSedih,        lySedih },
  { "pusing",       "Pusing",            K_LUCU,  3200, {2, 0, 0}, 0,       fxPusing,       lyPusing },
  { "mati",         "Mata X",            K_LUCU,  2000, {2, 0, 0}, 0,       fxMati,         nullptr },
  { "glitch",       "Glitch",            K_LUCU,  1600, {3, 0, 0}, 0,       fxGlitch,       lyGlitch },
  { "bersin",       "Bersin",            K_LUCU,  2600, {2, 0, 0}, 0,       fxBersin,       lyBersin },
  { "menguap",      "Menguap",           K_LUCU,  3200, {3, 5, 0}, 0,       fxMenguap,      lyMenguap },
  { "ngumpet",      "Petak umpet",       K_LUCU,  3600, {3, 0, 0}, 0,       fxNgumpet,      nullptr },
  { "loading",      "Loading",           K_LUCU,  2600, {3, 0, 0}, 0,       fxLoading,      nullptr },
  { "scan",         "Memindai",          K_LUCU,  3000, {3, 0, 0}, 0,       fxScan,         lyScan },
  { "kedipsebelah", "Kedip sebelah",     K_LUCU,  1400, {4, 0, 0}, 0,       fxKedipSebelah, lyKedipSebelah },
  { "terkantuk",    "Terkantuk-kantuk",  K_TIDUR, 2400, {0, 6, 0}, 0,       fxTerkantuk,    nullptr },
  { "tersentak",    "Tersentak",         K_TIDUR,  900, {0, 0, 4}, 0,       fxTersentak,    nullptr },
  { "mengintip",    "Mengintip",         K_TIDUR, 2600, {0, 0, 4}, 0,       fxMengintip,    nullptr },
  { "mimpi",        "Mimpi indah",       K_TIDUR, 2000, {0, 0, 4}, 0,       fxMimpi,        nullptr },
  { "bingung",      "Bingung",           K_UMUM,  2600, {4, 0, 0}, F_KEDIP, fxBingung,      lyBingung },
  { "bangga",       "Bangga",            K_EMOSI, 2300, {4, 0, 0}, F_KEDIP, fxBangga,       lyBangga },
  { "semangat",     "Semangat",          K_EMOSI, 2200, {5, 0, 0}, 0,       fxSemangat,     lySemangat },
  { "cemas",        "Cemas",             K_EMOSI, 2600, {2, 0, 0}, 0,       fxCemas,        lyCemas },
  { "jengkel",      "Jengkel",           K_EMOSI, 2200, {2, 0, 0}, 0,       fxJengkel,      nullptr },
  { "mager",        "Mager",             K_UMUM,  3200, {3, 5, 0}, F_KEDIP, fxMager,        nullptr },
  { "kedipsenyum",  "Kedip senyum",      K_LUCU,  1600, {3, 0, 0}, 0,       fxKedipSenyum,  lyKedipSenyum },
  { "panik",        "Panik",             K_EMOSI, 1900, {2, 0, 0}, 0,       fxPanik,        lyPanik },
  { "hiper",        "Hiperaktif",        K_LUCU,  2700, {3, 0, 0}, 0,       fxHiper,        lyHiper },
  { "lapar",        "Lapar",             K_UMUM,  2600, {3, 1, 0}, F_KEDIP, fxLapar,        lyLapar },
  { "haus",         "Haus",              K_UMUM,  2500, {3, 1, 0}, F_KEDIP, fxHaus,         lyHaus },
  { "sakit",        "Kurang sehat",      K_EMOSI, 2400, {1, 0, 0}, F_KEDIP, fxSakit,        lySakit },
  { "curiga",       "Curiga",            K_UMUM,  2400, {3, 0, 0}, F_KEDIP, fxCuriga,       lyCuriga },
};
const int JUMLAH_EFEK = sizeof(EFEK) / sizeof(EFEK[0]);
static_assert(sizeof(EFEK) / sizeof(EFEK[0]) <= 63, "Maksimal 63 efek (mask idle 64-bit)");

int cariEfek(const char *kode) {
  for (int i = 0; i < JUMLAH_EFEK; i++) if (strcmp(EFEK[i].kode, kode) == 0) return i;
  return -1;
}

int undiReaksi(const char *const kode[], uint8_t jumlah) {
  int tersedia[8];
  uint8_t n = 0;
  for (uint8_t i = 0; i < jumlah && i < 8; i++) {
    int idx = cariEfek(kode[i]);
    if (idx >= 0 && EFEK[idx].kat != K_TIDUR) tersedia[n++] = idx;
  }
  if (!n) return idxSenang;
  return tersedia[random(n)];
}

// ======================= 9. PELARI EFEK + SUTRADARA IDLE =======================
void jadwalAksi(uint32_t now) {
  if (fase == F_TIDUR)        tAksi = now + rnd(15000, 40000);
  else if (fase == F_NGANTUK) tAksi = now + rnd(8000, 16000);
  else tAksi = now + (uint32_t)(rnd(6000, 14000) * SKALA_AKSI[(int)klem(cfg.aktivitas, 1, 5) - 1]);
}

bool efekAdaDiRiwayat(int i, int jumlahTerakhir) {
  for (int k = 0; k < jumlahTerakhir; k++) {
    int posisi = (int)posisiEfekRiwayat - 1 - k;
    while (posisi < 0) posisi += 5;
    if (efekRiwayat[posisi] == i) return true;
  }
  return false;
}

void catatRiwayatEfek(int i) {
  if (i < 0 || i >= JUMLAH_EFEK) return;
  efekRiwayat[posisiEfekRiwayat] = i;
  posisiEfekRiwayat = (posisiEfekRiwayat + 1) % 5;
  if (jumlahEfekRiwayat < 5) jumlahEfekRiwayat++;
}

void mulaiEfekSegera(int i) {                         // memutus efek, variasikan durasi setiap pemutaran
  if (i < 0 || i >= JUMLAH_EFEK) return;
  efekAktif = i; efekTerakhir = i; efekMulai = kini;
  efekVar = (uint8_t)random(256);
  int variasi = rnd(-220, 220);
  efekDurasiAktif = (uint16_t)max(500, (int)EFEK[i].durasi + variasi);
  catatRiwayatEfek(i);
  efekAcak = false;
  kdTahap = 0;
}

void antrikanEfek(int i) {                            // efek berikutnya menunggu yang sekarang selesai
  if (i < 0 || i >= JUMLAH_EFEK) return;
  if (efekAktif < 0) { mulaiEfekSegera(i); return; }
  if (nAntri < 4) antrian[nAntri++] = i;
}

void selesaiEfek(uint32_t now) {
  efekAktif = -1;
  kdTahap = 0; tKedip = now + rnd(500, 1500);  tLirik = now + rnd(600, 1400);
  jadwalAksi(now);
  if (nAntri > 0) {                                   // ada antrian (mis. dari HP)
    int i = antrian[0];
    for (int k = 1; k < nAntri; k++) antrian[k - 1] = antrian[k];
    nAntri--;
    mulaiEfekSegera(i);
  }
}

bool efekBoleh(int i) { return ((cfg.maskIdle >> i) & 1u) != 0; }   // pilihan dari HP: boleh muncul sendiri?

int undiEfek(bool gunakanMask, bool termasukTidur, bool paksaAktif) {
  int f = paksaAktif ? 0 : (fase == F_AKTIF ? 0 : (fase == F_NGANTUK ? 1 : 2));
  // Longgarkan cooldown satu per satu bila fase memiliki kandidat sedikit.
  for (int cooldown = jumlahEfekRiwayat; cooldown >= 0; cooldown--) {
    int total = 0;
    for (int i = 0; i < JUMLAH_EFEK; i++) {
      if (gunakanMask && !efekBoleh(i)) continue;
      if (!termasukTidur && EFEK[i].kat == K_TIDUR) continue;
      if (cooldown && efekAdaDiRiwayat(i, cooldown)) continue;
      total += EFEK[i].bobot[f];
    }
    if (total <= 0) continue;
    int undian = random(total);
    for (int i = 0; i < JUMLAH_EFEK; i++) {
      if (gunakanMask && !efekBoleh(i)) continue;
      if (!termasukTidur && EFEK[i].kat == K_TIDUR) continue;
      if (cooldown && efekAdaDiRiwayat(i, cooldown)) continue;
      int bobot = EFEK[i].bobot[f];
      if (undian < bobot) return i;
      undian -= bobot;
    }
  }
  return -1;
}

void kontrolAksiIdle(uint32_t now) {
  if (mochiMarah) {
    if (idxMarah >= 0 && efekAktif < 0 && sudah(now, tMarahBerikutnya)) {
      mulaiEfekSegera(idxMarah);
      tMarahBerikutnya = now + 1000UL;
    }
    return;
  }
  if (fase == F_LAYAR_MATI || !sudah(now, tAksi)) return;
  int i = undiEfek(true, true, false);
  if (i >= 0) { mulaiEfekSegera(i); efekAcak = true; } else jadwalAksi(now);
}

// ======================= 10. SIKLUS ENERGI =======================
void masukFase(Fase f) {
  uint32_t now = kini;
  fase = f; tMasukFase = now;
  efekAktif = -1; nAntri = 0;
  kdTahap = 0; tKedip = now + rnd(800, 2000); tLirik = now + 500;
  if (f == F_LAYAR_MATI) {
    oled.ssd1306_command(SSD1306_DISPLAYOFF);
  } else {
    oled.ssd1306_command(SSD1306_DISPLAYON);
    aturKecerahan(kecerahanFase());
    hashLayar = 0;
  }
  jadwalAksi(now);
}

void bangun() {                                       // bangun dengan reaksi acak, tidak selalu kaget
  masukFase(F_AKTIF);
  const char *reaksi[] = {"kaget", "penasaran", "semangat", "kedipsenyum"};
  mulaiEfekSegera(undiReaksi(reaksi, 4));
}

void interaksi() {
  tAktif = kini;
  if (mochiMarah) {
    mochiMarah = false;
    if (efekAktif == idxMarah) { efekAktif = -1; nAntri = 0; }
    hashLayar = 0;
  }
  if (fase != F_AKTIF) bangun();
}

void cekFase(uint32_t now) {
  if (mochiMarah) return;
  if (fase == F_TIDUR && cfg.layarMatiDetik && sejak(now, tMasukFase) > cfg.layarMatiDetik * 1000UL) { masukFase(F_LAYAR_MATI); return; }
  if (cfg.ngantukDetik == 0) return;                  // 0 = tidak pernah ngantuk/tidur sendiri
  uint32_t sepi = sejak(now, tAktif);
  if (fase == F_AKTIF && sepi > cfg.ngantukDetik * 1000UL) masukFase(F_NGANTUK);
  else if (fase == F_NGANTUK && sepi > cfg.tidurDetik * 1000UL) masukFase(F_TIDUR);
}

// ======================= 11. PENGATURAN TERSIMPAN (NVS) =======================
// Disimpan di memori flash ESP32 (Preferences), jadi tetap ada setelah dimatikan.
Preferences prefs;
bool     cfgKotor = false;
uint32_t tCfgKotor = 0;

int klemInt(long v, long a, long b) { return (int)(v < a ? a : (v > b ? b : v)); }

bool teksValid(const char *s, size_t minLen, size_t maxLen) {   // ASCII biasa, tanpa " dan \ (aman untuk JSON)
  size_t n = strlen(s);
  if (n < minLen || n > maxLen) return false;
  for (size_t i = 0; i < n; i++) if (s[i] < 32 || s[i] > 126 || s[i] == '"' || s[i] == '\\') return false;
  return true;
}

void siapkanSsid() {                                  // SSID default Mochi
  if (teksValid(cfg.ssid, 1, 14)) return;
  snprintf(cfg.ssid, sizeof cfg.ssid, "mobo");
}

void rapikanPengaturan() {                            // pastikan semua nilai berada di rentang aman
  cfg.kecerahan    = klemInt(cfg.kecerahan, 5, 255);
  cfg.aktivitas    = klemInt(cfg.aktivitas, 1, 5);
  cfg.frekKedip    = klemInt(cfg.frekKedip, 1, 5);
  cfg.ngantukDetik = klemInt(cfg.ngantukDetik, 0, 7200);
  cfg.tidurDetik   = klemInt(cfg.tidurDetik, 10, 7200);
  if (cfg.ngantukDetik && cfg.tidurDetik <= cfg.ngantukDetik) cfg.tidurDetik = cfg.ngantukDetik + 30;
  cfg.layarMatiDetik = klemInt(cfg.layarMatiDetik, 0, 7200);
  cfg.wifiMenit    = klemInt(cfg.wifiMenit, 0, 240);
  const uint64_t maskValid = (1ULL << JUMLAH_EFEK) - 1ULL;
  cfg.maskIdle &= maskValid;
  if (!teksValid(cfg.sandi, 8, 14)) snprintf(cfg.sandi, sizeof cfg.sandi, "12121212");
  siapkanSsid();
}

void muatPengaturan() {
  prefs.begin("mochi", false);
  cfg.kecerahan      = prefs.getUChar("kec", cfg.kecerahan);
  cfg.aktivitas      = prefs.getUChar("akt", cfg.aktivitas);
  cfg.frekKedip      = prefs.getUChar("kdp", cfg.frekKedip);
  cfg.ngantukDetik   = prefs.getUShort("ngt", cfg.ngantukDetik);
  cfg.tidurDetik     = prefs.getUShort("tdr", cfg.tidurDetik);
  cfg.layarMatiDetik = prefs.getUShort("lym", cfg.layarMatiDetik);
  cfg.putarLayar     = prefs.getBool("put", cfg.putarLayar);
  cfg.wifiAwal       = prefs.getBool("wfa", cfg.wifiAwal);
  cfg.wifiMenit      = prefs.getUChar("wfm", cfg.wifiMenit);
  cfg.ledWifi        = prefs.getBool("led", cfg.ledWifi);
  cfg.petAktif       = prefs.getBool("pet", cfg.petAktif);
  cfg.maskIdle       = prefs.getULong64("id64", (uint64_t)prefs.getUInt("idl", 0x7FFFFFFFu));
  String homeSsid = prefs.getString("hssid", "");
  String homePass = prefs.getString("hpass", "");
  snprintf(cfg.homeSsid, sizeof cfg.homeSsid, "%s", homeSsid.c_str());
  snprintf(cfg.homePass, sizeof cfg.homePass, "%s", homePass.c_str());
  bool wifiMoboV3Applied = prefs.getBool("wmv3", false);
  if (!wifiMoboV3Applied) {
    // Terapkan nilai yang diminta sekali; sesudahnya perubahan lewat panel tetap disimpan.
    snprintf(cfg.ssid, sizeof cfg.ssid, "mobo");
    snprintf(cfg.sandi, sizeof cfg.sandi, "12121212");
    prefs.putBool("wmv3", true);
    rapikanPengaturan();
    simpanPengaturan();
  } else {
    String s = prefs.getString("ssid", "mobo");
    String p = prefs.getString("sandi", "12121212");
    snprintf(cfg.ssid, sizeof cfg.ssid, "%s", s.c_str());
    snprintf(cfg.sandi, sizeof cfg.sandi, "%s", p.c_str());
    rapikanPengaturan();
  }
  String cloudId = prefs.getString("cloudId", "");
  String cloudTk = prefs.getString("cloudTk", "");
  snprintf(cloudDeviceId, sizeof cloudDeviceId, "%s", cloudId.c_str());
  snprintf(cloudToken, sizeof cloudToken, "%s", cloudTk.c_str());
  modeDaya = prefs.getUChar("pwr", 1);
  alarmStore = prefs.getString("alrm", "[]");
  nextAlarmEpoch = (time_t)prefs.getULong64("nxtAl", 0);
}

void simpanPengaturan() {
  prefs.putUChar("kec", cfg.kecerahan);  prefs.putUChar("akt", cfg.aktivitas);  prefs.putUChar("kdp", cfg.frekKedip);
  prefs.putUShort("ngt", cfg.ngantukDetik); prefs.putUShort("tdr", cfg.tidurDetik); prefs.putUShort("lym", cfg.layarMatiDetik);
  prefs.putBool("put", cfg.putarLayar);  prefs.putBool("wfa", cfg.wifiAwal);  prefs.putUChar("wfm", cfg.wifiMenit);
  prefs.putBool("led", cfg.ledWifi);     prefs.putBool("pet", cfg.petAktif);
  prefs.putULong64("id64", cfg.maskIdle);
  prefs.putUInt("idl", (uint32_t)(cfg.maskIdle & 0xFFFFFFFFULL)); // kompatibilitas firmware lama
  prefs.putString("ssid", cfg.ssid);     prefs.putString("sandi", cfg.sandi);
  prefs.putString("hssid", cfg.homeSsid); prefs.putString("hpass", cfg.homePass);
  cfgKotor = false;
}

void tandaiKotor() { cfgKotor = true; tCfgKotor = kini; }

void simpanKebutuhan() {
  prefs.putUChar("lapar", kebutuhanLapar);
  prefs.putUChar("haus", kebutuhanHaus);
  prefs.putUChar("capek", kebutuhanCapek);
  kebutuhanKotor = false; tSimpanKebutuhan = kini;
}

void cekKebutuhan(uint32_t now) {
  if (!cfg.petAktif) { tTambahLapar=tTambahHaus=tTambahCapek=now; return; }
  uint32_t n=sejak(now,tTambahLapar)/120000UL;
  if(n){kebutuhanLapar=(uint8_t)min(100,(int)kebutuhanLapar+(int)n);tTambahLapar+=n*120000UL;kebutuhanKotor=true;}
  n=sejak(now,tTambahHaus)/90000UL;
  if(n){kebutuhanHaus=(uint8_t)min(100,(int)kebutuhanHaus+(int)n);tTambahHaus+=n*90000UL;kebutuhanKotor=true;}
  if(fase==F_TIDUR || fase==F_LAYAR_MATI){
    n=sejak(now,tTambahCapek)/60000UL;
    if(n){kebutuhanCapek=(uint8_t)max(0,(int)kebutuhanCapek-(int)(n*2));tTambahCapek+=n*60000UL;kebutuhanKotor=true;}
  }else{
    n=sejak(now,tTambahCapek)/90000UL;
    if(n){kebutuhanCapek=(uint8_t)min(100,(int)kebutuhanCapek+(int)n);tTambahCapek+=n*90000UL;kebutuhanKotor=true;}
  }
  if(kebutuhanKotor && sejak(now,tSimpanKebutuhan)>=300000UL) simpanKebutuhan();
}

void cekMoodMarah(uint32_t now) {
  if(!cfg.petAktif){mochiMarah=false;return;}
  if(!mochiMarah && sejak(now,tAktif)>=DIAM_MARAH_MS){
    mochiMarah=true;
    if(fase!=F_AKTIF) masukFase(F_AKTIF);
    mulaiEfekSegera(idxMarah);
    tMarahBerikutnya=now+1000UL; hashLayar=0;
  }
}

void ledWifiTerapkan() { digitalWrite(PIN_LED, (cfg.ledWifi && wifiAktif) ? LOW : HIGH); }

void terapkanPengaturan() {                           // berlaku langsung tanpa restart
  rapikanPengaturan();
  oled.setRotation(cfg.putarLayar ? 2 : 0);
  hashLayar = 0;
  aturKecerahan(kecerahanFase());
  ledWifiTerapkan();
}

// ======================= 12. WIFI + SERVER WEB =======================
// Robot membuat WiFi sendiri (access point). iPhone sambung ke WiFi itu lalu membuka
// http://192.168.4.1 di Safari. WiFi mati otomatis supaya baterai awet.
extern const char HALAMAN[] PROGMEM;                  // halaman kontrol, ada di paling bawah file

WebServer server(80);
const IPAddress IP_AP(192, 168, 4, 1);
const char VERSI[] = "2.3-touch-cloud";
const char CLOUD_BASE[] = "https://api-v2.appdeploy.ai/app/mochi-cloud-j0k9iu";
uint32_t tCloudPoll = 0, tCloudStatus = 0;
uint8_t  aksiTunda = 0;                               // 1 matikan WiFi, 2 mulai ulang WiFi, 3 reset + restart
uint32_t tAksiTunda = 0, tWifiAktivitas = 0;

struct Buf {                                          // penulis teks ke buffer tetap (tanpa String)
  char *d; size_t cap, len;
  Buf(char *p, size_t c) : d(p), cap(c), len(0) { d[0] = 0; }
  __attribute__((format(printf, 2, 3))) void f(const char *fmt, ...) {
    if (len + 1 >= cap) return;
    va_list ap; va_start(ap, fmt);
    int n = vsnprintf(d + len, cap - len, fmt, ap);
    va_end(ap);
    if (n > 0) len = (len + (size_t)n < cap) ? len + (size_t)n : cap - 1;
  }
  void aman(const char *s) {                          // teks untuk JSON: lewati " \ dan karakter kontrol
    for (; *s && len + 1 < cap; s++) if (*s >= 32 && *s <= 126 && *s != '"' && *s != '\\') { d[len++] = *s; d[len] = 0; }
  }
};

void sentuhWifi() { tWifiAktivitas = kini; }          // ada aktivitas: tunda WiFi mati otomatis

void tutupNotif() {                                   // halaman dibuka / ada perintah: layar info WiFi tidak perlu lagi
  if (notif == N_WIFI_ON || notif == N_WIFI_OFF) { notifSampai = kini; hashLayar = 0; }
}

void kirimJson(const char *s) {
  server.sendHeader("Cache-Control", "no-store");
  server.send(200, "application/json", s);
}

void galatJson(int kode, const char *pesan) {
  char b[80]; snprintf(b, sizeof b, "{\"ok\":false,\"galat\":\"%s\"}", pesan);
  server.sendHeader("Cache-Control", "no-store");
  server.send(kode, "application/json", b);
}

// ---- tampilan dan data ----
void hRoot() {
  sentuhWifi();
  tutupNotif();
  server.sendHeader("Cache-Control", "no-cache");
  server.send_P(200, "text/html; charset=utf-8", HALAMAN);
}

void hInfo() {                                        // status ringkas, dipanggil halaman tiap 2 detik
  sentuhWifi();
  long sisa = -1;
  if (cfg.wifiMenit) {
    long total = cfg.wifiMenit * 60L, lewat = (long)(sejak(kini, tWifiAktivitas) / 1000);
    sisa = total > lewat ? total - lewat : 0;
  }
  char b[512]; Buf j(b, sizeof b);
  j.f("{\"v\":\"%s\",\"fase\":%d,\"efek\":\"%s\",\"antri\":%d,\"wifiSisa\":%ld,\"klien\":%d,\"pet\":%d,\"lapar\":%u,\"haus\":%u,\"capek\":%u,\"marah\":%d,\"gpx\":%d,\"gpxArah\":\"%s\",\"gpxJarak\":%u,\"gpxTitik\":%u,\"gpxTotal\":%u,\"touchSeq\":%lu,\"touchGesture\":%u,\"music\":%u,\"ssid\":\"",
      VERSI,(int)fase,efekAktif>=0?EFEK[efekAktif].kode:"",nAntri,sisa,(int)WiFi.softAPgetStationNum(),
      cfg.petAktif?1:0,(unsigned)kebutuhanLapar,(unsigned)kebutuhanHaus,(unsigned)kebutuhanCapek,mochiMarah?1:0,
      gpxAktif?1:0,gpxArah,(unsigned)gpxJarak,(unsigned)gpxTitik,(unsigned)gpxTotal,(unsigned long)urutanSentuh,(unsigned)gesturSentuh,musikCompanion?1u:0u);
  j.aman(cfg.ssid); j.f("\"}");
  kirimJson(b);
}

void hDaftarEfek() {                                  // katalog efek untuk tombol di halaman
  sentuhWifi();
  static char b[5200]; Buf j(b, sizeof b);
  j.f("[");
  for (int i = 0; i < JUMLAH_EFEK; i++)
    j.f("%s{\"i\":%d,\"k\":\"%s\",\"n\":\"%s\",\"c\":%d}", i ? "," : "", i, EFEK[i].kode, EFEK[i].nama, (int)EFEK[i].kat);
  j.f("]");
  kirimJson(b);
}

void kirimPengaturan() {
  char b[480]; Buf j(b, sizeof b);
  j.f("{\"kec\":%d,\"akt\":%d,\"kdp\":%d,\"ngt\":%d,\"tdr\":%d,\"lym\":%d,\"put\":%d,\"wfa\":%d,\"wfm\":%d,\"led\":%d,\"pet\":%d,\"idl\":\"%llu\",\"ssid\":\"",
      cfg.kecerahan, cfg.aktivitas, cfg.frekKedip, cfg.ngantukDetik, cfg.tidurDetik, cfg.layarMatiDetik,
      cfg.putarLayar ? 1 : 0, cfg.wifiAwal ? 1 : 0, cfg.wifiMenit, cfg.ledWifi ? 1 : 0,
      cfg.petAktif ? 1 : 0, (unsigned long long)cfg.maskIdle);
  j.aman(cfg.ssid); j.f("\",\"sandi\":\""); j.aman(cfg.sandi); j.f("\"}");
  kirimJson(b);
}

void hAmbilPengaturan() { sentuhWifi(); kirimPengaturan(); }

bool ambilInt(const char *nama, long &v) {
  if (!server.hasArg(nama)) return false;
  v = server.arg(nama).toInt();
  return true;
}

void hSetPengaturan() {                               // terima sebagian atau semua pengaturan
  sentuhWifi();
  String s = server.hasArg("ssid") ? server.arg("ssid") : String(cfg.ssid);
  String p = server.hasArg("sandi") ? server.arg("sandi") : String(cfg.sandi);
  if (!teksValid(s.c_str(), 1, 14)) { galatJson(400, "ssid"); return; }       // periksa dulu, sebelum ada yang diubah
  if (!teksValid(p.c_str(), 8, 14)) { galatJson(400, "sandi"); return; }
  long v;
  if (ambilInt("kec", v)) cfg.kecerahan = klemInt(v, 5, 255);
  if (ambilInt("akt", v)) cfg.aktivitas = klemInt(v, 1, 5);
  if (ambilInt("kdp", v)) cfg.frekKedip = klemInt(v, 1, 5);
  if (ambilInt("ngt", v)) cfg.ngantukDetik = klemInt(v, 0, 7200);
  if (ambilInt("tdr", v)) cfg.tidurDetik = klemInt(v, 10, 7200);
  if (ambilInt("lym", v)) cfg.layarMatiDetik = klemInt(v, 0, 7200);
  if (ambilInt("put", v)) cfg.putarLayar = (v != 0);
  if (ambilInt("wfa", v)) cfg.wifiAwal = (v != 0);
  if (ambilInt("wfm", v)) cfg.wifiMenit = klemInt(v, 0, 240);
  if (ambilInt("led", v)) cfg.ledWifi = (v != 0);
  if (ambilInt("pet", v)) {
    cfg.petAktif = (v != 0); mochiMarah = false; tAktif = kini;
    tTambahLapar = tTambahHaus = tTambahCapek = kini;
  }
  if (server.hasArg("idl")) cfg.maskIdle = strtoull(server.arg("idl").c_str(), nullptr, 10);
  snprintf(cfg.ssid, sizeof cfg.ssid, "%s", s.c_str());
  snprintf(cfg.sandi, sizeof cfg.sandi, "%s", p.c_str());
  terapkanPengaturan();
  tandaiKotor();
  kirimPengaturan();
}

// ---- perintah ----
int acakEfekBebas() {                                 // undian semua ekspresi aktif dengan bobot, tanpa mengubah preset idle
  return undiEfek(false, false, true);
}

void perintahMain(int i) {                            // dari HP: efek langsung main, lalu kembali ke idle
  tutupNotif();
  interaksi();                                        // membangunkan bila sedang ngantuk/tidur
  if (efekAktif < 0 || efekAcak) { mulaiEfekSegera(i); efekAcak = false; }   // memotong efek acak idle
  else antrikanEfek(i);                               // efek dari HP sebelumnya diselesaikan dulu
}

void hMain() {
  sentuhWifi();
  int i = -1;
  if (server.hasArg("k")) i = cariEfek(server.arg("k").c_str());
  else if (server.hasArg("i")) i = (int)server.arg("i").toInt();
  if (i < 0 || i >= JUMLAH_EFEK || EFEK[i].kat == K_TIDUR) { galatJson(400, "efek"); return; }
  perintahMain(i);
  char b[80]; snprintf(b, sizeof b, "{\"ok\":true,\"efek\":\"%s\"}", EFEK[i].kode);
  kirimJson(b);
}

void hAksi() {
  sentuhWifi();
  tutupNotif();
  String a = server.arg("a");
  if (a == "acak") perintahMain(acakEfekBebas());
  else if (a == "bangun") {
    bool sudahAktif = (fase == F_AKTIF);
    interaksi();
    if (sudahAktif) perintahMain(idxKaget);
  }
  else if (a == "ngantuk") { interaksi(); masukFase(F_NGANTUK); }
  else if (a == "tidur") { interaksi(); masukFase(F_TIDUR); }
  else { galatJson(400, "aksi"); return; }
  kirimJson("{\"ok\":true}");
}

void hRawat() {
  sentuhWifi();
  tutupNotif();
  if (!cfg.petAktif) { galatJson(409, "fitur kebutuhan OFF"); return; }
  String a = server.arg("a");
  if (a != "makan" && a != "minum" && a != "temani" && a != "istirahat") {
    galatJson(400, "rawat");
    return;
  }

  interaksi(); // tindakan dari pengguna mengakhiri mood marah dan membangunkan Mochi
  if (a == "makan") {
    kebutuhanLapar = (uint8_t)max(0, (int)kebutuhanLapar - 70);
    const char *reaksi[] = {"senang", "ketawa", "bangga"};
    mulaiEfekSegera(undiReaksi(reaksi, 3));
  } else if (a == "minum") {
    kebutuhanHaus = (uint8_t)max(0, (int)kebutuhanHaus - 70);
    const char *reaksi[] = {"senang", "semangat", "kedipsenyum"};
    mulaiEfekSegera(undiReaksi(reaksi, 3));
  } else if (a == "temani") {
    const char *reaksi[] = {"ketawa", "senang", "bintang", "hiper"};
    mulaiEfekSegera(undiReaksi(reaksi, 4));
  } else {
    masukFase(F_TIDUR);
  }

  kebutuhanKotor = true;
  simpanKebutuhan();
  char b[128];
  snprintf(b, sizeof b, "{\"ok\":true,\"lapar\":%u,\"haus\":%u,\"capek\":%u,\"marah\":%d}",
      (unsigned)kebutuhanLapar, (unsigned)kebutuhanHaus, (unsigned)kebutuhanCapek, mochiMarah ? 1 : 0);
  kirimJson(b);
}

void hGpx() {
  sentuhWifi();
  String state=server.hasArg("state")?server.arg("state"):String("active");
  if(state=="stopped" || state=="completed"){
    gpxAktif=false; gpxJarak=0; gpxTitik=0; gpxTotal=0;
    snprintf(gpxArah,sizeof(gpxArah),"N");
  }else{
    gpxAktif=true;
    String arah=server.hasArg("direction")?server.arg("direction"):String("N");
    salinTeksAscii(gpxArah,sizeof(gpxArah),arah);
    long d=server.hasArg("distance")?server.arg("distance").toInt():0;
    long p=server.hasArg("point")?server.arg("point").toInt():0;
    long t=server.hasArg("total")?server.arg("total").toInt():0;
    gpxJarak=(uint16_t)klemInt(d,0,65535);
    gpxTitik=(uint16_t)klemInt(p,0,65535);
    gpxTotal=(uint16_t)klemInt(t,0,65535);
  }
  hashLayar=0;
  kirimJson("{\"ok\":true}");
}

void hMusic() {
  sentuhWifi();
  String mode = server.arg("mode");
  if (mode == "headphones") {
    musikCompanion = true;
    interaksi();
    const char *reaksi[] = {"senang", "kedipsenyum", "melamun"};
    mulaiEfekSegera(undiReaksi(reaksi, 3));
  } else if (mode == "normal") {
    musikCompanion = false;
    interaksi();
  } else {
    galatJson(400, "mode musik");
    return;
  }
  hashLayar = 0;
  kirimJson(musikCompanion ? "{\"ok\":true,\"music\":1}" : "{\"ok\":true,\"music\":0}");
}

bool cloudRequest(const char *method, const String &path, const String &payload, String &response) {
  if (WiFi.status() != WL_CONNECTED || !cloudDeviceId[0] || !cloudToken[0]) return false;
  WiFiClientSecure client;
  client.useBuiltinCACertBundle(); // Validasi sertifikat TLS dengan bundle CA bawaan Espressif.
  HTTPClient http;
  if (!http.begin(client, String(CLOUD_BASE) + path)) return false;
  http.setConnectTimeout(5000);
  http.setTimeout(5000);
  http.addHeader("Authorization", String("Bearer ") + cloudToken);
  if (payload.length()) http.addHeader("Content-Type", "application/json");
  int code = !strcmp(method, "GET") ? http.GET() : http.POST(payload);
  if (code > 0) response = http.getString();
  http.end();
  return code >= 200 && code < 300;
}

void hNetwork() {
  sentuhWifi();
  String ssid = server.arg("ssid");
  String pass = server.arg("password");
  if (!ssid.length() || ssid.length() > 32 || pass.length() > 63 || (pass.length() > 0 && pass.length() < 8)) {
    galatJson(400, "wifi rumah tidak valid");
    return;
  }
  snprintf(cfg.homeSsid, sizeof cfg.homeSsid, "%s", ssid.c_str());
  snprintf(cfg.homePass, sizeof cfg.homePass, "%s", pass.c_str());
  prefs.putString("hssid", cfg.homeSsid);
  prefs.putString("hpass", cfg.homePass);
  WiFi.mode(WIFI_AP_STA);
  WiFi.setAutoReconnect(true);
  WiFi.begin(cfg.homeSsid, cfg.homePass);
  kirimJson("{\"ok\":true,\"connecting\":true}");
}

void hCloudPair() {
  sentuhWifi();
  if (WiFi.status() != WL_CONNECTED) {
    galatJson(409, "sambungkan ke wifi rumah terlebih dahulu");
    return;
  }
  String code = server.arg("code");
  code.trim();
  code.toUpperCase();
  if (code.length() != 8) {
    galatJson(400, "kode pairing harus 8 karakter");
    return;
  }
  JsonDocument requestDoc;
  requestDoc["code"] = code;
  requestDoc["mac"] = WiFi.macAddress();
  requestDoc["name"] = "Mochi";
  String payload;
  serializeJson(requestDoc, payload);
  WiFiClientSecure client;
  client.useBuiltinCACertBundle();
  HTTPClient http;
  if (!http.begin(client, String(CLOUD_BASE) + "/api/device/claim")) {
    galatJson(503, "cloud tidak dapat dihubungi");
    return;
  }
  http.setConnectTimeout(7000);
  http.setTimeout(7000);
  http.addHeader("Content-Type", "application/json");
  int codeHttp = http.POST(payload);
  String response = codeHttp > 0 ? http.getString() : "";
  http.end();
  if (codeHttp < 200 || codeHttp >= 300) {
    galatJson(codeHttp > 0 ? codeHttp : 503, "pairing cloud gagal; periksa kode dan koneksi");
    return;
  }
  JsonDocument resultDoc;
  DeserializationError err = deserializeJson(resultDoc, response);
  if (err || !resultDoc["deviceId"].is<const char *>() || !resultDoc["token"].is<const char *>()) {
    galatJson(502, "balasan cloud tidak valid");
    return;
  }
  String deviceId = resultDoc["deviceId"].as<String>();
  String token = resultDoc["token"].as<String>();
  if (deviceId.length() > 67 || token.length() != 64) {
    galatJson(502, "identitas perangkat cloud tidak valid");
    return;
  }
  snprintf(cloudDeviceId, sizeof cloudDeviceId, "%s", deviceId.c_str());
  snprintf(cloudToken, sizeof cloudToken, "%s", token.c_str());
  prefs.putString("cloudId", cloudDeviceId);
  prefs.putString("cloudTk", cloudToken);
  tCloudPoll = tCloudStatus = 0;
  kirimJson("{\"ok\":true,\"paired\":true}");
}

bool jalankanCloudCommand(const String &route, const String &body) {
  JsonDocument doc;
  if (deserializeJson(doc, body)) return false;
  if (route == "/api/music") {
    String mode = doc["mode"] | "normal";
    musikCompanion = (mode == "headphones");
    if (musikCompanion) {
      interaksi();
      const char *reaksi[] = {"senang", "kedipsenyum", "melamun"};
      mulaiEfekSegera(undiReaksi(reaksi, 3));
    }
    hashLayar = 0;
    return true;
  }
  if (route == "/api/main") {
    String kode = doc["k"] | "";
    int idx = cariEfek(kode.c_str());
    if (idx < 0 || idx >= JUMLAH_EFEK || EFEK[idx].kat == K_TIDUR) return false;
    perintahMain(idx);
    return true;
  }
  if (route == "/api/aksi") {
    String aksi = doc["a"] | "";
    if (aksi == "acak") perintahMain(acakEfekBebas());
    else if (aksi == "bangun") bangun();
    else if (aksi == "tidur") masukFase(F_TIDUR);
    else return false;
    return true;
  }
  if (route == "/api/alarm") return simpanAlarmCloud(doc);
  if (route == "/api/power") {
    String mode = doc["mode"] | "balanced";
    if (mode == "responsive") modeDaya = 0;
    else if (mode == "balanced") modeDaya = 1;
    else if (mode == "saver") modeDaya = 2;
    else return false;
    prefs.putUChar("pwr", modeDaya);
    WiFi.setSleep(modeDaya != 0);
    return true; // mode saver baru mengaktifkan Wi-Fi power-save; deep-sleep menunggu subsistem alarm.
  }
  // Alarm RTC, MicroSD, dan decoder audio belum diaktifkan pada sketch ini.
  return false;
}

void loopCloud(uint32_t now) {
  if (WiFi.status() != WL_CONNECTED || !cloudDeviceId[0] || !cloudToken[0]) return;
  if (sejak(now, tCloudPoll) >= 2500UL) {
    tCloudPoll = now;
    String response;
    if (cloudRequest("GET", String("/api/device/command/") + cloudDeviceId, "", response)) {
      JsonDocument doc;
      if (!deserializeJson(doc, response)) {
        String commandId = doc["commandId"] | "";
        if (commandId.length()) {
          String route = doc["command"]["route"] | "";
          String body = doc["command"]["body"] | "";
          bool ok = jalankanCloudCommand(route, body);
          JsonDocument ack;
          ack["commandId"] = commandId;
          ack["ok"] = ok;
          String ackBody;
          serializeJson(ack, ackBody);
          String ackResponse;
          cloudRequest("POST", String("/api/device/ack/") + cloudDeviceId, ackBody, ackResponse);
        }
      }
    }
  }
  if (sejak(now, tCloudStatus) >= 15000UL) {
    tCloudStatus = now;
    JsonDocument status;
    status["firmware"] = VERSI;
    status["phase"] = (int)fase;
    status["expression"] = efekAktif >= 0 ? EFEK[efekAktif].kode : "";
    status["homeWifi"] = WiFi.SSID();
    status["rssi"] = WiFi.RSSI();
    status["touchSeq"] = urutanSentuh;
    status["touchGesture"] = gesturSentuh;
    status["music"] = musikCompanion;
    status["powerMode"] = modeDaya == 0 ? "responsive" : (modeDaya == 1 ? "balanced" : "saver");
    String body;
    serializeJson(status, body);
    String response;
    cloudRequest("POST", String("/api/device/status/") + cloudDeviceId, body, response);
  }
}

void hWifi() {                                        // dijalankan 0,7 dtk kemudian, setelah balasan terkirim
  sentuhWifi();
  String a = server.arg("a");
  if (a == "mati") aksiTunda = 1;
  else if (a == "ulang") aksiTunda = 2;
  else { galatJson(400, "aksi"); return; }
  tAksiTunda = kini + 700;
  kirimJson("{\"ok\":true}");
}

void hReset() {
  sentuhWifi();
  if (!(server.arg("a") == "ya")) { galatJson(400, "konfirmasi"); return; }
  aksiTunda = 3; tAksiTunda = kini + 700;
  kirimJson("{\"ok\":true}");
}

void hTidakAda() {
  sentuhWifi();
  if (server.uri().startsWith("/api/")) { galatJson(404, "tidak ada"); return; }
  server.sendHeader("Location", "/");                 // alamat salah: kembali ke halaman utama
  server.send(302, "text/plain", "");
}

void siapkanRute() {
  server.on("/", HTTP_GET, hRoot);
  server.on("/api/info", HTTP_GET, hInfo);
  server.on("/api/efek", HTTP_GET, hDaftarEfek);
  server.on("/api/pengaturan", HTTP_GET, hAmbilPengaturan);
  server.on("/api/pengaturan", HTTP_POST, hSetPengaturan);
  server.on("/api/main", HTTP_POST, hMain);
  server.on("/api/aksi", HTTP_POST, hAksi);
  server.on("/api/rawat", HTTP_POST, hRawat);
  server.on("/api/gpx", HTTP_POST, hGpx);
  server.on("/api/music", HTTP_POST, hMusic);
  server.on("/api/network", HTTP_POST, hNetwork);
  server.on("/api/cloud/pair", HTTP_POST, hCloudPair);
  server.on("/api/wifi", HTTP_POST, hWifi);
  server.on("/api/reset", HTTP_POST, hReset);
  server.onNotFound(hTidakAda);
}

// ---- hidup/mati WiFi ----
void tampilNotif(Notif n, uint32_t ms) { notif = n; notifSampai = kini + ms; hashLayar = 0; }

void wifiNyala(uint32_t now) {
  if (wifiAktif) return;
  WiFi.mode(WIFI_AP_STA);
  WiFi.setAutoReconnect(true);
  WiFi.softAPConfig(IP_AP, IP_AP, IPAddress(255, 255, 255, 0));
  if (!WiFi.softAP(cfg.ssid, cfg.sandi, 1, 0, 3)) {
    Serial.println("WiFi: softAP gagal");
    WiFi.mode(WIFI_OFF);
    return;
  }
  WiFi.setTxPower(WIFI_POWER_8_5dBm);                 // SuperMini: daya pancar penuh sering bikin WiFi tidak stabil
  if (cfg.homeSsid[0]) WiFi.begin(cfg.homeSsid, cfg.homePass);
  MDNS.begin("mochi");                                // bonus: http://mochi.local
  server.begin();
  wifiAktif = true; tWifiAktivitas = now;
  ledWifiTerapkan();
  Serial.printf("WiFi aktif: %s / %s -> http://192.168.4.1\n", cfg.ssid, cfg.sandi);
}

void wifiMati() {
  if (!wifiAktif) return;
  server.stop();
  MDNS.end();
  WiFi.softAPdisconnect(true);
  if (cfg.homeSsid[0]) {
    WiFi.mode(WIFI_STA); // uplink router tetap hidup untuk relay Cloud
    if (WiFi.status() != WL_CONNECTED) WiFi.begin(cfg.homeSsid, cfg.homePass);
  } else {
    WiFi.mode(WIFI_OFF);
  }
  wifiAktif = false;
  ledWifiTerapkan();
  Serial.println("WiFi mati");
}

void toggleWifi(uint32_t now) {
  if (wifiAktif) { wifiMati(); tampilNotif(N_WIFI_OFF, 2000); }
  else { wifiNyala(now); tampilNotif(N_WIFI_ON, 6000); }}

void resetPabrik() {
  prefs.clear();
  Serial.println("Reset pengaturan. Restart...");
  delay(200);
  ESP.restart();
}

void loopWifi(uint32_t now) {
  if (wifiAktif) {
    server.handleClient();
    if (cfg.wifiMenit && sejak(now, tWifiAktivitas) > cfg.wifiMenit * 60000UL) {   // ditinggal: hemat baterai
      wifiMati(); tampilNotif(N_WIFI_OFF, 2000);
    }
  }
  loopCloud(now);
  if (aksiTunda && sudah(now, tAksiTunda)) {
    uint8_t a = aksiTunda; aksiTunda = 0;
    if (a == 1) { wifiMati(); tampilNotif(N_WIFI_OFF, 2000); }
    else if (a == 2) { wifiMati(); wifiNyala(now); tampilNotif(N_WIFI_ON, 6000); }
    else if (a == 3) resetPabrik();
  }
}

// ======================= 13. SUSUN TARGET + HALUSKAN (tiap frame) =======================
void susunTarget(uint32_t now, uint8_t fl) {
  for (int i = 0; i < P_JUMLAH; i++) { tgt[i] = NILAI_DASAR[i]; kk[i] = K_DASAR[i]; }
  bentuk = B_KOTAK;

  float bd = 1.0f, gyd = 0;                           // posisi istirahat menurut fase
  if (fase == F_NGANTUK)    { bd = 0.33f; gyd = 0.3f; }
  else if (fase >= F_TIDUR) { bd = 0;     gyd = 0.25f; }
  set2(P_BL, bd); tgt[P_GY] = gyd;
  if (sejak(now, tMasukFase) < 1500) setK2(P_BL, 0.07f);    // ganti fase: mata menutup/membuka pelan

  if ((fl & F_KEDIP) && fase < F_TIDUR) {
    if (kdTahap == 1)      { set2(P_BL, kdTargetTutup); setK2(P_BL, kdKTutup); }
    else if (kdTahap == 2) { setK2(P_BL, kdKBuka); }
  }
  if (fl & F_LIRIK) {
    tgt[P_GX] = klem(lirikX + getarX, -1, 1);
    tgt[P_GY] = klem(lirikY + getarY, -1, 1);
  }
  if (efekAktif >= 0) EFEK[efekAktif].langkah(sejak(now, efekMulai));   // efek menimpa yang di atas
}

void langkahWajah(uint32_t now) {
  if (efekAktif >= 0 && sejak(now, efekMulai) >= efekDurasiAktif) selesaiEfek(now);
  uint8_t fl = (efekAktif >= 0) ? EFEK[efekAktif].flags : (F_KEDIP | F_LIRIK);
  if (fl & F_KEDIP) kontrolKedip(now);
  if (fl & F_LIRIK) kontrolLirik(now);
  if (efekAktif < 0) kontrolAksiIdle(now);
  susunTarget(now, fl);
  for (int i = 0; i < P_JUMLAH; i++) cur[i] += (tgt[i] - cur[i]) * kk[i];
  tEfek = (efekAktif >= 0) ? sejak(now, efekMulai) : 0;
}

// ======================= 14. TOMBOL BOOT (pengganti sensor sentuh) =======================
// ketuk = kaget | tahan > 0,6 dtk = senang | tahan 3 dtk = WiFi hidup/mati | tahan 10 dtk = reset
void cekTombol(uint32_t now) {
  static bool stabil = false, mentah = false, abaikan = false, elus = false, sudahWifi = false;
  static uint32_t tUbah = 0, tTekan = 0;
  bool s = (digitalRead(PIN_TOMBOL) == LOW);
  if (s != mentah) { mentah = s; tUbah = now; }
  if (mentah != stabil && sejak(now, tUbah) >= 20) {  // saring pantulan tombol
    stabil = mentah;
    if (stabil) {                                     // baru ditekan
      tTekan = now; elus = false; abaikan = false; sudahWifi = false;
      if (notif == N_WIFI_ON || notif == N_WIFI_OFF) { notifSampai = now; abaikan = true; hashLayar = 0; }   // tekan = tutup info
      if (fase != F_AKTIF) { abaikan = true; interaksi(); }   // bangunkan; lepasannya tidak dihitung ketukan
      else tAktif = now;
    } else {                                          // dilepas
      if (notif == N_RESET) { notif = N_TIDAK; hashLayar = 0; }                         // batal reset
      else if (!abaikan && !elus && sejak(now, tTekan) < 300) {
        const char *reaksi[] = {"kaget", "penasaran", "bingung", "curiga"};
        mulaiEfekSegera(undiReaksi(reaksi, 4));
      }   // ketuk
    }
  }
  if (stabil) {
    tAktif = now;
    uint32_t lama = sejak(now, tTekan);
    if (!abaikan && lama > 600 && lama < 3000) {
      const char *reaksi[] = {"senang", "ketawa", "bangga", "kedipsenyum"};
      mulaiEfekSegera(undiReaksi(reaksi, 4)); elus = true;
    }   // dielus
    if (lama >= 3000 && !sudahWifi) { sudahWifi = true; elus = true; toggleWifi(now); }
    if (lama >= 10000) resetPabrik();
    else if (lama >= 7000) { notif = N_RESET; notifDetik = (int)((10000 - lama + 999) / 1000); }
  }
}

// ======================= 15. TES LEWAT SERIAL MONITOR =======================
const char *const NAMA_KAT[4] = {"umum", "emosi", "lucu", "tidur"};

void daftarEfek() {
  Serial.println("Ketik nomor efek lalu Enter (atau tunggu sebentar). n = ngantuk, t = tidur, b = bangun, w = WiFi, ? = daftar");
  for (int i = 0; i < JUMLAH_EFEK; i++) Serial.printf("  %2d  %-18s [%s]\n", i, EFEK[i].nama, NAMA_KAT[EFEK[i].kat]);
}

void cekSerial(uint32_t now) {
  static int angka = -1;
  static uint32_t tAngka = 0;
  while (Serial.available()) {
    char c = Serial.read();
    if (c >= '0' && c <= '9') {                       // kumpulkan angka (boleh 2 digit)
      angka = (angka < 0 ? 0 : angka * 10) + (c - '0');
      if (angka > 99) angka = -1;
      tAngka = now;
      continue;
    }
    if (angka >= 0) { interaksi(); antrikanEfek(angka); angka = -1; }
    if (c == 'n') masukFase(F_NGANTUK);
    else if (c == 't') masukFase(F_TIDUR);
    else if (c == 'b') bangun();
    else if (c == 'w') toggleWifi(now);
    else if (c == '?') daftarEfek();
  }
  if (angka >= 0 && sejak(now, tAngka) > 400) { interaksi(); antrikanEfek(angka); angka = -1; }   // tanpa Enter pun jalan
}

uint8_t dsBcdToDec(uint8_t value) {
  return (uint8_t)(((value >> 4) * 10) + (value & 0x0F));
}

uint8_t dsDecToBcd(uint8_t value) {
  return (uint8_t)(((value / 10) << 4) | (value % 10));
}

bool ds3231ReadTime(time_t &epoch) {
  Wire.beginTransmission(0x68);
  Wire.write((uint8_t)0x00);
  if (Wire.endTransmission() != 0) return false;
  if (Wire.requestFrom((uint8_t)0x68, (uint8_t)7) != 7) return false;
  uint8_t raw[7];
  for (uint8_t i = 0; i < 7; i++) raw[i] = (uint8_t)Wire.read();

  struct tm value = {};
  value.tm_sec = dsBcdToDec(raw[0] & 0x7F);
  value.tm_min = dsBcdToDec(raw[1] & 0x7F);
  if (raw[2] & 0x40) {
    uint8_t hour12 = dsBcdToDec(raw[2] & 0x1F);
    value.tm_hour = (uint8_t)(hour12 % 12) + ((raw[2] & 0x20) ? 12 : 0);
  } else {
    value.tm_hour = dsBcdToDec(raw[2] & 0x3F);
  }
  value.tm_wday = (int)dsBcdToDec(raw[3] & 0x07) - 1;
  value.tm_mday = dsBcdToDec(raw[4] & 0x3F);
  value.tm_mon = (int)dsBcdToDec(raw[5] & 0x1F) - 1;
  value.tm_year = (int)dsBcdToDec(raw[6]) + 100;
  value.tm_isdst = -1;
  if (value.tm_sec > 59 || value.tm_min > 59 || value.tm_hour > 23 ||
      value.tm_mon < 0 || value.tm_mon > 11 || value.tm_mday < 1 || value.tm_mday > 31) return false;
  epoch = mktime(&value);
  return epoch > 1700000000;
}

bool ds3231WriteTime(time_t epoch) {
  struct tm value;
  localtime_r(&epoch, &value);
  Wire.beginTransmission(0x68);
  Wire.write((uint8_t)0x00);
  Wire.write(dsDecToBcd((uint8_t)value.tm_sec));
  Wire.write(dsDecToBcd((uint8_t)value.tm_min));
  Wire.write(dsDecToBcd((uint8_t)value.tm_hour));
  Wire.write(dsDecToBcd((uint8_t)(value.tm_wday + 1)));
  Wire.write(dsDecToBcd((uint8_t)value.tm_mday));
  Wire.write(dsDecToBcd((uint8_t)(value.tm_mon + 1)));
  Wire.write(dsDecToBcd((uint8_t)((value.tm_year + 1900) % 100)));
  return Wire.endTransmission() == 0;
}

void rtcClearAlarm1Flag();

void ds3231Begin() {
  pinMode(PIN_RTC_INT, INPUT_PULLUP);
  setenv("TZ", "WIB-7", 1);
  tzset();
  Wire.beginTransmission(0x68);
  rtcReady = Wire.endTransmission() == 0;
  if (!rtcReady) {
    Serial.println("DS3231 belum terdeteksi; alarm berbasis RTC tidak tersedia.");
    return;
  }
  rtcClearAlarm1Flag(); // prevent a stale Alarm1 flag from causing a false alarm after reboot.
}

bool jadwalkanAlarmBerikutnya();

void ds3231SyncNtp(uint32_t now) {
  if (WiFi.status() != WL_CONNECTED) return;
  if (!ntpStarted) {
    configTime(0, 0, "pool.ntp.org", "time.cloudflare.com");
    ntpStarted = true;
    tNtpSync = 0;
  }
  if (tNtpSync && sejak(now, tNtpSync) < 21600000UL) return;
  if (tNtpAttempt && sejak(now, tNtpAttempt) < 30000UL) return;
  tNtpAttempt = now;
  struct tm ntp;
  if (!getLocalTime(&ntp, 100)) return;
  time_t epoch = time(nullptr);
  if (epoch <= 1700000000) return;
  if (rtcReady && ds3231WriteTime(epoch)) {
    tNtpSync = now;
    jadwalkanAlarmBerikutnya();
    Serial.println("Jam DS3231 disinkronkan dari NTP; jadwal alarm diperbarui.");
  }
}

bool rtcAlarm1Flag() {
  Wire.beginTransmission(0x68);
  Wire.write((uint8_t)0x0F);
  if (Wire.endTransmission() != 0 || Wire.requestFrom((uint8_t)0x68, (uint8_t)1) != 1) return false;
  uint8_t status = (uint8_t)Wire.read();
  return (status & 0x01) != 0;
}

void rtcClearAlarm1Flag() {
  Wire.beginTransmission(0x68);
  Wire.write((uint8_t)0x0F);
  if (Wire.endTransmission() != 0 || Wire.requestFrom((uint8_t)0x68, (uint8_t)1) != 1) return;
  uint8_t status = (uint8_t)Wire.read();
  Wire.beginTransmission(0x68);
  Wire.write((uint8_t)0x0F);
  Wire.write((uint8_t)(status & (uint8_t)~0x01));
  Wire.endTransmission();
}

void rtcProgramAlarm1(time_t epoch) {
  struct tm value;
  localtime_r(&epoch, &value);
  Wire.beginTransmission(0x68);
  Wire.write((uint8_t)0x07);
  Wire.write(dsDecToBcd(0)); // seconds
  Wire.write(dsDecToBcd((uint8_t)value.tm_min));
  Wire.write(dsDecToBcd((uint8_t)value.tm_hour));
  Wire.write((uint8_t)(0x40 | dsDecToBcd((uint8_t)(value.tm_wday + 1)))); // day-of-week match
  Wire.endTransmission();

  Wire.beginTransmission(0x68);
  Wire.write((uint8_t)0x0E);
  Wire.write((uint8_t)0x05); // INTCN + A1IE
  Wire.endTransmission();
  rtcClearAlarm1Flag();
}

bool jadwalkanAlarmBerikutnya() {
  if (!rtcReady) return false;
  time_t nowEpoch = 0;
  if (!ds3231ReadTime(nowEpoch)) return false;
  struct tm nowLocal;
  localtime_r(&nowEpoch, &nowLocal);
  JsonDocument alarmDoc;
  if (deserializeJson(alarmDoc, alarmStore)) return false;
  JsonArray alarms = alarmDoc.as<JsonArray>();
  time_t best = 0;
  String bestTone = "builtin-1";

  for (JsonObject alarm : alarms) {
    if (!(alarm["enabled"] | false)) continue;
    String alarmTime = alarm["time"] | "";
    if (alarmTime.length() != 5 || alarmTime[2] != ':') continue;
    int hour = alarmTime.substring(0, 2).toInt();
    int minute = alarmTime.substring(3, 5).toInt();
    if (hour < 0 || hour > 23 || minute < 0 || minute > 59) continue;
    JsonArray days = alarm["days"].as<JsonArray>();
    if (days.isNull() || days.size() == 0) continue;

    for (int offset = 0; offset <= 7; offset++) {
      struct tm candidate = nowLocal;
      candidate.tm_mday += offset;
      candidate.tm_hour = hour;
      candidate.tm_min = minute;
      candidate.tm_sec = 0;
      candidate.tm_isdst = -1;
      time_t candidateEpoch = mktime(&candidate);
      struct tm candidateLocal;
      localtime_r(&candidateEpoch, &candidateLocal);
      bool matchesDay = false;
      for (JsonVariant day : days) {
        if (day.as<int>() == candidateLocal.tm_wday) { matchesDay = true; break; }
      }
      if (matchesDay && candidateEpoch > nowEpoch && (!best || candidateEpoch < best)) {
        best = candidateEpoch;
        bestTone = alarm["ringtoneId"] | "builtin-1";
      }
    }
  }

  nextAlarmEpoch = best;
  alarmRingtoneId = bestTone;
  prefs.putULong64("nxtAl", (uint64_t)nextAlarmEpoch);
  if (best) {
    rtcProgramAlarm1(best);
  } else {
    Wire.beginTransmission(0x68);
    Wire.write((uint8_t)0x0E);
    Wire.write((uint8_t)0x04); // INTCN, alarm interrupts disabled.
    Wire.endTransmission();
    rtcClearAlarm1Flag();
  }
  return best != 0;
}

bool simpanAlarmCloud(JsonDocument &incoming) {
  String id = incoming["id"] | "";
  if (!id.length()) return false;
  JsonDocument allDoc;
  if (deserializeJson(allDoc, alarmStore)) return false;
  JsonArray all = allDoc.as<JsonArray>();
  int found = -1;
  for (size_t i = 0; i < all.size(); i++) {
    if ((String)(all[i]["id"] | "") == id) { found = (int)i; break; }
  }
  if (incoming["delete"] | false) {
    if (found >= 0) all.remove((size_t)found);
  } else if (found >= 0) {
    all[(size_t)found].set(incoming.as<JsonObject>());
  } else {
    JsonObject item = all.add<JsonObject>();
    item.set(incoming.as<JsonObject>());
  }
  serializeJson(allDoc, alarmStore);
  prefs.putString("alrm", alarmStore);
  jadwalkanAlarmBerikutnya();
  return true;
}

void mulaiAlarmLokal() {
  if (alarmAktif || !rtcReady) return;
  alarmAktif = true;
  alarmPlayingTone = alarmRingtoneId; // keep the tone for the alarm that just fired
  tAlarmStart = millis();
  tAlarmAudioTick = tAlarmStart;
  alarmAudioPhase = 0.0f;
  if (alarmAudioReady) alarmI2S.end();
  alarmAudioReady = false;
  rtcClearAlarm1Flag();
  jadwalkanAlarmBerikutnya();
  const char *reaksi[] = {"kaget", "semangat", "senang"};
  mulaiEfekSegera(undiReaksi(reaksi, 3));
  hashLayar = 0;
}

void hentikanAlarmLokal() {
  if (!alarmAktif) return;
  alarmAktif = false;
  if (alarmAudioReady) alarmI2S.end();
  alarmAudioReady = false;
  interaksi();
  const char *reaksi[] = {"senang", "kedipsenyum", "bangga"};
  mulaiEfekSegera(undiReaksi(reaksi, 3));
  hashLayar = 0;
  Serial.println("Alarm dihentikan oleh sentuhan TTP223.");
}

void cekAlarmLokal(uint32_t now) {
  if (!rtcReady || alarmAktif || !nextAlarmEpoch) return;
  time_t epoch = 0;
  bool dueByClock = ds3231ReadTime(epoch) && epoch >= nextAlarmEpoch;
  if (rtcAlarm1Flag() || digitalRead(PIN_RTC_INT) == LOW || dueByClock) {
    mulaiAlarmLokal();
  }
}

void loopAlarmAudio(uint32_t now) {
  if (!alarmAktif || sejak(now, tAlarmAudioTick) < 16UL) return;
  tAlarmAudioTick = now;
  if (!alarmAudioReady) {
    alarmI2S.setPins(PIN_I2S_BCLK, PIN_I2S_LRCK, PIN_I2S_DOUT);
    alarmAudioReady = alarmI2S.begin(
        I2S_MODE_STD, 16000, I2S_DATA_BIT_WIDTH_16BIT, I2S_SLOT_MODE_MONO);
    if (!alarmAudioReady) return;
  }

  static const uint16_t notes[6][4] = {
    {784, 988, 1175, 988},
    {659, 784, 988, 784},
    {1046, 1318, 1568, 1318},
    {784, 988, 784, 1175},
    {523, 659, 784, 659},
    {784, 1046, 1318, 1046}
  };
  uint8_t preset = 0;
  if (alarmPlayingTone == "builtin-2") preset = 1;
  else if (alarmPlayingTone == "builtin-3") preset = 2;
  else if (alarmPlayingTone == "builtin-4") preset = 3;
  else if (alarmPlayingTone == "builtin-5") preset = 4;
  else if (alarmPlayingTone == "builtin-6") preset = 5;
  uint32_t beat = sejak(now, tAlarmStart) % 1040UL;
  uint8_t note = (uint8_t)(beat / 260UL);
  bool rest = (beat % 260UL) >= 205UL;
  float frequency = rest ? 0.0f : (float)notes[preset][note];
  static int16_t samples[256];
  for (size_t i = 0; i < 256; i++) {
    int16_t sample = 0;
    if (frequency > 0.0f) {
      alarmAudioPhase += 6.28318530718f * frequency / 16000.0f;
      if (alarmAudioPhase >= 6.28318530718f) alarmAudioPhase -= 6.28318530718f;
      sample = (int16_t)(sinf(alarmAudioPhase) * 6500.0f);
    }
    samples[i] = sample;
  }
  alarmI2S.write((uint8_t *)samples, sizeof(samples));
}

void loopDeepSleep(uint32_t now) {
  if (modeDaya != 2 || alarmAktif || fase != F_TIDUR || !rtcReady || !nextAlarmEpoch) return;
  if (sejak(now, tAktif) < 60000UL) return;
  time_t epoch = 0;
  if (!ds3231ReadTime(epoch)) return;
  if (nextAlarmEpoch <= epoch + 5) return;
  uint64_t sleepUs = (uint64_t)(nextAlarmEpoch - epoch) * 1000000ULL;
  if (sleepUs > 1800000000ULL) sleepUs = 1800000000ULL; // wake every 30 minutes to re-check schedule
  if (wifiAktif) wifiMati();
  WiFi.disconnect(true);
  WiFi.mode(WIFI_OFF);
  if (alarmAudioReady) alarmI2S.end();
  alarmAudioReady = false;
  oled.ssd1306_command(SSD1306_DISPLAYOFF);
  esp_sleep_enable_timer_wakeup(sleepUs);
  esp_deep_sleep_enable_gpio_wakeup(1ULL << PIN_TTP223, ESP_GPIO_WAKEUP_GPIO_HIGH);
  Serial.println("MOBOT Super Hemat: deep-sleep hingga jadwal berikutnya atau sentuhan.");
  Serial.flush();
  esp_deep_sleep_start();
}

void cekSentuh(uint32_t now) {
  bool raw = digitalRead(PIN_TTP223) == HIGH;
  if (raw != sentuhRaw) {
    sentuhRaw = raw;
    tSentuhRaw = now;
  }
  if (sentuhStabil != sentuhRaw && sejak(now, tSentuhRaw) >= 40) {
    sentuhStabil = sentuhRaw;
    if (sentuhStabil) {
      if (jumlahKetuk < 3) jumlahKetuk++;
      tSentuhTerakhir = now;
    }
  }
  if (jumlahKetuk && sejak(now, tSentuhTerakhir) >= WAKTU_KETUK_MS) {
    uint8_t ketuk = jumlahKetuk;
    jumlahKetuk = 0;
    gesturSentuh = ketuk >= 3 ? 3 : (ketuk == 2 ? 2 : 1);
    urutanSentuh++;
    if (ketuk == 1) {
      if (alarmAktif) {
        hentikanAlarmLokal();
      } else {
        interaksi();
        const char *reaksi[] = {"senang", "kedipsenyum", "ketawa", "semangat"};
        mulaiEfekSegera(undiReaksi(reaksi, 4));
      }
    } else if (!musikCompanion) {
      interaksi();
      mulaiEfekSegera(idxKaget);
    }
    hashLayar = 0;
  }
}

// ======================= 16. SETUP + LOOP =======================
void setup() {
  if (CPU_MHZ) setCpuFrequencyMhz(CPU_MHZ);           // hemat arus; harus paling awal sebelum WiFi/I2C dipakai
  Serial.begin(115200);                               // jangan tunggu Serial: robot harus jalan tanpa USB
  pinMode(PIN_LED, OUTPUT);
  digitalWrite(PIN_LED, HIGH);                        // LED mati
  pinMode(PIN_TOMBOL, INPUT_PULLUP);
  pinMode(PIN_TTP223, INPUT_PULLDOWN);
  wakeFromTouch = esp_sleep_get_wakeup_cause() == ESP_SLEEP_WAKEUP_GPIO;
  sentuhRaw = sentuhStabil = wakeFromTouch ? false : (digitalRead(PIN_TTP223) == HIGH);

  muatPengaturan();
  if (wakeFromTouch) {
    modeDaya = 1;
    prefs.putUChar("pwr", modeDaya);
    tSentuhRaw = millis() - 60;
  }                                   // baca pengaturan tersimpan (atau nilai bawaan)
  Wire.begin(PIN_SDA, PIN_SCL);
  Wire.setClock(400000);
  ds3231Begin();
  if (rtcReady) jadwalkanAlarmBerikutnya();
  if (!mulaiOled()) galatOled();
  if (cfg.putarLayar) oled.setRotation(2);
  randomSeed(esp_random());

  idxKaget = cariEfek("kaget");
  idxSenang = cariEfek("senang");
  idxMarah = cariEfek("marah");
  sapaLayar();
  aturKecerahan(cfg.kecerahan);
  siapkanRute();

  kini = millis();
  uint32_t now = kini;
  for (int i = 0; i < P_JUMLAH; i++) { cur[i] = NILAI_DASAR[i]; tgt[i] = cur[i]; kk[i] = K_DASAR[i]; }
  cur[P_BL] = cur[P_BR] = 0;                          // baru menyala: mata membuka pelan
  tMasukFase = now; tAktif = now;
  if (modeDaya == 2 && !wakeFromTouch) fase = F_TIDUR;
  tTambahLapar = tTambahHaus = tTambahCapek = tSimpanKebutuhan = now;
  tKedip = now + rnd(1500, 3000); tLirik = now + 800; tGetar = now + 500;
  jadwalAksi(now);
  tAksi = now + rnd(4000, 7000);                      // aksi idle pertama cepat, biar kelihatan

  if (cfg.wifiAwal) tWifiAwal = now + 1500;           // WiFi menyala setelah mata terbuka
  else if (cfg.homeSsid[0]) {
    WiFi.mode(WIFI_STA);
    WiFi.setAutoReconnect(true);
    WiFi.begin(cfg.homeSsid, cfg.homePass);
  }
  Serial.println("Mochi v2.2 OLED + GPX siap. Diam 3 menit = marah; BOOT: ketuk=kaget, tahan=senang, 3 dtk=WiFi, 10 dtk=reset.");
}

void loop() {
  static uint32_t tFrame = 0;
  kini = millis();
  uint32_t now = kini;
  cekTombol(now);
  cekSerial(now);
  cekSentuh(now);
  cekKebutuhan(now);
  cekMoodMarah(now);
  cekFase(now);
  loopWifi(now);
  ds3231SyncNtp(now);
  cekAlarmLokal(now);
  loopAlarmAudio(now);
  loopDeepSleep(now);
  if (cfgKotor && sejak(now, tCfgKotor) > 1500) simpanPengaturan();
  if (tWifiAwal && sudah(now, tWifiAwal)) { tWifiAwal = 0; wifiNyala(now); if (wifiAktif) tInfoAwal = now + 400; }
  if (tInfoAwal && sudah(now, tInfoAwal)) { tInfoAwal = 0; if (wifiAktif) tampilNotif(N_WIFI_ON, 6000); }
  if (now - tFrame >= 33) {                           // ±30 fps, tapi layar hanya dikirim bila berubah
    tFrame = now;
    langkahWajah(now);
    if (fase != F_LAYAR_MATI && !gambarNotif(now)) gambarWajah(now);
  }
  delay(1);                                           // beri napas ke sistem (WiFi)
}

// ======================= 17. HALAMAN KONTROL (HTML) =======================
// Halaman web yang dikirim ke iPhone: HTML + CSS + JavaScript biasa, boleh diedit.
// Tombol efek dibuat otomatis dari daftar EFEK di atas (lewat /api/efek).
const char HALAMAN[] PROGMEM = R"rawliteral(
<!doctype html>
<html lang="id">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<meta name="color-scheme" content="light dark">
<meta name="apple-mobile-web-app-capable" content="yes">
<meta name="apple-mobile-web-app-title" content="Mochi">
<title>Mochi Robot</title>
<style>
:root{
 color-scheme:light;
 --md-primary:#6750A4;--md-on-primary:#FFFFFF;--md-primary-container:#EADDFF;--md-on-primary-container:#21005D;
 --md-secondary:#625B71;--md-on-secondary:#FFFFFF;--md-secondary-container:#E8DEF8;--md-on-secondary-container:#1D192B;
 --md-tertiary:#7D5260;--md-tertiary-container:#FFD8E4;--md-on-tertiary-container:#31111D;
 --md-error:#B3261E;--md-error-container:#F9DEDC;--md-on-error-container:#410E0B;
 --md-bg:#F7F2FA;--md-surface:#FFFBFF;--md-surface-low:#F4EFF7;--md-surface-high:#ECE6F0;
 --md-surface-highest:#E6E0E9;--md-on-surface:#211A24;--md-on-variant:#625B66;
 --md-outline:#79717F;--md-outline-variant:#E7E0EB;--md-track:#E7E0EB;
 --md-success:#386A20;--md-success-container:#D9EAD0;
 --radius-xl:28px;--radius-lg:22px;--radius-md:16px;--radius-pill:999px;
}
@media(prefers-color-scheme:dark){
 :root{
  color-scheme:dark;
  --md-primary:#D0BCFF;--md-on-primary:#381E72;--md-primary-container:#4F378B;--md-on-primary-container:#EADDFF;
  --md-secondary:#CCC2DC;--md-on-secondary:#332D41;--md-secondary-container:#4A4458;--md-on-secondary-container:#E8DEF8;
  --md-tertiary:#EFB8C8;--md-tertiary-container:#633B48;--md-on-tertiary-container:#FFD8E4;
  --md-error:#F2B8B5;--md-error-container:#8C1D18;--md-on-error-container:#F9DEDC;
  --md-bg:#141218;--md-surface:#1D1B20;--md-surface-low:#211F26;--md-surface-high:#2B2930;
  --md-surface-highest:#36343B;--md-on-surface:#E6E0E9;--md-on-variant:#CAC4D0;
  --md-outline:#938F99;--md-outline-variant:#49454F;--md-track:#49454F;
  --md-success:#B1D18A;--md-success-container:#304C27;
 }
}
*{box-sizing:border-box;-webkit-tap-highlight-color:transparent}
html{-webkit-text-size-adjust:100%;background:var(--md-bg)}
[hidden]{display:none!important}
body{
 margin:0 auto;max-width:760px;min-height:100vh;background:var(--md-bg);color:var(--md-on-surface);
 font:15px/1.5 Roboto,"Noto Sans",system-ui,sans-serif;
 padding:max(16px,env(safe-area-inset-top)) max(16px,env(safe-area-inset-right)) max(34px,env(safe-area-inset-bottom)) max(16px,env(safe-area-inset-left))
}
button,input,select{font:inherit;touch-action:manipulation}
button{cursor:pointer;transition:background .18s,transform .18s,box-shadow .18s}
button:focus-visible,input:focus-visible,select:focus-visible{outline:3px solid var(--md-primary);outline-offset:3px}
header{display:flex;justify-content:space-between;align-items:center;gap:12px;margin:4px 0 18px;min-height:52px}
h1{font-size:24px;line-height:1.2;font-weight:650;letter-spacing:-.035em;margin:0}
h2{font-size:18px;line-height:1.3;letter-spacing:-.02em;font-weight:650;color:var(--md-on-surface);margin:0 0 14px}
.chip{background:var(--md-secondary-container);border-radius:var(--radius-pill);padding:7px 13px;font-size:12px;color:var(--md-on-secondary-container);font-weight:600;white-space:nowrap}
.k{background:var(--md-surface);border:1px solid var(--md-outline-variant);border-radius:var(--radius-xl);padding:20px;margin:0 0 14px;box-shadow:0 1px 2px #211a2408}
.kecil{font-size:12px;color:var(--md-on-variant);margin:12px 0 0;line-height:1.5}
.tab{display:flex;gap:4px;background:var(--md-surface-high);border-radius:var(--radius-pill);padding:4px;margin-bottom:14px}
.tab button{flex:1;min-height:42px;border:0;background:transparent;color:var(--md-on-variant);font-weight:600;font-size:13px;padding:0 10px;border-radius:var(--radius-pill)}
.tab .on{background:var(--md-secondary-container);color:var(--md-on-secondary-container);box-shadow:0 1px 2px #211a2417}
.grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:9px}
.efek{display:flex;align-items:center;gap:10px;min-height:54px;padding:9px 13px;border:1px solid var(--md-outline-variant);border-radius:18px;background:var(--md-surface-low);color:var(--md-on-surface);font-size:14px;font-weight:550;text-align:left;min-width:0}
.efek.main{background:var(--md-primary-container);border-color:var(--md-primary);color:var(--md-on-primary-container)}
.emo{font-size:23px;line-height:1;flex:none}
.needs{display:grid;grid-template-columns:1fr;gap:16px;margin:14px 0 6px}
.needHead{display:flex;justify-content:space-between;align-items:center;gap:10px;font-size:14px;margin-bottom:7px}
.needHead b{color:var(--md-on-variant);font-weight:650;font-variant-numeric:tabular-nums}
.needTrack{height:12px;border-radius:var(--radius-pill);background:var(--md-track);overflow:hidden}
.needFill{height:100%;width:0;border-radius:var(--radius-pill);background:var(--md-primary);transition:width .3s ease,background .3s ease}
.needFill.urgent{background:var(--md-error)}
.needButtons{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:9px;margin-top:14px}
.needButtons .btn{min-width:0}
#needMood{font-size:13px;color:var(--md-on-variant);margin:13px 0 0}
.needHint{font-size:12px;color:var(--md-on-variant);margin:8px 0 0;line-height:1.45}
.efek:active,.btn:active,.pil:active,.c2:active{transform:scale(.98)}
.baris{display:flex;gap:9px;margin-top:12px}
.btn{flex:1;min-width:0;min-height:48px;border:1px solid var(--md-outline-variant);border-radius:var(--radius-pill);background:var(--md-secondary-container);color:var(--md-on-secondary-container);font-size:14px;font-weight:650;padding:0 14px}
.btn:disabled{opacity:.38;cursor:not-allowed}
.btn.bahaya{background:var(--md-error-container);border-color:var(--md-error);color:var(--md-on-error-container)}
.pils{display:flex;flex-wrap:wrap;gap:8px;margin-bottom:6px}
.pil{min-height:44px;border:1px solid var(--md-outline-variant);border-radius:var(--radius-pill);background:var(--md-surface-high);color:var(--md-on-surface);font-size:13px;font-weight:600;padding:0 16px}
label{display:block;margin:16px 0 0;font-size:14px;color:var(--md-on-surface)}
label b{float:right;color:var(--md-on-variant);font-weight:600;font-variant-numeric:tabular-nums}
input[type=range]{width:100%;height:34px;margin:6px 0 0;accent-color:var(--md-primary)}
.sw{display:flex;justify-content:space-between;align-items:center;gap:14px}
.sw input{-webkit-appearance:none;appearance:none;width:52px;height:32px;border:2px solid var(--md-outline);border-radius:var(--radius-pill);background:var(--md-surface-highest);position:relative;margin:0;flex:none;transition:.2s}
.sw input:checked{background:var(--md-primary);border-color:var(--md-primary)}
.sw input::after{content:"";position:absolute;top:3px;left:3px;width:22px;height:22px;border-radius:50%;background:var(--md-outline);transition:.2s}
.sw input:checked::after{width:24px;height:24px;top:2px;left:24px;background:var(--md-on-primary)}
input[type=text],select{width:100%;margin-top:7px;padding:14px 15px;font-size:15px;font-family:inherit;color:var(--md-on-surface);background:var(--md-surface-low);border:1px solid var(--md-outline-variant);border-radius:16px;min-height:50px}
details{margin-top:16px;border-top:1px solid var(--md-outline-variant);padding-top:8px}
summary{font-weight:650;font-size:14px;padding:10px 0;color:var(--md-on-surface)}
.kat{font-size:12px;color:var(--md-primary);font-weight:700;margin:14px 0 8px}
.chips{display:flex;flex-wrap:wrap;gap:7px}
.c2{min-height:42px;border:1px solid var(--md-outline-variant);border-radius:var(--radius-pill);background:var(--md-surface-low);color:var(--md-on-surface);font-size:13px;padding:0 13px}
.c2.on{background:var(--md-primary-container);border-color:var(--md-primary);color:var(--md-on-primary-container)}
.putus{background:var(--md-error-container);color:var(--md-on-error-container);border:1px solid var(--md-error);border-radius:18px;padding:13px 16px;margin-bottom:14px;font-size:13px}
#toast{position:fixed;left:50%;bottom:max(22px,env(safe-area-inset-bottom));transform:translate(-50%,16px);background:var(--md-on-surface);color:var(--md-surface);border-radius:var(--radius-pill);padding:11px 17px;font-size:13px;opacity:0;transition:.22s;pointer-events:none;white-space:nowrap;max-width:calc(100vw - 32px);overflow:hidden;text-overflow:ellipsis;box-shadow:0 3px 12px #0002}
#toast.on{opacity:1;transform:translate(-50%,0)}
@media(min-width:620px){.needs{grid-template-columns:repeat(3,minmax(0,1fr))}}
@media(max-width:380px){body{padding-left:12px;padding-right:12px}.k{padding:16px}.grid{grid-template-columns:1fr}.baris{flex-wrap:wrap}.btn{min-height:46px}}
@media(prefers-reduced-motion:reduce){*,*::before,*::after{transition:none!important;scroll-behavior:auto!important}}
</style>
</head>
<body>
<header><div><h1>Mochi Buddy</h1><div class="kecil" style="margin-top:3px">Panel kontrol robot</div></div><span id="status" class="chip" role="status">Menghubungkan…</span></header>
<div id="putus" class="putus" hidden>Terputus dari robot. Mencoba lagi…</div>
<noscript><div class="putus">Halaman ini butuh JavaScript.</div></noscript>

<section class="k" id="petCard">
  <h2>Kebutuhan & mood Mochi</h2>
  <div class="needs">
    <div>
      <div class="needHead"><span>🍙 Lapar</span><b id="laparValue">18%</b></div>
      <div class="needTrack"><div class="needFill" id="laparBar"></div></div>
    </div>
    <div>
      <div class="needHead"><span>💧 Haus</span><b id="hausValue">14%</b></div>
      <div class="needTrack"><div class="needFill" id="hausBar"></div></div>
    </div>
    <div>
      <div class="needHead"><span>😴 Capek</span><b id="capekValue">8%</b></div>
      <div class="needTrack"><div class="needFill" id="capekBar"></div></div>
    </div>
  </div>
  <label class="sw">Kebutuhan & mood otomatis Mochi <input type="checkbox" data-k="pet"></label>
  <p class="needHint">OFF membekukan nilai lapar, haus, capek, dan mood marah otomatis. Nyalakan lagi untuk melanjutkan.</p>
  <div class="needButtons">
    <button class="btn" id="beriMakan">🍙 Beri makan</button>
    <button class="btn" id="beriMinum">💧 Beri minum</button>
    <button class="btn" id="temani">🎮 Ajak bermain</button>
    <button class="btn" id="istirahatkan">🛏️ Istirahatkan</button>
  </div>
  <p id="needMood">Mochi sedang baik-baik saja.</p>
  <p class="needHint">Bar bertambah saat waktu berjalan. Setelah 3 menit tanpa interaksi, Mochi akan marah. Nilai ini adalah simulasi virtual, bukan sensor fisik.</p>
</section>

<section class="k">
  <h2>Mainkan efek</h2>
  <div class="tab" id="tab"></div>
  <div class="grid" id="grid"></div>
  <div class="baris">
    <button class="btn" id="acak">🎲 Acak</button>
    <button class="btn" id="bangun">☀️ Bangun</button>
    <button class="btn" id="tidur">😴 Tidur</button>
  </div>
  <p class="kecil">Selesai satu efek, robot kembali ke idle seperti biasa.</p>
</section>

<section class="k">
  <h2>Gaya idle</h2>
  <div class="pils" id="preset"></div>
  <label>Seberapa sering beraksi <b></b><input type="range" data-k="akt" data-u="/5" min="1" max="5"></label>
  <label>Seberapa sering berkedip <b></b><input type="range" data-k="kdp" data-u="/5" min="1" max="5"></label>
  <details><summary>Efek yang boleh muncul sendiri</summary><div id="idl"></div></details>
</section>

<section class="k">
  <h2>Layar dan tidur</h2>
  <label>Kecerahan <b></b><input type="range" data-k="kec" data-u="%" data-d="2.55" min="2" max="100"></label>
  <label>Ngantuk setelah didiamkan <b></b><input type="range" data-k="ngt" data-m="60" data-u=" menit" data-nol="tidak pernah" min="0" max="30"></label>
  <label>Tidur setelah didiamkan <b></b><input type="range" data-k="tdr" data-m="60" data-u=" menit" min="1" max="60"></label>
  <label>Layar mati setelah tidur <b></b><input type="range" data-k="lym" data-m="60" data-u=" menit" data-nol="AOD selalu aktif" min="0" max="60"></label>
  <p class="kecil">AOD: pilih 0 agar wajah OLED tetap tampil. Saat Mochi tidur, kecerahan otomatis diredupkan.</p>
  <label class="sw">Putar layar 180° <input type="checkbox" data-k="put"></label>
</section>

<section class="k">
  <h2>WiFi dan daya</h2>
  <label>WiFi mati otomatis setelah ditinggal
    <select data-k="wfm"><option value="0">Tidak pernah</option><option value="5">5 menit</option><option value="10">10 menit</option><option value="20">20 menit</option><option value="30">30 menit</option><option value="60">1 jam</option></select></label>
  <label class="sw">WiFi menyala saat robot dihidupkan <input type="checkbox" data-k="wfa"></label>
  <label class="sw">LED biru saat WiFi aktif <input type="checkbox" data-k="led"></label>
  <label>Nama WiFi (1–14 karakter)<input type="text" id="ssid" maxlength="14" autocapitalize="off" autocomplete="off" autocorrect="off" spellcheck="false"></label>
  <label>Kata sandi (8–14 karakter)<input type="text" id="sandi" maxlength="14" autocapitalize="off" autocomplete="off" autocorrect="off" spellcheck="false"></label>
  <div class="baris"><button class="btn" id="simpanwifi">Simpan nama dan sandi</button></div>
  <hr>
  <h3>Wi-Fi rumah · koneksi internet</h3>
  <p class="kecil">Hotspot konfigurasi dapat tetap aktif sementara Mochi bergabung ke router rumah. Kredensial disimpan lokal di ESP32.</p>
  <label>SSID router rumah<input id="homeSsid" maxlength="32" autocomplete="off" autocapitalize="off"></label>
  <label>Kata sandi router rumah<input id="homePass" type="password" maxlength="63" autocomplete="new-password"></label>
  <div class="baris"><button class="btn" id="simpanHome">Sambungkan ke Wi-Fi rumah</button></div>
  <hr>
  <h3>Hubungkan ke Mochi Cloud</h3>
  <p class="kecil">Buat kode pairing di website Mochi Cloud, lalu masukkan kode 8 karakter di sini. Proses memakai HTTPS dengan verifikasi sertifikat.</p>
  <label>Kode pairing Cloud<input id="cloudCode" maxlength="8" autocapitalize="characters" autocomplete="off"></label>
  <div class="baris"><button class="btn" id="pairCloud">Pair ke Cloud</button></div>
  <div class="baris"><button class="btn" id="ulang">Terapkan sekarang</button><button class="btn" id="mati">Matikan WiFi</button></div>
  <p class="kecil">Nama dan sandi baru berlaku setelah WiFi dimulai ulang, dan iPhone akan terputus. Tahan tombol BOOT 3 detik untuk menyalakan atau mematikan WiFi. Lupa sandi? Tahan BOOT 10 detik untuk reset.</p>
  <div class="baris"><button class="btn" id="reset">Reset semua pengaturan</button></div>
</section>
<p class="kecil" style="text-align:center">Mochi Robot · <span id="ver"></span> · http://192.168.4.1</p>
<div id="toast"></div>

<script>
const $=s=>document.querySelector(s);
const EMO={celingak:'👀',mikir:'🤔',penasaran:'🧐',fokus:'😠',sinis:'😒',melamun:'💭',bola:'🏀',kedipcepat:'😉',putarmata:'🙄',senang:'😊',kaget:'😲',cinta:'😍',bintang:'🤩',ketawa:'😆',malu:'😳',gugup:'😰',marah:'😡',sedih:'😢',pusing:'🌀',mati:'💀',glitch:'👾',bersin:'🤧',menguap:'🥱',ngumpet:'🙈',loading:'⏳',scan:'🔍',kedipsebelah:'😜',bingung:'😕',bangga:'😌',semangat:'🤗',cemas:'😟',jengkel:'😤',mager:'😪',kedipsenyum:'😏',panik:'😱',hiper:'⚡',lapar:'🍙',haus:'💧',sakit:'🤒',curiga:'🤨'};
const KAT=['Umum','Emosi','Lucu'], FASE=['aktif','ngantuk','tidur','layar mati'];
const PRESET=[['🌿 Tenang',2,2,[0]],['⚖️ Seimbang',3,3,[0,1,2]],['⚡ Lincah',5,4,[0,1,2]],['🎭 Ekspresif',4,3,[1,2]]];
let efek=[],cfg={},st={},tab=0,gagal=0;

// Kirim permintaan ke robot. Tanpa data = GET, dengan data = POST (form).
async function api(url,data){
  const c=new AbortController(),t=setTimeout(()=>c.abort(),4500);
  try{
    const o={cache:'no-store',signal:c.signal};
    if(data){o.method='POST';o.headers={'Content-Type':'application/x-www-form-urlencoded'};o.body=new URLSearchParams(data)}
    const r=await fetch(url,o);
    if(!r.ok)throw new Error(r.status);
    return await r.json();
  }finally{clearTimeout(t)}
}
let tt;function toast(m){const e=$('#toast');e.textContent=m;e.classList.add('on');clearTimeout(tt);tt=setTimeout(()=>e.classList.remove('on'),1700)}

// ---- mainkan efek ----
function gambarTab(){
  const w=$('#tab');w.innerHTML='';
  KAT.forEach((n,i)=>{const b=document.createElement('button');b.textContent=n;b.className=i==tab?'on':'';
    b.onclick=()=>{tab=i;gambarTab();gambarGrid()};w.append(b)});
}
function gambarGrid(){
  const g=$('#grid');g.innerHTML='';
  efek.filter(e=>e.c==tab).forEach(e=>{
    const b=document.createElement('button');b.className='efek'+(st.efek==e.k?' main':'');b.dataset.k=e.k;
    b.innerHTML='<span class="emo"></span><span></span>';
    b.firstChild.textContent=EMO[e.k]||'✨';b.lastChild.textContent=e.n;
    b.onclick=()=>main(e);g.append(b);
  });
}
function sorot(k){document.querySelectorAll('.efek').forEach(b=>b.classList.toggle('main',b.dataset.k==k))}
function gambarKebutuhan(){
  const level=[
    ['lapar','laparBar','laparValue'],
    ['haus','hausBar','hausValue'],
    ['capek','capekBar','capekValue']
  ];
  level.forEach(([key,barId,valueId])=>{
    const nilai=Math.max(0,Math.min(100,Number(st[key]||0)));
    const bar=$('#'+barId);
    bar.style.width=nilai+'%';
    bar.classList.toggle('urgent',nilai>=70);
    bar.setAttribute('aria-valuenow',String(nilai));
    $('#'+valueId).textContent=nilai+'%';
  });
  const aktif=!!st.pet;
  ['beriMakan','beriMinum','temani','istirahatkan'].forEach(id=>{$('#'+id).disabled=!aktif;});
  let pesan='Mochi sedang baik-baik saja.';
  if(!aktif) pesan='Fitur kebutuhan & mood otomatis sedang OFF. Nyalakan sakelar untuk merawat Mochi.';
  else if(st.marah) pesan='😡 Mochi marah karena terlalu lama tidak diajak berinteraksi. Sentuh ekspresi atau ajak bermain.';
  else if(st.lapar>=70) pesan='🍙 Mochi lapar. Beri makan agar rasa laparnya turun.';
  else if(st.haus>=70) pesan='💧 Mochi haus. Beri minum sekarang.';
  else if(st.capek>=75) pesan='😴 Mochi sangat capek. Istirahatkan agar energinya pulih.';
  else if(st.capek>=45) pesan='Mochi mulai lelah. Tidak ada salahnya istirahat sebentar.';
  $('#needMood').textContent=pesan;
}
async function rawat(aksi,pesan){
  try{
    await api('/api/rawat',{a:aksi});
    await poll();
    toast(pesan);
  }catch(_){toast('Perawatan Mochi gagal dikirim')}
}
async function main(e){
  try{await api('/api/main',{k:e.k});toast('Memainkan: '+e.n);sorot(e.k)}catch(_){toast('Gagal mengirim')}
}
async function aksi(a,pesan){try{await api('/api/aksi',{a});toast(pesan)}catch(_){toast('Gagal mengirim')}}

// ---- simpan pengaturan (digabung dan ditunda sebentar) ----
let antri={},tm2;
function simpan(d){
  Object.assign(antri,d);clearTimeout(tm2);
  tm2=setTimeout(async()=>{
    const kirim=antri;antri={};
    try{cfg=await api('/api/pengaturan',kirim);cfg.idl=String(cfg.idl||'0');isiKontrol();toast('Tersimpan ✓')}catch(_){toast('Gagal menyimpan')}
  },350);
}
function teks(el,v){
  const m=+el.dataset.m||1,d=+el.dataset.d||1,n=Math.round(v/m/d);
  return (n==0&&el.dataset.nol)?el.dataset.nol:n+(el.dataset.u||'');
}
function isiKontrol(){
  document.querySelectorAll('[data-k]').forEach(el=>{
    const k=el.dataset.k,v=cfg[k];if(v===undefined)return;
    if(el.type=='range'){el.value=v/(+el.dataset.m||1)/(+el.dataset.d||1);el.parentNode.querySelector('b').textContent=teks(el,v)}
    else if(el.type=='checkbox')el.checked=!!v;else el.value=v;
  });
  if(document.activeElement!==$('#ssid'))$('#ssid').value=cfg.ssid||'';
  if(document.activeElement!==$('#sandi'))$('#sandi').value=cfg.sandi||'';
  gambarIdle();
}
function pasangKontrol(){
  document.querySelectorAll('[data-k]').forEach(el=>{
    const k=el.dataset.k;
    if(el.type=='range'){
      el.oninput=()=>{el.parentNode.querySelector('b').textContent=teks(el,el.value*(+el.dataset.m||1)*(+el.dataset.d||1))};
      el.onchange=()=>simpan({[k]:Math.round(el.value*(+el.dataset.m||1)*(+el.dataset.d||1))});
    }else if(el.type=='checkbox')el.onchange=()=>simpan({[k]:el.checked?1:0});
    else el.onchange=()=>simpan({[k]:el.value});
  });
}

// ---- gaya idle dan pilihan efek ----
function maskIdleBig(){try{return BigInt(String(cfg.idl||'0'))}catch(_){return 0n}}
function gambarIdle(){
  const w=$('#idl');w.innerHTML='';
  KAT.forEach((n,ki)=>{
    const h=document.createElement('div');h.className='kat';h.textContent=n;w.append(h);
    const row=document.createElement('div');row.className='chips';
    efek.filter(e=>e.c==ki).forEach(e=>{
      const bit=1n<<BigInt(e.i);
      const b=document.createElement('button');b.className='c2'+((maskIdleBig()&bit)?' on':'');
      b.textContent=(EMO[e.k]||'')+' '+e.n;
      b.onclick=()=>{const next=maskIdleBig()^bit;cfg.idl=next.toString();b.classList.toggle('on',!!(next&bit));simpan({idl:cfg.idl})};
      row.append(b);
    });
    w.append(row);
  });
}
function pakaiPreset(p){
  let m=0n;
  efek.forEach(e=>{if(e.c>2||p[3].includes(e.c))m|=1n<<BigInt(e.i)});
  cfg.idl=m.toString();
  simpan({akt:p[1],kdp:p[2],idl:cfg.idl});
}
function konfirm(btn,fn){
  const asli=btn.textContent;let siap=false,tm;
  btn.onclick=()=>{
    if(!siap){siap=true;btn.textContent='Ketuk lagi untuk yakin';btn.classList.add('bahaya');
      tm=setTimeout(()=>{siap=false;btn.textContent=asli;btn.classList.remove('bahaya')},3000);return}
    clearTimeout(tm);siap=false;btn.textContent=asli;btn.classList.remove('bahaya');fn();
  };
}

// ---- status berkala ----
async function poll(){
  if(document.hidden)return;
  try{
    st=await api('/api/info');gagal=0;$('#putus').hidden=true;
    $('#status').textContent=st.marah?'marah':(FASE[st.fase]||'');$('#ver').textContent='v'+st.v;sorot(st.efek);gambarKebutuhan();
  }catch(_){if(++gagal>=2){$('#putus').hidden=false;$('#status').textContent='terputus'}}
}

async function mulai(){
  try{
    efek=await api('/api/efek');cfg=await api('/api/pengaturan');cfg.idl=String(cfg.idl||'0');st=await api('/api/info');
    gambarTab();gambarGrid();isiKontrol();poll();
  }catch(_){$('#putus').hidden=false;setTimeout(mulai,2500)}
}
PRESET.forEach(p=>{const b=document.createElement('button');b.className='pil';b.textContent=p[0];b.onclick=()=>pakaiPreset(p);$('#preset').append(b)});pasangKontrol();
$('#acak').onclick=()=>aksi('acak','Efek acak 🎲');
$('#bangun').onclick=()=>aksi('bangun','Bangun!');
$('#tidur').onclick=()=>aksi('tidur','Zzz…');
$('#beriMakan').onclick=()=>rawat('makan','Mochi sudah diberi makan 🍙');
$('#beriMinum').onclick=()=>rawat('minum','Mochi sudah diberi minum 💧');
$('#temani').onclick=()=>rawat('temani','Mochi senang diajak bermain 🎮');
$('#istirahatkan').onclick=()=>rawat('istirahat','Mochi mulai beristirahat 😴');
$('#simpanwifi').onclick=()=>{
  const s=$('#ssid').value.trim(),p=$('#sandi').value;
  if(s.length<1||s.length>14||/["\\]/.test(s+p))return toast('Nama 1–14 karakter, tanpa " atau \\');
  if(p.length<8||p.length>14)return toast('Sandi harus 8–14 karakter');
  simpan({ssid:s,sandi:p});
};
$('#simpanHome').onclick=async()=>{
  const ssid=$('#homeSsid').value.trim(),password=$('#homePass').value;
  if(!ssid||ssid.length>32)return toast('SSID rumah harus 1–32 karakter');
  if(password.length>0&&password.length<8)return toast('Sandi Wi-Fi minimal 8 karakter');
  try{await api('/api/network',{ssid,password});toast('Mencoba tersambung ke router rumah…')}
  catch(_){toast('Pengaturan Wi-Fi rumah gagal disimpan')}
};
$('#pairCloud').onclick=async()=>{
  const code=$('#cloudCode').value.trim().toUpperCase();
  if(!/^[A-HJ-NP-Z2-9]{8}$/.test(code))return toast('Kode pairing harus 8 karakter');
  try{await api('/api/cloud/pair',{code});$('#cloudCode').value='';toast('Mochi berhasil dipasangkan ke Cloud')}
  catch(_){toast('Pairing gagal. Pastikan Wi-Fi rumah terhubung dan kode masih berlaku.')}
};
konfirm($('#ulang'),async()=>{try{await api('/api/wifi',{a:'ulang'});toast('WiFi dimulai ulang…')}catch(_){}});
konfirm($('#mati'),async()=>{try{await api('/api/wifi',{a:'mati'});toast('WiFi dimatikan')}catch(_){}});
konfirm($('#reset'),async()=>{try{await api('/api/reset',{a:'ya'});toast('Direset, robot restart…')}catch(_){}});
setInterval(poll,2000);document.addEventListener('visibilitychange',poll);
mulai();
</script>
</body>
</html>
)rawliteral";