from pathlib import Path
import re
import xml.etree.ElementTree as ET

ROOT = Path(__file__).parent
fw = (ROOT / "firmware/MochiRobot_v2.ino").read_text(encoding="utf-8")
alarm_header = (ROOT / "firmware/MochiAlarmCore.h").read_text(encoding="utf-8")
audio_header = (ROOT / "firmware/MochiAudioCore.h").read_text(encoding="utf-8")
main = (ROOT / "android/app/src/main/java/com/mochi/robot/MainActivity.java").read_text(encoding="utf-8")
trip_service = (ROOT / "android/app/src/main/java/com/mochi/robot/TripRecorderService.java").read_text(encoding="utf-8")
trip_store = (ROOT / "android/app/src/main/java/com/mochi/robot/TripHistoryStore.java").read_text(encoding="utf-8")
gradle = (ROOT / "android/app/build.gradle").read_text(encoding="utf-8")
manifest = ROOT / "android/app/src/main/AndroidManifest.xml"
workflow = (ROOT / ".github/workflows/build.yml").read_text(encoding="utf-8")
assets = ROOT / "android/app/src/main/assets"
icon = ROOT / "android/app/src/main/res/drawable/ic_launcher.xml"

def strip_comments_and_strings(src: str) -> str:
    out = []
    i = 0
    state = "code"
    while i < len(src):
        c = src[i]
        n = src[i + 1] if i + 1 < len(src) else ""
        if state == "code":
            if c == "/" and n == "/":
                state = "line"; out.extend("  "); i += 2; continue
            if c == "/" and n == "*":
                state = "block"; out.extend("  "); i += 2; continue
            if c == '"':
                state = "str"; out.append(" "); i += 1; continue
            if c == "'":
                state = "char"; out.append(" "); i += 1; continue
            out.append(c); i += 1
        elif state == "line":
            if c == "\n":
                state = "code"; out.append("\n")
            else:
                out.append(" ")
            i += 1
        elif state == "block":
            if c == "*" and n == "/":
                state = "code"; out.extend("  "); i += 2
            else:
                out.append("\n" if c == "\n" else " "); i += 1
        else:
            end = '"' if state == "str" else "'"
            if c == "\\":
                out.extend("  "); i += 2
            elif c == end:
                state = "code"; out.append(" "); i += 1
            else:
                out.append("\n" if c == "\n" else " "); i += 1
    return "".join(out)

def balanced(src: str, label: str):
    src = re.sub(r'R"rawliteral\(.*?\)rawliteral"', '""', src, flags=re.S)
    clean = strip_comments_and_strings(src)
    for op, cl in [("{", "}"), ("(", ")"), ("[", "]")]:
        depth = 0
        for idx, ch in enumerate(clean):
            if ch == op: depth += 1
            elif ch == cl:
                depth -= 1
                if depth < 0: raise AssertionError(f"{label}: extra {cl} at {idx}")
        if depth: raise AssertionError(f"{label}: unbalanced {op}{cl}, depth {depth}")

checks = []
def check(name, condition):
    if not condition: raise AssertionError(name)
    checks.append(name)

