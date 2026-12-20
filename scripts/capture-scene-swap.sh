#!/usr/bin/env bash
set -euo pipefail
adb install -r demo/build/outputs/apk/debug/demo-debug.apk
adb shell am force-stop io.github.batmancpu.mangoglass.lab
adb shell am start -W -n io.github.batmancpu.mangoglass.lab/.ControlLabActivity
for i in $(seq 1 20); do
  adb shell uiautomator dump /sdcard/scene-tree.xml >/dev/null 2>&1 || true
  adb pull /sdcard/scene-tree.xml /tmp/scene-tree.xml >/dev/null 2>&1 || true
  if [[ -f /tmp/scene-tree.xml ]] && grep -q 'Swap artwork' /tmp/scene-tree.xml; then break; fi
  sleep 1
done
read -r sx sy vx vy vr < <(python3 - <<'PYCODE'
import xml.etree.ElementTree as ET,re
nodes=list(ET.parse('/tmp/scene-tree.xml').getroot().iter('node'))
def bounds(label):
 n=next(n for n in nodes if label in (n.get('text'),n.get('content-desc')))
 return list(map(int,re.findall(r'\d+',n.attrib['bounds'])))
x,y,r,b=bounds('Swap artwork')
a,c,d,e=bounds('Volume control')
print((x+r)//2,(y+b)//2,(a+d)//2,(c+e)//2,d-4)
PYCODE
)
adb exec-out screencap -p > lab-scene-before.png
adb shell input tap "$sx" "$sy"
adb shell input swipe "$vx" "$vy" "$vr" "$vy" 3500 &
pid=$!
sleep 0.5
adb exec-out screencap -p > lab-scene-held.png
sleep 1.4
adb exec-out screencap -p > lab-scene-replaced.png
wait "$pid"
adb exec-out screencap -p > lab-scene-released.png
