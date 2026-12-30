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
    adb shell input swipe 300 $(at 500) 300 $(at 815) 400; sleep 2; adb shell input swipe 300 $(at 300) 600 $(at 200) 400; sleep 2; pic moved; adb shell input swipe 300 $(at 815) 300 $(at 500) 400; sleep 2; pic movedup; adb shell input swipe 900 $(at 700) 200 $(at 700) 300; sleep 2; gone "swiped aside"; pic aside
  fi
done
# what the emulator itself was doing, should it go away (adb then waits for it for ever: ended from here)
(adb logcat -v time > run.log 2>/dev/null) &
(n=0; while [ ! -f fine ]; do
  echo "HOST $(date +%T) $(ps -eo rss,pcpu,comm --sort=-rss | grep -i qemu | head -1 | tr -s ' ') free $(free -m | awk '/Mem:/{print $7}') app $(timeout 4 adb shell "ps -A -o PID,RSS,%CPU,NAME | grep $P" | tr -s ' ' | tr '\r\n' '  ')" >> host.log
  if [ "$(timeout 5 adb get-state 2>/dev/null | tr -d '\r')" = device ]; then n=0; else n=$((n+1)); fi
  if [ $n -ge 3 ]; then echo "PAGE: THE EMULATOR WENT AWAY"; tail -40 host.log; sudo dmesg | tail -12 | cut -c1-200; grep -vE "PIC|ifi|Netsim" run.log | tail -90 | cut -c1-230; pkill -f start-page.sh; exit; fi
  sleep 3; done) & 
want settingscat 0
adb shell am force-stop $P; want apppreset dark_lava; fresh; gone "lava start page"; pic lava; adb shell dumpsys gfxinfo $P reset > /dev/null; sleep 15; echo "IDLE $(adb shell dumpsys gfxinfo $P | grep -E 'Total frames' | tr -d '\r')";  gone "lava start page, later"; tapdesc Settings; tapon "App colours, Sizes"; sleep 3; gone "lava design page"; pic design; tapon "Map view"; sleep 2
adb shell input keyevent 4; sleep 2; tapon "Navigation"; sleep 2; tapon "HUD"; sleep 3; gone "hud page"; pic lavahud; adb shell input swipe 60 1800 60 700 500; sleep 3; pic lavahud2
adb shell am force-stop $P; want settingscat 27; fresh; adb shell input swipe 300 $(at 815) 300 $(at 500) 400; sleep 2; tapon "Show me how"; sleep 2; gone "setup page"; pic setup; tapon "Backup"; sleep 2; pic backup; adb shell input swipe 60 1800 60 700 500; sleep 2; pic backup2
adb shell am force-stop $P; fresh; tapdesc Settings; tapon "System"; tapon "Setup"; sleep 1
tapon "Show me how"; sleep 2; gone "guide"; pic guide; tapon "Next"; pic guide2; tapon "Next"; pic guide3; gone "guide, last step"
adb shell input keyevent 3; sleep 6; gone "put away"; adb shell cmd package resolve-activity --brief -c android.intent.category.LAUNCHER $P
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 > /dev/null 2>&1; sleep 14; gone "opened from its icon"; pic again
adb shell am force-stop $P; want forknews 0; fresh; gone "news"; pic news
touch fine; echo "PAGE FINE"
