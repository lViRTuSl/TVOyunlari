#!/bin/bash
# Yayın APK'sını Android TV öykünücüsünde yalnız kumanda tuşlarıyla baştan sona oynatır.
O=/tmp/o; mkdir -p $O/tv; n=0
k(){ for c in "$@"; do adb shell input keyevent $c; sleep 0.35; done; }
s(){ adb get-state >/dev/null 2>&1 || { free -m > $O/tv/bellek.txt; adb devices >> $O/tv/bellek.txt; exit 0; }; n=$((n+1)); adb exec-out screencap -p > $O/tv/$(printf %02d $n)_$1.png; }
P=com.virtus.tombala
adb install -r "$1"; adb logcat -c
adb shell am start -W -n $P/.MainActivity | tee $O/tv/log.txt; sleep 4; s secim
k DPAD_LEFT DPAD_CENTER; sleep 2; s acilis
k DPAD_DOWN DPAD_CENTER; sleep 2; s gorunum
k DPAD_RIGHT DPAD_CENTER; sleep 1; s yilbasi_secili; k DPAD_DOWN DPAD_DOWN DPAD_DOWN; s tamam_odak; k DPAD_CENTER; sleep 3; s acilis_yilbasi
k DPAD_CENTER; sleep 1; k DPAD_CENTER; sleep 1
for i in Ayse Mehmet Zeynep Can Elif Kerem Defne; do adb shell input text $i; sleep 0.3; k ENTER; sleep 0.6; done
adb shell input text Dede; k BACK; sleep 1; s kadro
k DPAD_UP DPAD_UP; k DPAD_UP; s mod_odak; k DPAD_CENTER; sleep 1; s bingo_kadro; k DPAD_CENTER; sleep 1
k DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_RIGHT DPAD_RIGHT DPAD_RIGHT; s basla_odak; k DPAD_CENTER; sleep 5; s oyun
k DPAD_RIGHT DPAD_CENTER DPAD_CENTER DPAD_CENTER DPAD_CENTER DPAD_CENTER; s hiz; k DPAD_LEFT DPAD_CENTER
for i in $(seq 1 24); do sleep 7; s sure$i; done
k DPAD_CENTER; sleep 3; s son1; k DPAD_CENTER; sleep 3; s son2
k BACK; sleep 1; k BACK; sleep 2; s son3
adb get-state >/dev/null 2>&1 || exit 0
adb shell dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:|percentile" | head -8 >> $O/tv/log.txt
adb shell dumpsys meminfo $P | grep -E "TOTAL PSS" >> $O/tv/log.txt
adb logcat -d | grep -E "FATAL|AndroidRuntime|ANR in" | head -40 >> $O/tv/log.txt
true
