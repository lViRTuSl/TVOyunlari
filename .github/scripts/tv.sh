#!/bin/bash
# Yayın APK'sını Android TV öykünücüsünde yalnız kumanda tuşlarıyla baştan sona oynatır.
O=/tmp/o; mkdir -p $O/tv; n=0
k(){ for c in "$@"; do adb shell input keyevent $c; sleep 0.35; done; }
s(){ n=$((n+1)); adb exec-out screencap -p > $O/tv/$(printf %02d $n)_$1.png; }
P=com.virtus.tombala
adb install -r "$1"; adb logcat -c
adb shell am start -W -n $P/.MainActivity | tee $O/tv/log.txt; sleep 4; s acilis
k DPAD_CENTER; sleep 1; s kadro_bos
k DPAD_CENTER; sleep 1; s klavye
# "QW" + sıradaki oyuncu
k DPAD_CENTER DPAD_RIGHT DPAD_CENTER; s yazildi
k DPAD_UP DPAD_UP DPAD_RIGHT DPAD_RIGHT DPAD_RIGHT DPAD_RIGHT DPAD_RIGHT; s sec
for i in 1 2 3 4; do adb shell input text "Kisi$i"; sleep 0.3; k ENTER; sleep 0.6; done
s dongu; k BACK; sleep 1; s kadro
# Ekle düğmesinden kartlara ve başlata gezin
k DPAD_LEFT; s odak_kart; k DPAD_CENTER; sleep 0.6; s kart_menu; k DPAD_DOWN DPAD_CENTER; sleep 0.6; s cikarildi
k DPAD_DOWN DPAD_DOWN DPAD_RIGHT DPAD_RIGHT; s odak_basla; k DPAD_CENTER; sleep 3; s oyun
sleep 12; s oyun2; k DPAD_CENTER; sleep 4; s duraklat; k DPAD_CENTER DPAD_RIGHT DPAD_CENTER DPAD_CENTER; s hiz
k BACK; sleep 1; s menu; k DPAD_CENTER; sleep 2
# Arka plana al, geri dön
k HOME; sleep 2; adb shell am start -n $P/.MainActivity >/dev/null; sleep 2; s geri_donus
# Süreci öldür, kayıttan devam et
k HOME; sleep 2; adb shell am kill $P; sleep 1; adb shell am start -n $P/.MainActivity >/dev/null; sleep 4; s devam_sor; k DPAD_CENTER; sleep 6; s devam
adb shell dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:|percentile" | head -8 >> $O/tv/log.txt
adb shell dumpsys meminfo $P | grep -E "TOTAL PSS" >> $O/tv/log.txt
adb logcat -d | grep -E "FATAL|AndroidRuntime|ANR in" | head -40 >> $O/tv/log.txt
true
