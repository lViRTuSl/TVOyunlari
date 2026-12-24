#!/bin/bash
# 1.1.0'ın üstüne kurar, sonra çekilişi kumandayla dener: tek basış, basılı tutma, 10 saniyede bir, elle.
O=/tmp/o/tv; mkdir -p $O; P=com.virtus.tombala; n=0
k(){ for c in "$@"; do adb shell input keyevent $c; sleep 0.5; done; }
s(){ adb get-state >/dev/null 2>&1 || exit 0; n=$((n+1)); adb exec-out screencap -p > $O/$(printf %02d $n)_$1.png; echo "$(adb shell date +%T.%N | cut -c1-10) $1" >> $O/log.txt; }
hold(){ adb shell input keyevent --longpress ENTER; sleep 1.5; }
adb install /tmp/apk/eski.apk; adb logcat -c
adb shell am start -W -n $P/.MainActivity > $O/log.txt; sleep 5
# Eski sürümde iki oyuncuyla otomatik oyun başlat, birkaç sayı çekilsin
k DPAD_CENTER; sleep 3; for i in 1 2; do k DPAD_CENTER; sleep 1; k DPAD_CENTER; sleep 1; done; s eski_soru
k DPAD_RIGHT DPAD_CENTER; sleep 1; k DPAD_RIGHT DPAD_CENTER; sleep 14; s eski_oyun
adb install -r /tmp/apk/app-release.apk >> $O/log.txt
adb shell am start -W -n $P/.MainActivity >> $O/log.txt; sleep 5; s yeni_acilis
k DPAD_CENTER; sleep 3; s devam; sleep 15; s kendiliginden_cekmedi
k DPAD_CENTER; sleep 8; s tek_basis; sleep 12; s hala_ayni
hold; s secenekler; k BACK; sleep 1; s geri; sleep 6; s basili_tutma_cekmedi
hold; k DPAD_CENTER; sleep 8; s oto1; sleep 10; s oto2; sleep 10; s oto3
k DPAD_CENTER; sleep 6; s durdu; hold; s secenekler2; k DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_CENTER; sleep 14; s elle
k DPAD_CENTER; sleep 7; s elle_tek
k DPAD_RIGHT; k DPAD_CENTER; sleep 1; s menu
adb logcat -d | grep -E "FATAL|AndroidRuntime" | head -20 >> $O/log.txt
true
