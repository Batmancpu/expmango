#!/usr/bin/env bash
set -euo pipefail
adb install -r demo/build/outputs/apk/debug/demo-debug.apk
adb shell am force-stop io.github.batmancpu.mangoglass.lab
adb shell am start -W -n io.github.batmancpu.mangoglass.lab/.VideoLabActivity
for i in $(seq 1 20); do
  adb shell uiautomator dump /sdcard/video-tree.xml >/dev/null 2>&1 || true
  adb pull /sdcard/video-tree.xml /tmp/video-tree.xml >/dev/null 2>&1 || true
  if [[ -f /tmp/video-tree.xml ]] && grep -qi 'Pause texture' /tmp/video-tree.xml; then break; fi
  sleep 1
done
read -r px py dx dy w h < <(python3 - <<'PYCODE'
import xml.etree.ElementTree as ET,re
root=ET.parse('/tmp/video-tree.xml').getroot()
def bounds(t):
 n=next(n for n in root.iter('node') if (n.get('text') or '').casefold()==t.casefold())
 return list(map(int,re.findall(r'\d+',n.attrib['bounds'])))
a,b,c,d=bounds('Pause texture')
e,f,g,h=bounds('Direct video')
r=list(map(int,re.findall(r'\d+',root.find('node').attrib['bounds'])))
print((a+c)//2,(b+d)//2,(e+g)//2,(f+h)//2,r[2],r[3])
PYCODE
)
adb exec-out screencap -p > lab-video-rest.png
test -s lab-video-rest.png
adb shell input tap "$px" "$py"
sleep 1
adb exec-out screencap -p > lab-video-paused.png
adb shell input swipe "$((w*30/100))" "$((h*45/100))" "$((w*70/100))" "$((h*45/100))" 3000 &
pid=$!
sleep 1
adb exec-out screencap -p > lab-video-drag.png
wait "$pid"
adb shell input tap "$dx" "$dy"
sleep 1
adb exec-out screencap -p > lab-video-direct.png
