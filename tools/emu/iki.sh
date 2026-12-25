#!/bin/bash
# İki oyunu art arda dener: iki.sh <apk>
[ $(adb shell getprop ro.build.version.sdk | tr -d '\r') -lt 26 ] && export YAVAS=16000
# Yayındaki sürümde bir oyun kurulur, yenisi üstüne yüklenir: kayıt durmalı
if [ -f /tmp/apk/onceki.apk ]; then
  adb install /tmp/apk/onceki.apk; adb shell am start -W -n com.virtus.tombala/.MainActivity; sleep 12; for c in DPAD_RIGHT DPAD_CENTER; do adb shell input keyevent $c; sleep 2; done; sleep 10; adb shell input keyevent DPAD_CENTER; sleep 4; adb shell input keyevent DPAD_CENTER; sleep 6; adb exec-out screencap -p > /tmp/o/o1-onceki.png; [ -n "$EKRAN" ] && { mkdir -p /tmp/kk /tmp/o/4k; adb emu screenrecord screenshot /tmp/kk; mv /tmp/kk/* /tmp/o/4k/o1-onceki.png; }; adb shell am force-stop com.virtus.tombala; export ONCEKI=1
fi
timeout ${SURE:-330} node tools/poly/emul.mjs /tmp/o "$1"
adb get-state >/dev/null 2>&1 || exit 0
yer(){ adb root >/dev/null 2>&1; sleep 3; D=$(adb shell pm path com.virtus.tombala | tr -d '\r' | sed 's/package://; s#/base.apk##' | head -1); echo "$1: kurulu $(adb shell du -sk $D 2>/dev/null | cut -f1 | tr -d '\r') KB; $(adb shell 'du -sk /data/app/com.virtus.tombala* /data/app/*/com.virtus.tombala* /data/data/com.virtus.tombala /data/dalvik-cache/*/*virtus* /data/user_de/0/com.virtus.tombala 2>/dev/null; ls -l /data/data/com.virtus.tombala/files/multipoly' | tr -d '\r' | tr '\n' ';')"; }
yer "MultiPoly sonrası" > /tmp/o/yer.txt 2>&1
adb shell am force-stop com.virtus.tombala
adb logcat -d | grep -a "Goruntu" | tail -12 > /tmp/o/goruntu.txt
timeout ${SURE2:-560} bash tools/emu/tombala.sh
yer "Tombala sonrası" >> /tmp/o/yer.txt 2>&1
# Eski Android kendi güncellemesini indirebiliyor mu?
if [ $(adb shell getprop ro.build.version.sdk | tr -d '\r') -lt 25 ] && [ -f /tmp/apk/eski.apk ]; then
  adb uninstall com.virtus.tombala; adb install /tmp/apk/eski.apk; adb logcat -c; adb shell am start -n com.virtus.tombala/.MainActivity; sleep 25; adb exec-out screencap -p > /tmp/o/g1-soru.png; adb shell input keyevent DPAD_CENTER; sleep 40; adb exec-out screencap -p > /tmp/o/g2-indi.png
  adb shell 'ls -lR /data/data/com.virtus.tombala/cache/guncelleme /sdcard/Android/data/com.virtus.tombala/cache/guncelleme /storage/emulated/0/Android/data/com.virtus.tombala 2>/dev/null' > /tmp/o/guncelleme.txt; adb shell dumpsys activity activities 2>/dev/null | grep -i "mFocusedActivity\|mResumedActivity" >> /tmp/o/guncelleme.txt
fi
adb logcat -d | grep -a "Goruntu" | tail -12 >> /tmp/o/goruntu.txt
# Ekrandayken çöken uygulama sonraki açılışta bir basamak inmeli (Android 11 ve sonrası nedeni söyler)
if [ -n "$EKRAN" ]; then
  adb root >/dev/null 2>&1; sleep 3; adb shell am force-stop com.virtus.tombala; adb logcat -c; adb shell am start -W -n com.virtus.tombala/.MainActivity; sleep 15
  # Yazı penceresi: MultiPoly > yeni oyun kurulumunda oyunun adı
  for c in DPAD_RIGHT DPAD_CENTER; do adb shell input keyevent $c; sleep 2; done; sleep 14; for c in DPAD_UP DPAD_UP DPAD_UP DPAD_UP; do adb shell input keyevent $c; sleep 1; done; adb exec-out screencap -p > /tmp/o/y0-liste.png; for i in 1 2 3 4 5 6 7 8; do adb shell input keyevent DPAD_DOWN; sleep 1; done; adb shell input keyevent DPAD_CENTER; sleep 4
  for i in $(seq 1 14); do adb shell input keyevent DPAD_UP; sleep 1; done; adb exec-out screencap -p > /tmp/o/y1-kurulum.png
  for i in 1 2 3 4 5 6; do adb shell input keyevent DPAD_CENTER; sleep 3; adb shell dumpsys window windows | grep -q "mCurrentFocus.*PolyActivity" ; adb shell dumpsys input_method | grep -q "mInputShown=true" && break; adb shell input keyevent DPAD_DOWN; sleep 1; done; adb exec-out screencap -p > /tmp/o/y2-klavye.png
  adb shell input text Deneme; sleep 2; adb shell input keyevent ENTER; sleep 4; adb exec-out screencap -p > /tmp/o/y3-yazildi.png
  adb shell kill -SEGV $(adb shell pidof com.virtus.tombala | tr -d '\r'); sleep 6; adb shell am start -W -n com.virtus.tombala/.MainActivity; sleep 15; adb exec-out screencap -p > /tmp/o/y4-cokme-sonrasi.png; adb logcat -d | grep -a "Goruntu" | tail -9 >> /tmp/o/goruntu.txt
fi
