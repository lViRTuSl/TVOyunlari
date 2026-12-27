#!/bin/bash
# Sanal televizyonda gerçek uygulama: seçim ekranından scrubTV'ye girer, iki sahte telefon kısa bir oyunu bitirir. tv.sh <apk> <tr|en>
O=/tmp/o/$2; P=com.virtus.tombala; mkdir -p $O; [ "$2" = en ] && PORT=8840 || PORT=8830
key() { for k in "$@"; do adb shell input keyevent $k; sleep 1; done; }
snap() { adb exec-out screencap -p > $O/$1.png; }
adb install -r $1; adb logcat -c; adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 12
# İlk sıra 4 oyun: aşağı iki kez alt sıranın kartına iner
key 22 22; [ "$2" = en ] && key 22; key 20 20; snap 1-secim; key 23; sleep 14; snap 2-kurulum
adb forward tcp:$PORT tcp:$PORT; node tools/scrub/oyna.mjs $2 > $O/oyna.txt 2>&1 & J=$!
for i in $(seq 1 160); do grep -q 'hamle 9 ' $O/oyna.txt && break; sleep .5; done; sleep 2; snap 3-masa; key 4; sleep 1; snap 4-geri; key 23; for i in $(seq 1 240); do grep -q 'mini test' $O/oyna.txt && { sleep 1; snap 5-test; break; }; kill -0 $J 2>/dev/null || break; sleep .5; done; wait $J; sleep 5; snap 6-sonuc
adb logcat -d | grep -E "FATAL|E AndroidRuntime|CONSOLE.*Error|Uncaught" | head -20 > $O/hata.txt; adb shell pidof $P > $O/acik.txt; adb shell dumpsys meminfo $P | grep -E "TOTAL" | head -2 > $O/bellek.txt; cat $O/oyna.txt $O/hata.txt $O/bellek.txt; adb shell am force-stop $P
