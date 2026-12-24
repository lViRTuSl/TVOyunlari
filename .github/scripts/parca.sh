#!/bin/bash
# Görsel parçaları tek tek açar; hangisinin sorun çıkardığını bulmak için.
O=/tmp/o/tv; mkdir -p $O; shift
adb install -r /tmp/apk/app-debug.apk; adb logcat -c
for d in "$@"; do
  timeout 40 adb shell am start -S -W -n com.virtus.tombala/.MainActivity --es demo $d; sleep 8
  timeout 40 adb exec-out screencap -p > $O/$d.png
  echo "$d $(adb get-state 2>&1) $(ps -C qemu-system-x86_64-headless,qemu-system-i386-headless -o rss= | tr '\n' ' ')" | tee -a $O/log.txt
done
adb shell dumpsys gfxinfo com.virtus.tombala | grep -E "Total frames|percentile" | head -5 >> $O/log.txt
adb logcat -d | grep -iE "FATAL|signal|OpenGLRenderer|skia" | tail -30 >> $O/log.txt
true
