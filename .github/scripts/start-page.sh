#!/bin/bash
# Run on an emulator by build-fork.yml after start-check.sh: opens the home screen past the setup, moves its parts about and looks for
# crashes. Small pictures of it go into the log (lines starting with PIC), to be looked at from there.
set -u
P=com.headunit.nav.m3e
F=/data/data/$P/shared_prefs/drive_launcher.xml
adb root > /dev/null 2>&1; sleep 4; adb wait-for-device
adb shell id | grep -q "uid=0" || { echo "PAGE SKIPPED: no root"; exit 0; }
adb shell wm size 1080x2400; adb shell wm density 420
adb shell pm grant $P android.permission.ACCESS_FINE_LOCATION 2>/dev/null; adb shell pm grant $P android.permission.ACCESS_COARSE_LOCATION 2>/dev/null
adb shell pm grant $P android.permission.POST_NOTIFICATIONS 2>/dev/null; adb shell pm grant $P android.permission.RECORD_AUDIO 2>/dev/null
adb shell settings put secure location_mode 3
adb emu geo fix 8.6 48.5 > /dev/null 2>&1
python3 -m pip install -q pillow > /dev/null 2>&1

want() { # key value
  adb shell "cat $F" > prefs.xml
  python3 - "$1" "$2" <<'PY'
import sys, re, html
k, v = sys.argv[1:]
s = open('prefs.xml').read()
s = re.sub(r'\s*<string name="%s">.*?</string>' % re.escape(k), '', s, flags=re.S)
s = re.sub(r'\s*<string name="%s" ?/>' % re.escape(k), '', s)
open('prefs.xml', 'w').write(s.replace('</map>', '    <string name="%s">%s</string>\n</map>' % (k, html.escape(v))))
PY
  adb push prefs.xml /data/local/tmp/p.xml > /dev/null; adb shell "cat /data/local/tmp/p.xml > $F"
}
pic() {
  adb exec-out screencap -p > s.png
  python3 -c "
from PIL import Image; import base64
im=Image.open('s.png').convert('RGB'); im=im.resize((400,int(im.height*400/im.width))); im.save('s.jpg',quality=60)
b=base64.b64encode(open('s.jpg','rb').read()).decode()
for i in range(0,len(b),3000): print('PIC $1 %03d '%(i//3000)+b[i:i+3000])"
}
tapon() { # text
  adb shell uiautomator dump /sdcard/d.xml > /dev/null 2>&1; adb shell cat /sdcard/d.xml > d.xml
  at=$(python3 -c "
import re,sys
m=re.search(r'text=\"$1\"[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"',open('d.xml').read())
print((int(m[1])+int(m[3]))//2,(int(m[2])+int(m[4]))//2) if m else None")
  [ -n "$at" ] && [ "$at" != None ] && adb shell input tap $at && sleep 2
}
tapdesc() { # content description
  adb shell uiautomator dump /sdcard/d.xml > /dev/null 2>&1; adb shell cat /sdcard/d.xml > d.xml
  at=$(python3 -c "
import re
m=re.search(r'content-desc=\"$1\"[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"',open('d.xml').read())
print((int(m[1])+int(m[3]))//2,(int(m[2])+int(m[4]))//2) if m else None")
  echo "desc $1: $at"; [ -n "$at" ] && [ "$at" != None ] && adb shell input tap $at && sleep 2
}
fresh() { adb shell am start -W -n $P/com.headunit.launcher.MainActivity > /dev/null; sleep 14; tapon Later; tapon Done; tapon Close; }
gone() { adb logcat -d | grep -E "FATAL EXCEPTION|VerifyError|Process: $P" | head -5 > crash.txt; if [ -s crash.txt ]; then echo "PAGE CRASHED ($1)"; adb logcat -d -s AndroidRuntime:E | tail -60; exit 1; fi; adb shell pidof $P > /dev/null || { echo "PAGE NOT RUNNING ($1)"; exit 1; }; }

adb shell am force-stop $P
want setupdone true; want forknews 9999; want mbprompt false
want place_home '{"n":"Home","s":"","la":48.51,"lo":8.61}'
want place_work '{"n":"Work","s":"","la":48.55,"lo":8.65}'
want places_recent '[{"n":"Freudenstadt","s":"Marktplatz","la":48.46,"lo":8.41},{"n":"Nagold","s":"Bahnhof","la":48.55,"lo":8.72},{"n":"Horb am Neckar","s":"","la":48.44,"lo":8.69}]'
want places_contacts '[{"id":1,"l":"Anna","n":"A","s":"","la":48.6,"lo":8.6,"c":0},{"id":2,"l":"Ben","n":"B","s":"","la":48.3,"lo":8.6,"c":1}]'
# a few drives of the last days
U=$(adb shell stat -c %u /data/data/$P | tr -d '\r'); D=/data/data/$P/files/drives; adb shell mkdir -p $D
for n in 0 1 2 4; do
  id=$(( ($(date +%s) - n * 86400 - 3600) * 1000 ))
  echo "{\"from\":\"Nagold\",\"to\":\"Freudenstadt\",\"saved\":false,\"m\":$((24000 + n * 9000)),\"s\":$((1700 + n * 500)),\"avg\":14.2,\"net\":-120,\"road\":[0,0,0.3,0.4,0.6,0.5,1,1],\"pace\":[0,20,-20,0]}" > d.json
  adb push d.json /data/local/tmp/d.json > /dev/null; adb shell "cat /data/local/tmp/d.json > $D/$id.json; chmod 600 $D/$id.json"
done
adb shell chown -R $U:$U $D; adb shell restorecon -R $D
adb logcat -c
for look in a1; do
  adb shell am force-stop $P; want startlook $look; fresh; gone "$look"; pic $look
  H=$(python3 -c "from PIL import Image; print(Image.open('s.png').height)"); at() { echo $((H * $1 / 1000)); }
  if [ $look = a1 ]; then
    adb shell dumpsys gfxinfo $P reset > /dev/null; sleep 6; echo "IDLE $(adb shell dumpsys gfxinfo $P | grep -E 'Total frames|50th percentile|90th percentile' | tr -d '\r' | tr '\n' ' ')"
    adb shell input swipe 300 $(at 815) 300 $(at 500) 400; sleep 2; gone "pulled up"; pic up
  fi
done
adb shell am force-stop $P; want settingscat 0; fresh; tapdesc Settings; sleep 2; gone "settings"; pic settings
tapon "Colours, Font, Places, Zoom"; sleep 4; gone "map page"; pic mapcolours; adb shell input keyevent 4; sleep 2
tapon "Avoid, Country roads, Suggestions"; sleep 2; gone "avoid page"; tapon "Tolls"; tapon "In some countries"; sleep 1; pic avoid
tapon "Country roads"; sleep 2; gone "country page"; tapon "Scenic country roads"; sleep 1; pic scenic; tapon "Suggestions"; sleep 2; gone "suggest page"; pic suggest
adb shell input keyevent 4; sleep 2; tapon "Navigation"; sleep 2; gone "turn card page"; pic turncard; adb shell input swipe 350 1700 40 1700 250; sleep 3; gone "swiped"; pic swiped; tapon "HUD"; sleep 3; gone "hud page"; adb shell input swipe 200 1800 200 900 300; sleep 3; gone "round displays"; pic hud; adb shell input swipe 200 1800 200 700 300; sleep 3; gone "hud lower"; adb shell input swipe 200 1500 200 700 600; sleep 2; pic round
adb shell uiautomator dump /sdcard/d.xml > /dev/null 2>&1; adb shell cat /sdcard/d.xml > d.xml
y=$(python3 -c "
import re
m=re.search(r'text=\"Hold a round display[^>]*bounds=\"\[\d+,\d+\]\[\d+,(\d+)\]\"',open('d.xml').read()); print(int(m[1])+470 if m else '')")
echo "ROUND $y"; [ -n "$y" ] && adb shell input draganddrop 226 $y 850 $y 1500 && sleep 2 && gone "dragged" && pic dragged
adb shell input swipe 200 1700 200 500 500; sleep 2; pic hudlow; for n in 1 2 3 4 5 6 7 8 9; do adb shell input swipe 200 1700 200 700 300; sleep 1; done; sleep 2; gone "hud end"; pic hudend; tapon "While driving"; sleep 2; gone "driving page"
adb shell input keyevent 4; sleep 2; tapon "Alerts, Sound &amp; voice"; sleep 2; gone "warnings page"; pic warnings; tapon "Sound &amp; voice"; sleep 2; gone "voice page"; pic voice
adb shell input keyevent 4; sleep 2; tapon "Arrow &amp; route"; sleep 2; gone "arrow page"
echo "PAGE FINE"
