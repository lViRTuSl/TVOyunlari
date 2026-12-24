#!/bin/bash
# Deneme derlemesinin görsel parçalarını tek tek açar.
O=/tmp/o/tv; mkdir -p $O; shift
adb install -r /tmp/apk/app-debug.apk; adb logcat -c
for d in "$@"; do
  timeout 30 adb shell am start -S -W -n com.virtus.tombala/.MainActivity --es demo $d | grep Total; sleep 6
  t=$(date +%s); timeout 60 adb exec-out screencap -p > $O/$d.png; echo "PARCA $d $(adb get-state 2>&1) $(( $(date +%s) - t ))sn"
  timeout 10 adb shell top -b -n1 -m6 -q -o PID,%CPU,RES,NAME | sed 's/^/   /'
  timeout 10 adb logcat -d -t 400 | grep -iE "OpenGLRenderer|skia|gralloc|goldfish|lowmem|FATAL|$P" | tail -8 | cut -c1-200
  adb get-state >/dev/null 2>&1 || exit 0
done
true
