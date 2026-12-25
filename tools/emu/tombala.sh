#!/bin/bash
# Tombalayı kumandayla baştan sona oynatır: 6 kişi, tek tek çekiliş, yılbaşı görünümü ve alevler. Bellek ölçümü emu.sh'ta.
O=/tmp/o; mkdir -p $O/tv; n=0; P=com.virtus.tombala
X=${CARPAN:-1}; sleep(){ command sleep $(awk "BEGIN{print $1*$X}"); }
k(){ for c in "$@"; do adb shell input keyevent $c; sleep 1; done; }
# Öykünücünün gerçek ekranı: pencere küçük olsa da 4K görünür
b(){ [ -n "$EKRAN" ] || return; rm -rf /tmp/kk; mkdir -p /tmp/kk $O/4k; adb emu screenrecord screenshot /tmp/kk >/dev/null; mv /tmp/kk/* $O/4k/tombala_$1.png 2>/dev/null; }
s(){ adb get-state >/dev/null 2>&1 || { echo "HATA  cihaz yok" >> $O/sonuc.txt; exit 0; }; n=$((n+1)); adb shell screencap -p /data/local/tmp/s.png; adb pull /data/local/tmp/s.png $O/tv/$(printf %02d $n)_$1.png >/dev/null 2>&1; }
[ -n "$1" ] && adb install -r "$1"
adb logcat -c; adb shell am start -W -n $P/.MainActivity; sleep 14; s secim; k DPAD_LEFT DPAD_CENTER; sleep 3; s acilis
# Temalar > yılbaşı
k DPAD_DOWN DPAD_DOWN DPAD_CENTER; sleep 3; k DPAD_RIGHT DPAD_CENTER; sleep 2; s gorunum; k DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_CENTER; sleep 4; s yilbasi
k DPAD_CENTER; sleep 7; s soru
# Boş isim "Oyuncu N" olur; Geri tuşu isim klavyesini kabul ederek kapatır
for i in 1 2 3 4 5 6; do k DPAD_CENTER; sleep 2; k BACK; sleep 2; done
s kadro; k DPAD_RIGHT DPAD_CENTER; sleep 2; s emin; k DPAD_CENTER; sleep 9; s oyun
# Oyun bitince uygulama günlüğe yazar; kutlamada basış kutlamayı geçer, bu yüzden basış çekilişten fazladır
for i in $(seq 1 ${CEKILIS:-130}); do adb shell input keyevent DPAD_CENTER; sleep ${ARA:-3.6}; [ $((i%10)) = 0 ] && { s cekilis$i; b cekilis$i; }; adb logcat -d -s Tombala:I | grep -q "Oyun bitti" && break; done
sleep 6; s son; b son; B=$(adb logcat -d -s Tombala:I | grep -a -o "Oyun bitti.*" | tr -d '\r' | head -1)
[ -n "$B" ] && echo "TAMAM tombala sonuna kadar oynandı: $B" >> $O/sonuc.txt || echo "HATA  tombala bitmedi" >> $O/sonuc.txt
A=$(adb shell pidof $P 2>/dev/null | tr -d '\r'); [ -n "$A" ] || A=$(adb shell ps | grep "$P" | head -1)
if [ -n "$A" ]; then echo "TAMAM tombala $((i)) basıştan sonra ayakta"; else echo "HATA  tombala kapandı"; fi >> $O/sonuc.txt
