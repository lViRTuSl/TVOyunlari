#!/bin/bash
# Menüleri tek tek açar; sanal cihazı kapatan adımı bulmak için.
O=/tmp/o/tv; mkdir -p $O; P=com.virtus.tombala
adb install -r /tmp/apk/app-release.apk; adb logcat -c
k(){ for c in "$@"; do timeout 20 adb shell input keyevent $c; sleep 0.6; done; }
s(){ timeout 40 adb exec-out screencap -p > $O/$1.png; echo "$1 $(adb get-state 2>&1) $(ps -eo rss=,comm= | grep qemu | tr '\n' ' ')" | tee -a $O/log.txt; }
adb shell am start -W -n $P/.MainActivity; sleep 4; s 1acilis
k DPAD_DOWN; s 2asagi; k DPAD_LEFT DPAD_LEFT; s 3sol; k DPAD_CENTER; sleep 2; s 4istatistik; k BACK; sleep 2; s 5geri
k DPAD_DOWN DPAD_RIGHT DPAD_RIGHT; s 6sag; k DPAD_CENTER; sleep 2; s 7ayarlar; k BACK; sleep 2; s 8geri
k DPAD_DOWN DPAD_LEFT DPAD_LEFT DPAD_RIGHT; s 9orta; k DPAD_CENTER; sleep 3; s a_temalar; sleep 5; s b_temalar2; k DPAD_RIGHT; sleep 3; s c_noel; k DPAD_CENTER; sleep 3; s d_noel_secili; k BACK; sleep 4; s e_noel_acilis
adb logcat -d | grep -iE "FATAL|signal|OpenGLRenderer|skia|$P" | tail -40 >> $O/log.txt
true
