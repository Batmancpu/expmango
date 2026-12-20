#!/usr/bin/env bash
set -euo pipefail
adb install -r demo/build/outputs/apk/debug/demo-debug.apk
adb shell am start -W -n io.github.batmancpu.mangoglass.lab/.LabActivity
sleep 3
adb exec-out screencap -p > lab-rest.png
size=$(adb shell wm size | tail -1 | grep -oE '[0-9]+x[0-9]+' | tr -d '\r')
width=${size%x*}
height=${size#*x}
x=$((width / 2))
y=$((height * 45 / 100))
adb shell rm -f /sdcard/mango-gesture.mp4
adb shell screenrecord --time-limit 8 /sdcard/mango-gesture.mp4 &
recorder=$!
sleep 2
adb shell input swipe "$x" "$y" "$((x + width / 8))" "$((y + height / 10))" 1600
wait "$recorder" || echo "screenrecord exited nonzero; validating captured file"
bash scripts/pull-recording.sh /sdcard/mango-gesture.mp4 lab-gesture.mp4
test -s lab-rest.png
test -s lab-gesture.mp4