check("single OLED firmware", "#include <Adafruit_ST7735.h>" not in fw and "tft." not in fw and "const int PIN_SDA    = 0" in fw and "const int PIN_SCL    = 1" in fw)
check("RTC alarm pin map preserves the fixed OLED, BOOT, and LED pins", all(x in fw for x in ("PIN_RTC_INT = 3", "PIN_TTP223  = 4", "PIN_MOTOR   = 5", "PIN_TOMBOL = 9", "PIN_LED    = 8")) and '#include "MochiAlarmCore.h"' in fw)
check("charger-aware Deep Sleep uses GPIO3 wake and GPIO21 charger sense", all(x in fw for x in ("PIN_CHARGER_SENSE = 21","esp_deep_sleep_enable_gpio_wakeup","esp_deep_sleep_start()","chargerTerhubung()","cfg.deepSleepMenit")) and 'server.on("/api/power", HTTP_GET, hPower);' in fw)
check("deep sleep timeout is persisted through firmware settings", all(x in fw for x in ('"dsm"',"deepSleepMenit","deepSleepMinutes")) and "deepSleepMinutes" in fw)
check("RTC one-shot alarm checks the full calendar date", all(x in alarm_header for x in ("now.year != fired.year","now.month != fired.month","now.day != fired.day")))
check("TTP223 requires a fresh touch after the alarm begins", "touchArmed" in alarm_header and "if (!touch) touchArmed = true;" in alarm_header)
check("TTP223 active-high input has an internal pulldown and stale RTC flags are ignored", "pinMode(pinTouch, INPUT_PULLDOWN)" in alarm_header and "Ignore stale hardware flags without a matching persisted alarm slot." in alarm_header)
check("Android deep sleep controls retain core destinations and add Pairing", all(x in main for x in ("confirmManualSleep()","setDeepSleepMinutes(","deepSleepMinutes","/api/power")) and all(x in main for x in ("NAV_HOME = 1","NAV_MAPS = 2","NAV_GPX = 3","NAV_HISTORY = 4","NAV_PAIRING = 5")))

