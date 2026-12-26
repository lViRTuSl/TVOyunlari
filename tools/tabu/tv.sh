#!/bin/bash
# Sanal televizyonda gerçek uygulama: seçim ekranından TabuTV'ye girer, dört sahte telefon iki tur oynar. tv.sh <apk>
O=/tmp/o; P=com.virtus.tombala
key() { for k in "$@"; do adb shell input keyevent $k; sleep 1; done; }
snap() { adb exec-out screencap -p > $O/$1.png; }
adb install -r $1; adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 12; key 22 22 22 22 22; snap 1-secim; key 23; sleep 14; snap 2-kurulum
adb forward tcp:8820 tcp:8820; node tools/tabu/oyna.mjs > $O/oyna.txt 2>&1 & J=$!
for i in $(seq 1 80); do grep -q 'kart 4$' $O/oyna.txt && break; sleep .5; done; snap 3-tur; key 4; sleep 1; snap 4-geri; key 23; wait $J; sleep 4; snap 5-son
adb logcat -d | grep -E "FATAL|E AndroidRuntime|CONSOLE.*Error|Uncaught" | head -20 > $O/hata.txt; adb logcat -d -s TabuTV | tail -5 > $O/kart.txt; adb shell pidof $P > $O/acik.txt; cat $O/kart.txt $O/oyna.txt $O/hata.txt
