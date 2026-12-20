#!/usr/bin/env bash
set -euo pipefail
adb install -r demo/build/outputs/apk/debug/demo-debug.apk
adb shell am start -W -n io.github.batmancpu.mangoglass.lab/.MenuLabActivity
sleep 3
# Wait for Compose's accessibility nodes, which can lag ActivityManager's launch result.
ready=false
for attempt in $(seq 1 12); do
    adb shell uiautomator dump /sdcard/mango-menu-tree.xml >/dev/null 2>&1 || true
    adb pull /sdcard/mango-menu-tree.xml lab-menu-tree.xml >/dev/null 2>&1 || true
    if [[ -f lab-menu-tree.xml ]] && grep -q 'Open menu' lab-menu-tree.xml; then
        ready=true
        break
    fi
    sleep 2
done
if [[ "$ready" != true ]]; then
    echo "Menu accessibility tree did not become ready" >&2
    exit 1
fi
adb exec-out screencap -p > lab-menu-rest.png
read -r menu_x menu_y < <(python3 - <<'PYCODE'
import re, xml.etree.ElementTree as ET
root = ET.parse("lab-menu-tree.xml").getroot()
node = next(n for n in root.iter("node") if n.get("content-desc") == "Open menu")
x1,y1,x2,y2 = map(int, re.findall(r"\d+", node.attrib["bounds"]))
print((x1+x2)//2, (y1+y2)//2)
PYCODE
)
size=$(adb shell wm size | tail -1 | grep -oE '[0-9]+x[0-9]+' | tr -d '\r')
w=${size%x*}
h=${size#*x}
adb shell rm -f /sdcard/mango-menu.mp4
adb shell screenrecord --time-limit 9 /sdcard/mango-menu.mp4 &
recorder=$!
sleep 2
adb shell input tap "$menu_x" "$menu_y"
sleep 1
adb shell input swipe "$((w*75/100))" "$((h*60/100))" "$((w*75/100))" "$((h*35/100))" 700
sleep 1
adb shell input keyevent KEYCODE_BACK
wait "$recorder" || echo "screenrecord exited nonzero; validating captured file"
bash scripts/pull-recording.sh /sdcard/mango-menu.mp4 lab-menu.mp4
test -s lab-menu.mp4