check("native alarm controls stay on Mochi while Pairing is a separate destination", "addAlarmCard();" in main and "private void addAlarmCard()" in main and "NAV_PAIRING = 5" in main and 'menu.add(Menu.NONE, NAV_PAIRING, 4, "Pairing")' in main)
check("Mochi alarm list stays compact by hiding unused slots", "if (!hasConfig) continue;" in main and "private final boolean[] alarmSlotConfigured = new boolean[8]" in main and "if (!alarmSlotConfigured[id]) return id;" in main)
check("alarm creation is disabled until RTC and phone clock are validated", 'alarmAddButton.setEnabled(false);' in main and "alarmAddButton.setEnabled(true);" in main)
check("native alarm controls synchronize local phone time and use RTC API", all(x in main for x in ('"/api/clock"', '"/api/alarms"', "syncAlarmClock()", "refreshAlarmList()", "TimePicker(this)")))
check("native alarm editor exposes independent sound and vibration controls", "Suara dan pilihan ringtone" not in main and "Getar saat alarm aktif" in main and "playRingtonePreview" in main)
check("Android alarm editor degrades unavailable I2S sound to vibration safely", "&& alarmSoundSupported" in main and "sound = false;" in main and "alarmVolumeSeek.setEnabled(state.optBoolean(\"available\", false))" in main)
check("native alarm editor supports one-shot date and weekly recurring schedules", all(x in main for x in ("Sekali saja (pilih tanggal)", "datePicker.getYear()", "datePicker.getMonth() + 1", "datePicker.getDayOfMonth()", "if (!oneShot.isChecked())", "weekdays.setVisibility(checked ? View.GONE : View.VISIBLE)")))
check("one-shot alarm date is persisted and passed to RTC API", "entry.daysMask == 0" in alarm_header and "validDate(entry.year, entry.month, entry.day)" in alarm_header)
check("native alarm editing is blocked when RTC is unavailable or time is invalid", "edit.setEnabled(rtcAvailable && clockValid)" in main)
check("clock, alarm, and physical stop APIs are registered", all(x in fw for x in ('server.on("/api/clock", HTTP_GET, hClock);', 'server.on("/api/alarms", HTTP_GET, hAlarms);', 'server.on("/api/alarms/stop", HTTP_POST, hAlarmStop);')))
check("audio API and I2S pins are integrated without changing OLED/BOOT/LED pins", all(x in fw for x in ("PIN_I2S_BCLK = 6","PIN_I2S_WS   = 7","PIN_I2S_DOUT = 10","server.on(\"/api/ringtones\", HTTP_GET, hRingtones);","server.on(\"/api/ringtones/upload\", HTTP_POST, hRingtoneUploadComplete, hRingtoneUploadChunk);","mochiAudio.begin(PIN_I2S_BCLK, PIN_I2S_WS, PIN_I2S_DOUT)")))
check("sound-only alarms are disabled on boot when audio or ringtone is unavailable", "Prevent a silent alarm after reboot" in fw and "mochiAudio.hasRingtone(String(alarm.ringtone))" in fw and "alarm.enabled = 0;" in fw)
check("sleep wake setup failure restores prior Wi-Fi and prevents an immediate sleep loop", "wifiSebelumnyaAktif" in fw and "if (wifiSebelumnyaAktif) wifiNyala(millis());" in fw and "tAktif = millis();" in fw)
check("audio module supports LittleFS WAV PCM and built-in ringtones", all(x in audio_header for x in ("LittleFS.begin(false)","WAV PCM 16-bit mono 16000 Hz","mochi_bell","soft_rise","pixel_pulse","beginUpload","finishUpload","renameUserRingtone","deleteUserRingtone")))
check("uploaded ringtone catalog separates JSON items from built-in tones", 'out += ",";' in audio_header and "if (!first) out += \",\";" not in audio_header)
check("alarm POST validates raw numeric fields before narrowing", "Validate raw form values before narrowing" in fw and "rawDays > 127" in fw and "rawHour > 23" in fw)
check("alarm structure stores independent sound, vibration and ringtone", all(x in alarm_header for x in ("uint8_t vibration;","uint8_t sound;","char ringtone[24];")))
check("audio header is copied into Arduino sketch folder by CI", "cp firmware/MochiAudioCore.h /tmp/MochiRobot_v2/MochiAudioCore.h" in workflow)
check("enabled RTC alarms require working vibration output in this milestone", "entry.enabled && !entry.vibration" in alarm_header)
check("GPX navigation API retained", 'server.on("/api/gpx", HTTP_POST, hGpx);' in fw)
check("three-minute idle anger", "DIAM_MARAH_MS=180000UL" in fw and "cekMoodMarah(now)" in fw)
check("needs API exposes all three bars", all(k in fw for k in (r'\"lapar\":', r'\"haus\":', r'\"capek\":')))
check("care API, four buttons, and needs-card switch", 'server.on("/api/rawat", HTTP_POST, hRawat);' in fw and all(k in fw for k in ('id="beriMakan"','id="beriMinum"','id="temani"','id="istirahatkan"')) and 'data-k="pet"' in fw)
check("care controls disabled when feature is OFF", "['beriMakan','beriMinum','temani','istirahatkan'].forEach" in fw and 'if (!cfg.petAktif) { galatJson(409' in fw)
check("AOD hint in the web panel", 'data-nol="AOD selalu aktif"' in fw)
check("firmware is packaged byte-for-byte", (assets / "MochiRobot_v2.ino").read_text(encoding="utf-8") == fw)
check("wiring guide preserves OLED and documents RTC, touch, motor, wake and charger pins", all(k in (assets / "MOCHI_WIRING.md").read_text(encoding="utf-8") for k in ("GPIO0","GPIO1","GPIO3","GPIO4","GPIO5","GPIO21","wake manual")) and "ST7735" not in (assets / "MOCHI_WIRING.md").read_text(encoding="utf-8"))

balanced(fw, "firmware"); check("firmware delimiters balanced", True)
balanced(alarm_header, "MochiAlarmCore"); check("RTC alarm header delimiters balanced", True)
check("RTC alarm core is packaged byte-for-byte", (assets / "MochiAlarmCore.h").read_text(encoding="utf-8") == alarm_header)
check("I2S audio core is packaged byte-for-byte", (assets / "MochiAudioCore.h").read_text(encoding="utf-8") == audio_header)
balanced(audio_header, "MochiAudioCore"); check("audio header delimiters balanced", True)
balanced(main, "MainActivity"); check("MainActivity delimiters balanced", True)
ET.parse(manifest); check("AndroidManifest XML parses", True)
check("TTS and Android TTS service visibility removed", "TextToSpeech" not in main and "android.intent.action.TTS_SERVICE" not in manifest.read_text(encoding="utf-8"))
ET.parse(icon); check("launcher icon XML parses", True)

