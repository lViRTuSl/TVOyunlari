#!/bin/bash
# Sanal televizyonda gerçek uygulama: seçim ekranından Okey'e girer, dört sahte telefon bir el 101 oynar. tv.sh <apk>
O=/tmp/o/okey; P=com.virtus.tombala; mkdir -p $O
key() { for k in "$@"; do adb shell input keyevent $k; sleep 1; done; }
snap() { adb exec-out screencap -p > $O/$1.png; }
adb install -r $1; adb logcat -c; adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 12; key 22 22 22 22; snap 1-secim; key 23; sleep 14; snap 2-kurulum
adb forward tcp:8810 tcp:8810; node tools/okey/oyna.mjs > $O/oyna.txt 2>&1 & J=$!
for i in $(seq 1 120); do grep -q 'hamle 90$' $O/oyna.txt && break; sleep .5; done; snap 3-masa; key 4; sleep 1; snap 4-geri; key 23; wait $J; sleep 5; snap 5-elsonu
adb logcat -d | grep -E "FATAL|E AndroidRuntime|CONSOLE.*Error|Uncaught" | head -20 > $O/hata.txt; adb shell pidof $P > $O/acik.txt; adb shell dumpsys meminfo $P | grep -E "TOTAL" | head -2 > $O/bellek.txt; cat $O/oyna.txt $O/hata.txt $O/bellek.txt; adb shell am force-stop $P
