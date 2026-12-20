#!/usr/bin/env bash
set -euo pipefail
adb install -r demo/build/outputs/apk/debug/demo-debug.apk
adb shell am start -W -n io.github.batmancpu.mangoglass.lab/.MenuLabActivity
sleep 3
adb exec-out screencap -p > lab-menu-rest.png
adb shell uiautomator dump /sdcard/mango-menu-tree.xml >/dev/null
adb pull /sdcard/mango-menu-tree.xml lab-menu-tree.xml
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
adb shell screenrecord --time-limit 9 /sdcard/mango-menu.mp4 &
recorder=$!
sleep 2
adb shell input tap "$menu_x" "$menu_y"
sleep 1
adb shell input swipe "$((w*75/100))" "$((h*60/100))" "$((w*75/100))" "$((h*35/100))" 700
sleep 1
adb shell input keyevent KEYCODE_BACK
wait "$recorder"
adb pull /sdcard/mango-menu.mp4 lab-menu.mp4
test -s lab-menu.mp4
