#!/usr/bin/env bash
set -euo pipefail
adb install -r demo/build/outputs/apk/debug/demo-debug.apk
adb shell am start -W -n io.github.batmancpu.mangoglass.lab/.RailLabActivity
node_center() {
    local label=$1
    for attempt in $(seq 1 12); do
        adb shell uiautomator dump /sdcard/mango-rail-tree.xml >/dev/null 2>&1 || true
        adb pull /sdcard/mango-rail-tree.xml lab-rail-tree.xml >/dev/null 2>&1 || true
        if [[ -f lab-rail-tree.xml ]]; then
            local result
            result=$(python3 - "$label" <<'PY'
import re,sys,xml.etree.ElementTree as ET
try:
    root=ET.parse('lab-rail-tree.xml').getroot()
    n=next(n for n in root.iter('node') if sys.argv[1] in (n.get('text'),n.get('content-desc')))
    x,y,r,b=map(int,re.findall(r'\d+',n.attrib['bounds']))
    if r<=x or b<=y: raise ValueError()
    print((x+r)//2,(y+b)//2)
except (ValueError,StopIteration,ET.ParseError): pass
PY
)
            if [[ -n "$result" ]]; then echo "$result"; return 0; fi
        fi
        sleep 1
    done
    echo "Missing rail node: $label" >&2; return 1
}
read -r x y < <(node_center 'Toggle collapse')
adb exec-out screencap -p > lab-rail-rest.png
adb shell rm -f /sdcard/mango-rail.mp4
adb shell screenrecord --time-limit 12 /sdcard/mango-rail.mp4 &
recorder=$!
sleep 1
adb shell input tap "$x" "$y"
sleep 1
adb exec-out screencap -p > lab-rail-compact.png
adb shell input tap "$x" "$y"
sleep 1
read -r sx sy < <(node_center 'Open search')
adb shell input tap "$sx" "$sy"
sleep 2
adb shell input text 'synthetic'
adb exec-out screencap -p > lab-rail-search.png
adb shell input keyevent KEYCODE_BACK
wait "$recorder" || echo "screenrecord exited nonzero; validating captured file"
bash scripts/pull-recording.sh /sdcard/mango-rail.mp4 lab-rail.mp4
test -s lab-rail.mp4
