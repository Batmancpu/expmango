#!/usr/bin/env bash
set -euo pipefail
adb install -r demo/build/outputs/apk/debug/demo-debug.apk
adb shell am start -W -n io.github.batmancpu.mangoglass.lab/.ControlLabActivity
for i in $(seq 1 15); do
  adb shell uiautomator dump /sdcard/control-tree.xml >/dev/null 2>&1 || true
  adb pull /sdcard/control-tree.xml /tmp/control-tree.xml >/dev/null 2>&1 || true
  if [[ -f /tmp/control-tree.xml ]] && grep -q 'Open sheet' /tmp/control-tree.xml; then break; fi
  sleep 1
done
read -r x y < <(python3 - <<'PY'
import xml.etree.ElementTree as ET,re
n=next(n for n in ET.parse('/tmp/control-tree.xml').iter('node') if n.get('text')=='Open sheet')
x,y,r,b=map(int,re.findall(r'\d+',n.attrib['bounds']))
print((x+r)//2,(y+b)//2)
PY
)
adb exec-out screencap -p > lab-controls-rest.png
adb shell rm -f /sdcard/mango-controls.mp4
adb shell screenrecord --time-limit 7 /sdcard/mango-controls.mp4 &
pid=$!
sleep 1
adb shell input tap "$x" "$y"
ready=false
for i in $(seq 1 15); do
  adb shell uiautomator dump /sdcard/control-tree.xml >/dev/null 2>&1 || true
  adb pull /sdcard/control-tree.xml /tmp/control-tree.xml >/dev/null 2>&1 || true
  if grep -q 'Sheet content' /tmp/control-tree.xml; then ready=true; break; fi
  sleep 1
done
[[ "$ready" == true ]] || { echo 'Control sheet did not open' >&2; exit 1; }
adb exec-out screencap -p > lab-controls-sheet.png
adb shell input keyevent KEYCODE_BACK
wait "$pid" || echo "screenrecord exited nonzero; validating captured file"
bash scripts/pull-recording.sh /sdcard/mango-controls.mp4 lab-controls.mp4
test -s lab-controls.mp4
