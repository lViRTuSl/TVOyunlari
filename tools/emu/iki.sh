#!/bin/bash
# İki oyunu art arda dener: iki.sh <apk>
[ $(adb shell getprop ro.build.version.sdk | tr -d '\r') -lt 26 ] && export YAVAS=16000
timeout 330 node tools/poly/emul.mjs /tmp/o "$1"
adb get-state >/dev/null 2>&1 || exit 0
yer(){ adb root >/dev/null 2>&1; sleep 3; D=$(adb shell pm path com.virtus.tombala | tr -d '\r' | sed 's/package://; s#/base.apk##' | head -1); echo "$1: kurulu $(adb shell du -sk $D 2>/dev/null | cut -f1 | tr -d '\r') KB; $(adb shell 'du -sk /data/app/com.virtus.tombala* /data/app/*/com.virtus.tombala* /data/data/com.virtus.tombala /data/dalvik-cache/*/*virtus* /data/user_de/0/com.virtus.tombala 2>/dev/null; ls -l /data/data/com.virtus.tombala/files/multipoly' | tr -d '\r' | tr '\n' ';')"; }
yer "MultiPoly sonrası" > /tmp/o/yer.txt 2>&1
adb shell am force-stop com.virtus.tombala
sed 's/seq 1 24/seq 1 12/; s/^adb install.*;/adb logcat -c;/; s/sleep 0.35/sleep 0.9/; s/sleep 0.[36]/sleep 1.5/g; s/sleep 1;/sleep 3;/g; s/sleep 2;/sleep 5;/g; s/sleep 4; s secim/sleep 10; s secim/' .github/scripts/tv.sh > /tmp/tv.sh; timeout 330 bash /tmp/tv.sh "$1"
yer "Tombala sonrası" >> /tmp/o/yer.txt 2>&1
# Eski Android kendi güncellemesini indirebiliyor mu?
if [ $(adb shell getprop ro.build.version.sdk | tr -d '\r') -lt 25 ] && [ -f /tmp/apk/eski.apk ]; then
  adb uninstall com.virtus.tombala; adb install /tmp/apk/eski.apk; adb logcat -c; adb shell am start -n com.virtus.tombala/.MainActivity; sleep 25; adb exec-out screencap -p > /tmp/o/g1-soru.png; adb shell input keyevent DPAD_CENTER; sleep 40; adb exec-out screencap -p > /tmp/o/g2-indi.png
  adb shell 'ls -lR /data/data/com.virtus.tombala/cache/guncelleme /sdcard/Android/data/com.virtus.tombala/cache/guncelleme /storage/emulated/0/Android/data/com.virtus.tombala 2>/dev/null' > /tmp/o/guncelleme.txt; adb shell dumpsys activity activities 2>/dev/null | grep -i "mFocusedActivity\|mResumedActivity" >> /tmp/o/guncelleme.txt
fi
