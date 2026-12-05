from pathlib import Path
import re
import xml.etree.ElementTree as ET

ROOT = Path(__file__).parent
fw = (ROOT / "firmware/MochiRobot_v2.ino").read_text(encoding="utf-8")
main = (ROOT / "android/app/src/main/java/com/mochi/robot/MainActivity.java").read_text(encoding="utf-8")
gradle = (ROOT / "android/app/build.gradle").read_text(encoding="utf-8")
manifest = ROOT / "android/app/src/main/AndroidManifest.xml"
workflow = (ROOT / ".github/workflows/build.yml").read_text(encoding="utf-8")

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
    # Ignore the embedded HTML raw-string in the firmware.
    src = re.sub(r'R"rawliteral\(.*?\)rawliteral"', '""', src, flags=re.S)
    clean = strip_comments_and_strings(src)
    for op, cl in [("{", "}"), ("(", ")"), ("[", "]")]:
        depth = 0
        for idx, ch in enumerate(clean):
            if ch == op:
                depth += 1
            elif ch == cl:
                depth -= 1
                if depth < 0:
                    raise AssertionError(f"{label}: extra {cl} at {idx}")
        if depth:
            raise AssertionError(f"{label}: unbalanced {op}{cl}, depth {depth}")

checks = []
def check(name, condition):
    if not condition:
        raise AssertionError(name)
    checks.append(name)

balanced(fw, "firmware"); check("firmware delimiters balanced", True)
balanced(main, "MainActivity"); check("MainActivity delimiters balanced", True)
ET.parse(manifest); check("AndroidManifest XML parses", True)

check("TFT driver included", "#include <Adafruit_ST7735.h>" in fw)
check("ST7735 mini 160x80 initialization", "tft.initR(INITR_MINI160x80)" in fw)
check("landscape rotation", "tft.setRotation(1)" in fw)
check("OLED I2C pins preserved", "const int PIN_SDA    = 0" in fw and "const int PIN_SCL    = 1" in fw)
check("TFT navigation HTTP handler defined once", len(re.findall(r"void\\s+hNavigasi\\s*\\(", fw)) == 1)
check("TFT navigation HTTP route registered once", fw.count('server.on("/api/nav", HTTP_POST, hNavigasi);') == 1)
check("TFT navigation external handoff state", 'tftTextCenter("GOOGLE MAPS"' in fw and 'state == "stopped" || state == "external"' in fw)

check("external Google Maps ACTION_VIEW", "Intent.ACTION_VIEW" in main)
check("Google Maps navigation URI", "google.navigation:q=" in main)
check("Google Maps app package explicit", 'setPackage("com.google.android.apps.maps")' in main)
check("Google Maps browser URL fallback", "https://www.google.com/maps/dir/?api=1&destination=" in main)
check("external navigation explicitly disclaims TFT turn feed", "tidak disalin otomatis ke TFT" in main)
check("robot local API retained", '"/api/nav"' in main and '"/api/main"' in main and '"/api/aksi"' in main)

check("no Navigation SDK dependency", "com.google.android.libraries.navigation" not in gradle)
check("no Google navigation service import", "com.google.android.libraries.navigation" not in main)
check("no API key configuration in workflow", "MOCHI_MAPS_API_KEY" not in workflow)
check("original sketch archive retained", (ROOT / "original-v1.0/mochi_robot/mochi_robot.ino").exists())

print(f"STATIC CHECKS PASSED: {len(checks)}")
for item in checks:
    print(" -", item)
print("NOTE: Static checks are not Android compilation or physical hardware testing.")