check("OLED I2C pins preserved", "const int PIN_SDA    = 0" in fw and "const int PIN_SCL    = 1" in fw)

check("four core destinations plus first-run Pairing tab", all(x in main for x in ("NAV_HOME = 1", "NAV_MAPS = 2", "NAV_GPX = 3", "NAV_HISTORY = 4", "NAV_PAIRING = 5")) and "new BottomNavigationView(this)" in main and all(x in main for x in ('"Mochi"', '"Maps"', '"GPX"', '"Riwayat"', '"Pairing"')) and 'getBoolean("pairing_setup_seen", false)' in main)
check("first-run intro uses the supplied bundled video with a skip control", "showIntro();" in main and "new VideoView(this)" in main and "getIdentifier(" in main and '"mochi_intro", "raw"' in main and "Lewati" in main and "intro_video_seen" in main)
check("Mochi walking animation and animated hero mascot", "drawMochi(" in main and "class MochiMascotView" in main and "Halo, aku " in main and "getPetName()" in main)
check("tab changes and generic clicks are silent", "playThemeSfx(" not in main and "SFX_TAP" not in main and "playThemeSfx(mode)" not in main)
check("first launch asks for a locally stored pet name", "promptPetNameIfNeeded(false)" in main and '"pet_name"' in main and "Ganti nama Mochi" in main)
check("first-run Pairing explains Wi-Fi, verifies firmware API, and can be skipped", all(x in main for x in ("showPairingMode()","ACTION_WIFI_SETTINGS","Periksa & pasangkan","/api/info","finishPairing(true)","robot_paired")))
check("Spotify shortcut opens Spotify without pretending remote controls are configured", "addSpotifyCard();" in main and "https://open.spotify.com/" in main and "Spotify App Remote" in main)
check("first-run pet naming can be skipped", '"LEWATI"' in main and '"pet_name", "Mochi"' in main)
check("gentle custom earcons replace monotonous system beeps", "AudioTrack" in main and "buildEarconSamples" in main and "ToneGenerator" not in main)
check("intro video respects the sound preference, pauses in background, resumes, and has a fallback", "player.setVolume(volume, volume)" in main and "introVideo.pause()" in main and "introVideo.start()" in main and "showIntroFallback()" in main)
check("40 expressive states are exposed in Android gallery", all(x in main for x in ("celingak","mikir","penasaran","fokus","sinis","melamun","bola","kedipcepat","putarmata","senang","kaget","cinta","bintang","ketawa","malu","gugup","marah","sedih","pusing","mati","glitch","bersin","menguap","ngumpet","loading","scan","kedipsebelah","bingung","bangga","semangat","cemas","jengkel","mager","kedipsenyum","panik","hiper","lapar","haus","sakit","curiga")))
check("expression gallery sends supported firmware expression codes", "addExpressionGroup" in main and 'robotPost("/api/main", "k="' in main)
check("firmware declares 44 effects including 40 active expressions", fw.split("const DefEfek EFEK[] = {")[1].split("};")[0].count('{ "') == 44)
check("weighted RNG avoids recent effects with adaptive cooldown", "efekRiwayat[5]" in fw and "efekAdaDiRiwayat(i, cooldown)" in fw and "undiEfek(true, true, false)" in fw)
check("contextual random reactions cover waking, tapping, petting, and care", "undiReaksi(reaksi, 4)" in fw and "reaksi" in fw and "kedipsenyum" in fw)
check("effect duration varies between plays", "efekDurasiAktif" in fw and "rnd(-220, 220)" in fw)
check("64-bit idle mask migrates legacy preferences", "uint64_t maskIdle" in fw and "prefs.getULong64" in fw and "prefs.putULong64" in fw and "maskIdleBig" in fw)
check("embedded expression settings use BigInt for indices above 31", "1n<<BigInt(e.i)" in fw and "BigInt(String(cfg.idl||'0'))" in fw)
check("sound effects and user sound toggle", all(x in main for x in ("SFX_SUCCESS","SFX_ERROR","SFX_HAPPY","SFX_NAVIGATION","sfx_enabled","toggleSound()")))
check("generic tab and button click feedback remains silent", "playThemeSfx(" not in main and "SFX_TAP" not in main)
check("main content transitions are animated", "modeContainer.animate().alpha(1f).translationY(0f)" in main)
check("expression mode has its own Material You screen header", "addModeHeader(mode)" in main and "Ekspresi Mochi" in main and "showOledMode()" in main)
check("Google Maps mode uses a dedicated Material You destination screen", "private void showNavigationMode()" in main and "Tujuan perjalanan" in main and "Mulai navigasi" in main and "Intent.ACTION_VIEW" in main)
check("GPX mode uses a dedicated Material You route-import screen", "private void showGpxMode()" in main and "Ikuti jalur pilihanmu" in main and "Pilih file GPX" in main and "gpxPreview" in main)
check("all four destinations use their dedicated brand-protected Material You palettes", all(x in main for x in ("0xFFA93D74", "0xFF087F9C", "0xFF477C36", "0xFF94602D", "0xFF211620", "0xFF0E1A27", "0xFF102117", "0xFF251A12")) and "colorSurfaceContainerLow" in main and "colorOnSurface" in main and "mainScroll.setBackgroundColor(activePalette.background)" in main)
check("History is a dedicated destination with its own screen", "showHistoryMode()" in main and "private void showHistoryMode()" in main and "SFX_THEME_HISTORY" in main)
check("Light and Dark mode palettes exist for all four destinations", "boolean dark = !lightMode" in main and all(x in main for x in ("0xFFFFF6FA", "0xFF211620", "0xFFF1F8FB", "0xFF0E1A27", "0xFFF3F8EF", "0xFF102117", "0xFFFFF8EF", "0xFF251A12")))
check("theme selection persists across launches", 'getBoolean("light_mode", false)' in main and 'putBoolean("light_mode", lightMode)' in main)
check("header theme control slides its sun/moon icon", "class ThemeToggleView extends View" in main and "ValueAnimator.ofFloat" in main and "themeToggle.setOnClickListener(v -> toggleTheme())" in main and "setContentDescription" in main)
check("Material 3 bottom navigation keeps its active indicator and semantic colors", "bottomNavigation.setItemActiveIndicatorColor" in main and "bottomNavigation.setItemIconTintList" in main and "bottomNavigation.setItemTextColor" in main and "applyNavigationTheme()" in main)
check("GPX preview recolors route markers after theme changes", "pointPaint.setColor(activePalette == null ? 0xFF63D7B0 : activePalette.routeStart)" in main and "pointPaint.setColor(activePalette == null ? 0xFFFFA76A : activePalette.routeEnd)" in main)
check("GPX upload entry and picker", 'button("Pilih file GPX"' in main and "Intent.ACTION_OPEN_DOCUMENT" in main)
check("GPX upload has root validation and 10 MB cap", "validGpxRoot" in main and "MAX_GPX_BYTES" in main and "LimitedInputStream" in main and "FEATURE_PROCESS_DOCDECL" in main)
check("GPX import and foreground GPS", "Intent.ACTION_OPEN_DOCUMENT" in main and "XmlPullParser" in main and "requestLocationUpdates(LocationManager.GPS_PROVIDER" in main)
check("GPX sends cues to firmware", 'robotPost("/api/gpx"' in main and 'server.on("/api/gpx", HTTP_POST, hGpx);' in fw)
check("GPX permissions declared", 'android.permission.ACCESS_FINE_LOCATION' in manifest.read_text(encoding="utf-8") and 'android.permission.ACCESS_COARSE_LOCATION' in manifest.read_text(encoding="utf-8"))
check("external Google Maps ACTION_VIEW", "Intent.ACTION_VIEW" in main)
check("Google Maps navigation URI", "google.navigation:q=" in main)
check("Google Maps app package explicit", 'setPackage("com.google.android.apps.maps")' in main)
check("Google Maps browser URL fallback", "https://www.google.com/maps/dir/?api=1&destination=" in main)
check("robot local API retained", '"/api/main"' in main and '"/api/aksi"' in main and '"/api/gpx"' in fw)

