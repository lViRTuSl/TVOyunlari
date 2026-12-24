#!/bin/bash
# Açılış döngüsünü kumandayla dener; Enter'ı gerçek bir basış gibi 200 ms tutar.
O=/tmp/o/tv; mkdir -p $O; P=com.virtus.tombala; n=0
adb root; sleep 4; adb wait-for-device; adb install -r /tmp/apk/app-release.apk; adb logcat -c
k(){ for c in "$@"; do adb shell input keyevent $c; sleep 0.5; done; }
s(){ adb get-state >/dev/null 2>&1 || exit 0; n=$((n+1)); adb exec-out screencap -p > $O/$(printf %02d $n)_$1.png; }
D=$(adb shell getevent -pl | awk '/add device/{d=$4} /KEY_ENTER/{print d; exit}'); echo "aygit $D" | tee $O/log.txt
hold(){ adb shell "sendevent $D 1 28 1; sendevent $D 0 0 0; sleep 0.2; sendevent $D 1 28 0; sendevent $D 0 0 0"; sleep 1.2; }
adb shell am start -W -n $P/.MainActivity >> $O/log.txt; sleep 5; s acilis
k DPAD_DOWN DPAD_CENTER; sleep 2; s kural1; for i in 2 3 4 5 6; do hold; done; s kural6; hold; s acilis2
hold; sleep 3; s soru1; hold; s klavye1; adb shell input text Ayse; hold; s soru2; hold; hold; s soru3_bos_isim
k DPAD_CENTER; sleep 1; adb shell input text Can; k DPAD_UP DPAD_UP; s tamam_sec; k DPAD_CENTER; sleep 1; s soru4
k BACK; sleep 1; s kartlar; k DPAD_LEFT DPAD_CENTER; sleep 1; s kart_menu; k BACK; sleep 1; k DPAD_CENTER; sleep 1; s ekle_dugmesi; k BACK; sleep 1; s soru5
k DPAD_RIGHT; hold; s emin_misin; k DPAD_RIGHT; hold; s geri_dondu; k DPAD_RIGHT; hold; hold; sleep 4; s oyun
k BACK; sleep 1; k DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_CENTER; sleep 2; s ana_menu; k DPAD_DOWN DPAD_CENTER; sleep 4; s yeni_oyun_soru
k DPAD_RIGHT DPAD_RIGHT DPAD_CENTER; sleep 1; s temizlendi
adb logcat -d | grep -E "FATAL|AndroidRuntime" | head -20 >> $O/log.txt
true
