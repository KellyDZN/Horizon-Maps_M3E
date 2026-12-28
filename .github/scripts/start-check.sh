#!/bin/bash
# Run on an emulator by build-fork.yml: does Android accept all of the app's code, and does the app start?
# usage: start-check.sh <apk>
set -u
P=com.headunit.nav.m3e
adb uninstall $P > /dev/null 2>&1
adb install -r "$1" || exit 1
adb logcat -c
# (goes through every class; one it won't run is named in the log)
adb shell cmd package compile -m verify -f $P
sleep 3
adb logcat -d | grep -iE "Verifier rejected|Verification error|hard failure|failed to verify" | grep -i headunit | cut -c1-600 | sort -u | head -20 > rejected.txt
if [ -s rejected.txt ]; then echo "REJECTED"; cat rejected.txt; exit 1; fi
adb logcat -c
adb shell am start -W -n $P/com.headunit.launcher.MainActivity
sleep 25
adb logcat -d | grep -E "FATAL EXCEPTION|VerifyError|crashed while starting|Process: $P" | head -20 > crash.txt
adb logcat -d -s AndroidRuntime:E | tail -40
if [ -s crash.txt ]; then echo "CRASHED"; cat crash.txt; exit 1; fi
adb shell pidof $P || { echo "NOT RUNNING"; exit 1; }
echo "STARTS FINE"
