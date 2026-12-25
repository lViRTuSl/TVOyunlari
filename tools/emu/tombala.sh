#!/bin/bash
# Tombalayı kumandayla baştan sona oynatır: 3 kişi, tek tek çekiliş, yılbaşı görünümü ve alevler. Bellek ölçümü emu.sh'ta.
O=/tmp/o; mkdir -p $O/tv; n=0; P=com.virtus.tombala
k(){ for c in "$@"; do adb shell input keyevent $c; sleep 1; done; }
s(){ adb get-state >/dev/null 2>&1 || { echo "HATA  cihaz yok" >> $O/sonuc.txt; exit 0; }; n=$((n+1)); adb shell screencap -p /data/local/tmp/s.png; adb pull /data/local/tmp/s.png $O/tv/$(printf %02d $n)_$1.png >/dev/null 2>&1; }
[ -n "$1" ] && adb install -r "$1"
adb logcat -c; adb shell am start -W -n $P/.MainActivity; sleep 14; s secim; k DPAD_LEFT DPAD_CENTER; sleep 3; s acilis
k DPAD_DOWN DPAD_CENTER; sleep 3; k DPAD_RIGHT DPAD_CENTER; sleep 2; k DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_CENTER; sleep 4; s yilbasi
k DPAD_CENTER; sleep 6; s ilk_isim
for i in Ayse Mehmet Zeynep; do adb shell input text $i; sleep 2; k ENTER; sleep 2; done
k BACK; sleep 2; s kadro; k DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_RIGHT DPAD_RIGHT DPAD_RIGHT; s basla_odak; k DPAD_CENTER; sleep 2; s emin; k DPAD_CENTER; sleep 9; s oyun
for i in $(seq 1 ${CEKILIS:-48}); do adb shell input keyevent DPAD_CENTER; sleep 4.2; [ $((i%8)) = 0 ] && s cekilis$i; done
A=$(adb shell pidof $P 2>/dev/null | tr -d '\r'); [ -n "$A" ] || A=$(adb shell ps | grep "$P" | head -1)
if [ -n "$A" ]; then echo "TAMAM tombala $((i)) çekilişte ayakta"; else echo "HATA  tombala kapandı"; fi >> $O/sonuc.txt
