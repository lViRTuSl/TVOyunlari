#!/bin/bash
# İki oyunu art arda dener: iki.sh <apk>
[ $(adb shell getprop ro.build.version.sdk | tr -d '\r') -lt 26 ] && export YAVAS=16000
timeout 330 node tools/poly/emul.mjs /tmp/o "$1"
adb get-state >/dev/null 2>&1 || exit 0
yer(){ adb root >/dev/null 2>&1; sleep 3; echo "$1: $(adb shell 'du -sk /data/app/com.virtus.tombala* /data/app/*/com.virtus.tombala* /data/data/com.virtus.tombala /data/dalvik-cache/*/*virtus* /data/user_de/0/com.virtus.tombala 2>/dev/null; ls -l /data/data/com.virtus.tombala/files/multipoly' | tr -d '\r' | tr '\n' ';')"; }
yer "MultiPoly sonrası" > /tmp/o/yer.txt 2>&1
adb shell am force-stop com.virtus.tombala
sed 's/seq 1 24/seq 1 12/; s/^adb install.*;/adb logcat -c;/; s/sleep 0.35/sleep 0.9/; s/sleep 0.[36]/sleep 1.5/g; s/sleep 1;/sleep 3;/g; s/sleep 2;/sleep 5;/g; s/sleep 4; s acilis/sleep 10; s acilis/' .github/scripts/tv.sh > /tmp/tv.sh; timeout 330 bash /tmp/tv.sh "$1"
yer "Tombala sonrası" >> /tmp/o/yer.txt 2>&1