check("OLED panel is embedded WebView", "new WebView(this)" in main and 'loadUrl("http://" + host + "/")' in main)
check("Wi-Fi subnet is validated before connection", "new IpPrefix(address.getAddress(), address.getPrefixLength())" in main)
check("WebView binds to local Wi-Fi network", "bindProcessToNetwork(network)" in main)
check("firmware is packaged inside app", (assets / "MochiRobot_v2.ino").exists())
check("wiring guide is packaged inside app", (assets / "MOCHI_WIRING.md").exists())
check("full wiring guide is displayed inside the Android guide screen", 'readAsset("MOCHI_WIRING.md")' in main and "Langkah wiring lengkap" in main and "wiringBody.setTextIsSelectable(true)" in main)
wiring_guide = (assets / "MOCHI_WIRING.md").read_text(encoding="utf-8")
check("full wiring guide documents the base, v2.3 and v2.4 pin profiles", all(k in wiring_guide for k in ("GPIO0", "GPIO1", "GPIO3", "GPIO4", "GPIO5", "GPIO6", "GPIO7", "GPIO10", "GPIO21", "MAX98357A", "82kΩ", "100kΩ")))
check("wiring guide warns against mixing the conflicting firmware pin maps", "JANGAN menggabungkan" in wiring_guide and "tidak boleh dicampur" in wiring_guide)
check("avatar and hero use the animated Mochi mascot", "new AvatarView(this)" in main and "new MochiMascotView(this)" in main)
check("launcher app icon configured", 'android:icon="@drawable/ic_launcher"' in manifest.read_text(encoding="utf-8"))
check("Mochi Buddy launcher profile and app title", 'android:label="Mochi Buddy"' in manifest.read_text(encoding="utf-8") and 'text("Mochi Buddy"' in main)
check("trip recorder foreground location service is registered", 'android:name=".TripRecorderService"' in manifest.read_text(encoding="utf-8") and "startForeground" in trip_service)
check("trip history retention is 30 days", "RETENTION_MS = 30L * 24L * 60L * 60L * 1000L" in trip_store and "TripHistoryStore.list(this)" in main)
check("Maps trip history auto-saves when returning to MOBOT", "beginGoogleMapsNavigation(value)" in main and '"maps".equals(tripPrefs.getString("trip_recording_source"' in main and "stopTripRecording();" in main)
check("Maps trip record action is wired to a foreground service", "beginGoogleMapsNavigation(value)" in main and "ACTION_START" in trip_service and "ACTION_STOP" in trip_service)
check("WiFi defaults apply once and persist future settings", 'ssid[16]       = "mobo"' in fw and 'sandi[16]      = "12121212"' in fw and 'prefs.getBool("wmv3", false)' in fw)
check("mode-specific SFX are triggered by mode transitions", "playSfx(SFX_THEME_ROAD)" in main and "playSfx(SFX_THEME_NATURE)" in main and "playSfx(SFX_THEME_EXPRESSION)" in main)
check("Mochi Buddy about profile describes ESP32 and OLED", "showAppProfile()" in main and "ESP32-C3 SuperMini" in main and "OLED SSD1306 128×64" in main)
check("launcher icon uses the supplied Mochi photograph", "@drawable/ic_launcher_photo" in icon.read_text(encoding="utf-8"))
check("live robot dashboard parses firmware and Wi-Fi status", "describeRobotDashboard(JSONObject json)" in main and 'json.optString("ssid"' in main and 'json.optInt("klien"' in main)
check("local favorite expressions are persisted", '"favorite_expressions"' in main and "toggleFavoriteExpression" in main and 'TextUtils.join(",", values)' in main)
check("recent expressions are persisted and replayable", '"recent_expressions"' in main and "recordRecentExpression" in main and "playSavedExpression" in main)
check("local activity journal is capped and clearable", '"companion_journal"' in main and "while (entries.size() > 12)" in main and "Hapus jurnal" in main)
check("local rest timer supports 5 10 and 15 minutes", "int[] options = {5, 10, 15}" in main and "startRestTimer(int minutes)" in main and "stopRestTimer()" in main)
check("app version updated to 3.2.0", "versionCode 14" in gradle and "versionName '3.2.0'" in gradle)
check("README documents Mochi Buddy profile and local extras", "Mochi Buddy" in (ROOT / "README.md").read_text(encoding="utf-8") and "Jurnal Mochi" in (ROOT / "README.md").read_text(encoding="utf-8"))

