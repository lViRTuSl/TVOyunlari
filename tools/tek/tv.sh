#!/bin/bash
# Sanal televizyonda gerçek uygulama: TVuno, Çok Bilmiş ve MultiPoly'yi tek telefon, karşısında bilgisayarlarla oynar. tv.sh <apk>
O=/tmp/o/tek; P=com.virtus.tombala; mkdir -p $O; H=$(dirname $0)
key() { for k in "$@"; do adb shell input keyevent $k; sleep 1; done; }
snap() { adb exec-out screencap -p > $O/$1.png; }
ac() { adb shell am force-stop $P; adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 10; key "$@" 23; sleep 12; }
adb install -r $1; adb logcat -c
ac 22 22 22; adb forward tcp:8800 tcp:8800; node $H/oyna.mjs uno > $O/uno.txt 2>&1 & J=$!; sleep 3; snap uno-kurulum; for i in $(seq 1 60); do grep -q 'hamle 10$' $O/uno.txt && break; sleep .5; done; snap uno-masa; wait $J; sleep 4; snap uno-son
ac 22 22; adb forward tcp:8790 tcp:8790; node $H/oyna.mjs bilgi > $O/bilgi.txt 2>&1 & J=$!; for i in $(seq 1 60); do grep -q 'soru 3' $O/bilgi.txt && break; sleep .5; done; snap bilgi-soru; wait $J; sleep 3; snap bilgi-son
ac 22; adb forward tcp:8770 tcp:8770; node $H/oyna.mjs poly > $O/poly.txt 2>&1 & J=$!; sleep 7; snap poly-liste; key 23; sleep 3; snap poly-bekleme; sleep 40; snap poly-oyun; wait $J; snap poly-son
adb logcat -d | grep -E "FATAL|E AndroidRuntime|CONSOLE.*Error|Uncaught|Çizim hatası" | head -20 > $O/hata.txt; adb shell pidof $P > $O/acik.txt; adb shell dumpsys meminfo $P | grep TOTAL | head -2 > $O/bellek.txt; cat $O/*.txt; adb shell am force-stop $P
