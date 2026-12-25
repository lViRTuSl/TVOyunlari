#!/bin/bash
# Sanal televizyonda gerçek uygulama: seçim ekranından oyuna girer, iki sahte telefon 10 soruyu oynar. tv.sh <apk>
O=/tmp/o; P=com.virtus.tombala
key() { for k in "$@"; do adb shell input keyevent $k; sleep 1; done; }
snap() { adb exec-out screencap -p > $O/$1.png; [ -n "$2" ] && python3 - $O/$1.png <<'Y'
# Sorular herkese açık dala okunur hâlde gitmesin: soru ve şıkların alanı iri kareye çevrilir
import sys; from PIL import Image; i = Image.open(sys.argv[1]).convert('RGB'); w, h = i.size; b = (0, int(h * .12), w, int(h * .72)); c = i.crop(b); i.paste(c.resize((64, 22), Image.BOX).resize(c.size, Image.NEAREST), b); i.save(sys.argv[1])
Y
}
adb install -r $1; adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 12; key 22 22; snap 1-secim; key 23; sleep 12; snap 2-bekleme
adb forward tcp:8790 tcp:8790; node tools/bilgi/oyna.mjs > $O/oyna.txt 2>&1 & J=$!
for i in $(seq 1 60); do grep -q 'soru 1$' $O/oyna.txt && break; sleep .3; done; sleep 1.5; snap 3-soru gizle; key 4; sleep 1; snap 4-geri gizle; key 23; sleep 1
for i in $(seq 1 60); do grep -q 'cevap 2' $O/oyna.txt && break; sleep .5; done; snap 5-cevap gizle
wait $J; sleep 3; if grep -q bitti $O/oyna.txt; then snap 6-kursu; else snap 6-kursu gizle; fi; adb logcat -d | grep -E "FATAL|E AndroidRuntime|CONSOLE.*Error|Uncaught" | head -20 > $O/hata.txt; adb shell pidof $P > $O/acik.txt; cat $O/oyna.txt $O/hata.txt