check("Material 3 dependency and Android 11 minimum SDK remain compatible", "com.google.android.material:material:1.13.0" in gradle and "minSdk 24" in gradle)
check("complete app uses Material 3 bottom navigation and adaptive mode headers", "new BottomNavigationView(this)" in main and "addModeHeader(mode)" in main and "setItemActiveIndicatorEnabled(true)" in main)
check("Material You shape and surface tokens are used by every native screen", "MaterialShapeDrawable" in main and "ShapeAppearanceModel.builder()" in main and "setAllCorners(CornerFamily.ROUNDED" in main and "mochi-section-title" in main)
check("expression gallery uses accessible Material 3 tonal chips", "new Chip(this)" in main and "setEnsureMinTouchTargetSize(true)" in main and "new ChipGroup(this)" in main and "setChipBackgroundColor" in main and "playSavedExpression(code)" in main)
check("all destinations use the shared Material You color scheme", all(x in main for x in ("0xFFA93D74", "0xFF087F9C", "0xFF477C36", "0xFF94602D", "0xFF211620", "0xFF0E1A27", "0xFF102117", "0xFF251A12")) and "colorSurfaceContainerLow" in main and "colorOnSurface" in main)
check("legacy illustrated mode banner is no longer mounted", "modeContainer.addView(new ModeThemeView" not in main and "private void addModeHeader(String mode)" in main)
check("embedded ESP32 dashboard uses Material You color and shape tokens", "--md-primary:#6750A4" in fw and "--md-primary:#D0BCFF" in fw and "var(--md-surface)" in fw and "var(--radius-xl)" in fw and "prefers-reduced-motion" in fw)
check("dashboard retains all firmware control bindings after visual refresh", all(x in fw for x in ('data-k="pet"','id="beriMakan"','id="beriMinum"','id="temani"','id="istirahatkan"','id="grid"','id="preset"','id="simpanwifi"','id="reset"')))

check("wallpaper dynamic color is gated to Android 12 and newer", "Build.VERSION.SDK_INT < Build.VERSION_CODES.S" in main and "paletteForModeFallback(mode)" in main)
check("shared native actions use MaterialButton shape and ripple", "import com.google.android.material.button.MaterialButton;" in main and "setCornerRadius(dp(radiusDp))" in main and "setRippleColor" in main)
check("Android 11 emulator test is part of CI", "api-level: 30" in workflow and ":app:connectedDebugAndroidTest" in workflow and (ROOT / "android/app/src/androidTest/java/com/mochi/robot/Android11MaterialCompatibilityTest.java").exists())
check("no Navigation SDK dependency", "com.google.android.libraries.navigation" not in gradle)
check("no API key configuration in workflow", "MOCHI_MAPS_API_KEY" not in workflow)
check("original sketch archive retained", (ROOT / "original-v1.0/mochi_robot/mochi_robot.ino").exists())

print(f"STATIC CHECKS PASSED: {len(checks)}")
for item in checks: print(" -", item)
print("NOTE: Static checks are not Android compilation or physical hardware testing.")
