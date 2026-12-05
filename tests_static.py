from pathlib import Path
import re, xml.etree.ElementTree as ET

ROOT = Path(__file__).parent
fw = (ROOT / 'firmware' / 'MochiRobot_v2.ino').read_text()
main = (ROOT / 'android/app/src/main/java/com/mochi/robot/MainActivity.java').read_text()
svc = (ROOT / 'android/app/src/main/java/com/mochi/robot/NavInfoReceivingService.java').read_text()
manifest = ROOT / 'android/app/src/main/AndroidManifest.xml'

def strip_comments_and_strings(src: str) -> str:
    # Basic lexer for brace-balance check; retains newlines, blanks comments/string literals.
    out=[]; i=0; state='code'
    while i < len(src):
        c=src[i]; n=src[i+1] if i+1 < len(src) else ''
        if state=='code':
            if c=='/' and n=='/': state='line'; out.extend('  '); i+=2; continue
            if c=='/' and n=='*': state='block'; out.extend('  '); i+=2; continue
            if c=='"': state='str'; out.append(' '); i+=1; continue
            if c=="'": state='char'; out.append(' '); i+=1; continue
            out.append(c); i+=1
        elif state=='line':
            if c=='\n': state='code'; out.append('\n')
            else: out.append(' ')
            i+=1
        elif state=='block':
            if c=='*' and n=='/': state='code'; out.extend('  '); i+=2
            else: out.append('\n' if c=='\n' else ' '); i+=1
        elif state in ('str','char'):
            end='"' if state=='str' else "'"
            if c=='\\': out.extend('  '); i+=2
            elif c==end: state='code'; out.append(' '); i+=1
            else: out.append('\n' if c=='\n' else ' '); i+=1
    return ''.join(out)

def balanced(src, label):
    # The firmware embeds its HTML control page in a C++ raw string literal.
    src = re.sub(r'R"rawliteral\(.*?\)rawliteral"', '""', src, flags=re.S)
    clean=strip_comments_and_strings(src)
    for op,cl in [('{','}'),('(',')'),('[',']')]:
        depth=0
        for idx,ch in enumerate(clean):
            if ch==op: depth+=1
            elif ch==cl:
                depth-=1
                if depth<0: raise AssertionError(f'{label}: extra {cl} at {idx}')
        if depth: raise AssertionError(f'{label}: unbalanced {op}{cl}, depth {depth}')

checks=[]
def check(name, condition):
    if not condition: raise AssertionError(name)
    checks.append(name)

balanced(fw,'firmware'); check('firmware delimiters balanced', True)
balanced(main,'MainActivity'); check('MainActivity delimiters balanced', True)
balanced(svc,'NavInfoReceivingService'); check('NavInfoReceivingService delimiters balanced', True)
ET.parse(manifest); check('AndroidManifest XML parses', True)
check('TFT driver included', '#include <Adafruit_ST7735.h>' in fw)
check('ST7735 mini 160x80 initialization', 'tft.initR(INITR_MINI160x80)' in fw)
check('landscape rotation', 'tft.setRotation(1)' in fw)
check('OLED I2C pins preserved', 'const int PIN_SDA    = 0' in fw and 'const int PIN_SCL    = 1' in fw)
check('TFT HTTP handler defined once', len(re.findall(r'void\s+hNavigasi\s*\(', fw)) == 1)
check('TFT HTTP route registered once', fw.count('server.on("/api/nav", HTTP_POST, hNavigasi);') == 1)
check('TFT navigation roundabout render', '"roundabout"' in fw)
check('Android Navigation SDK 8.1.0 dependency', "com.google.android.libraries.navigation:navigation:8.1.0" in (ROOT/'android/app/build.gradle').read_text())
check('NavigationFragment used', 'NavigationFragment.newInstance()' in main)
check('TBT feed service registration', 'registerServiceForNavUpdates' in main and 'MSG_NAV_INFO' in svc)
check('SDK nav fields used', all(x in svc for x in ['getDistanceToCurrentStepMeters','getFullInstructionText','getFullRoadName']))
check('Robot API receives nav data', '"/api/nav"' in svc)
check('Map API key placeholder configured', 'MOCHI_MAPS_API_KEY' in (ROOT/'android/app/build.gradle').read_text())
check('Original sketch backup included', (ROOT/'original-v1.0/uploads/mochi_robot_uploaded.ino').exists())
print('STATIC CHECKS PASSED:', len(checks))
for c in checks: print(' -',c)
print('NOTE: These are static checks only; they are not Arduino or Android compilation.')