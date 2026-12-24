#!/bin/bash
# 1.1.0'ın üstüne kurar; çekilişi, Geri tuşunu, arka plandan dönüşü ve oyun sonunu kumandayla dener.
O=/tmp/o/tv; mkdir -p $O; P=com.virtus.tombala; n=0
k(){ for c in "$@"; do adb shell input keyevent $c; sleep 0.5; done; }
pref(){ adb shell "cat /data/data/$P/shared_prefs/tombala.xml" 2>/dev/null; }
drawn(){ pref | grep -o 'drawn&quot;:[0-9]*' | grep -o '[0-9]*$'; }
s(){ adb get-state >/dev/null 2>&1 || exit 0; n=$((n+1)); adb exec-out screencap -p > $O/$(printf %02d $n)_$1.png; echo "$(date +%T) $1 cekilen=$(drawn) $(pref | grep -oE '"(screen|cekilis|interval)".*' | tr -d '\n' | cut -c1-120)" >> $O/log.txt; }
hold(){ adb shell input keyevent --longpress ENTER; sleep 1.5; }
ac(){ adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 5; }
# Sonuç ekranında "Yeni oyun" düğmesinin yerindeki pembe piksel
bitti(){ [ "$(adb exec-out screencap | tail -c +$((16+4*(1000*1920+560)+1)) | head -c 1 | od -An -tu1 | tr -d ' ')" -gt 180 ]; }
if [ "$2" = 2 ]; then
  adb install /tmp/apk/app-release.apk; adb logcat -c; ac
  k DPAD_CENTER; sleep 3; for i in 1 2 3 4; do k DPAD_CENTER; sleep 1; k BACK; sleep 1; done; s soru
  k DPAD_RIGHT DPAD_CENTER; sleep 1; k DPAD_CENTER; sleep 3; bitti && echo "YANLIS: basta bitti" >> $O/log.txt; s oyun
  for i in $(seq 1 130); do k DPAD_CENTER; sleep 3.4; bitti && break; done; echo "basis $i" >> $O/log.txt
  s sonuc; sleep 4; s sonuc2; k BACK; sleep 1; s sonuc_soru; k BACK; sleep 1; k HOME; sleep 2; adb shell am force-stop $P; ac; s kapanip_acildi
  k BACK; sleep 1; k DPAD_RIGHT DPAD_CENTER; sleep 2; s ana; k DPAD_CENTER; sleep 4; k BACK; sleep 1; k BACK; sleep 1; s kadro_soru; k BACK; sleep 1; s kadro
  k BACK; sleep 1; k DPAD_RIGHT DPAD_CENTER; sleep 2; k BACK; sleep 1; k DPAD_RIGHT DPAD_CENTER; sleep 3; s cikti
  adb logcat -d | grep -E "FATAL|AndroidRuntime|ANR in" | head -20 >> $O/log.txt; exit 0
fi
if [ "$2" = 5 ]; then
  # Uygulamanın kendini güncellemesi: yerel sunucu GitHub'ın yanıtını taklit eder
  ver(){ echo "   surum: $(adb shell dumpsys package $P | grep -m1 versionName | tr -d ' \r') $1" >> $O/log.txt; }
  ui(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; echo "   [$1] $(adb shell cat /sdcard/u.xml | grep -oE 'text="[^"]+"' | tr '\n' ' ' | cut -c1-400)" >> $O/log.txt; }
  mkdir -p /tmp/www && cp /tmp/apk/app-release.apk /tmp/www/T.apk; cd /tmp/www
  echo "{\"tag_name\":\"v9.0.0\",\"assets\":[{\"name\":\"T.apk\",\"size\":$(stat -c %s T.apk),\"digest\":\"sha256:$(sha256sum T.apk | cut -d' ' -f1)\",\"browser_download_url\":\"http://10.0.2.2:8000/T.apk\"}]}" > latest.json
  python3 -m http.server 8000 >/dev/null 2>&1 & 
  adb install /tmp/apk/app-eski.apk; adb logcat -c; ver once; ac; sleep 3; s soru
  k BACK; sleep 1; s sonra; k DPAD_DOWN DPAD_DOWN DPAD_RIGHT DPAD_CENTER; sleep 1; k DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_CENTER; sleep 4; s elle_bakti
  k DPAD_CENTER; sleep 1; s iniyor; sleep 8; s izin; ui izin
  k BACK; sleep 2; s izinsiz_donus
  adb shell appops set $P REQUEST_INSTALL_PACKAGES allow; ac; sleep 2; s yeniden; k DPAD_CENTER; sleep 9; s kurulum; ui kurulum
  k DPAD_CENTER; sleep 10; s kurulum2; ui kurulum2; ver "ilk onay"
  k DPAD_RIGHT DPAD_CENTER; sleep 10; s kurulum3; ui kurulum3; ver son
  ac; s yeni_surum
  adb logcat -d | grep -E "FATAL|AndroidRuntime|ANR in" | head -20 >> $O/log.txt; exit 0
fi
if [ "$2" = 3 ]; then
  # Şakacı mod ve gömülü ses: önce normal, sonra Noel Baba
  ses(){ echo "   ses: $(adb shell dumpsys audio | grep -E 'CONTENT_TYPE_SPEECH' | grep -c 'state:started') $1" >> $O/log.txt; }
  adb install /tmp/apk/app-release.apk; adb logcat -c; ac
  k DPAD_DOWN DPAD_DOWN DPAD_RIGHT DPAD_RIGHT DPAD_CENTER; sleep 1; k DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_CENTER; sleep 1; s ayarlar; k BACK; sleep 1; k DPAD_UP DPAD_UP DPAD_UP
  k DPAD_CENTER; sleep 3; for i in 1 2 3; do k DPAD_CENTER; sleep 1; k BACK; sleep 1; done
  k DPAD_RIGHT DPAD_CENTER; sleep 1; k DPAD_CENTER; sleep 2.5; ses baslangic; s baslangic; sleep 27; ses bekleme; s bekleme
  for i in $(seq 1 22); do k DPAD_CENTER; sleep 2.6; ses "cekilis $i"; sleep 2; [ $((i%2)) = 0 ] && s cekilis$i; done
  k BACK; sleep 1; ses cikis; s cikis; k DPAD_RIGHT DPAD_CENTER; sleep 2; k DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_CENTER; sleep 3; s temalar
  k DPAD_DOWN DPAD_DOWN DPAD_RIGHT DPAD_CENTER; sleep 2; s temalar2; k BACK; sleep 2; k DPAD_UP DPAD_UP DPAD_UP DPAD_UP DPAD_CENTER; sleep 3; s noel_oyun
  for i in 1 2 3 4 5; do k DPAD_CENTER; sleep 3.4; ses "noel $i"; sleep 2.5; s noel$i; done
  adb logcat -d | grep -E "FATAL|AndroidRuntime|ANR in|MediaPlayer.*rror" | head -20 >> $O/log.txt; exit 0
fi
if [ "$2" = 4 ]; then
  # Yılbaşı konsepti: çekiliş boyunca konuşma kanalı açılıyor mu
  dinle(){ m=0; for q in $(seq 1 14); do c=$(adb shell dumpsys audio | grep -E 'CONTENT_TYPE_SPEECH' | grep -c 'state:started'); [ "$c" -gt 0 ] && m=$((m+1)); sleep 0.15; done; echo "   ses: $m/14 $1" >> $O/log.txt; }
  adb install /tmp/apk/app-release.apk; adb logcat -c; ac
  k DPAD_DOWN DPAD_DOWN DPAD_CENTER; sleep 3; k DPAD_RIGHT DPAD_CENTER; sleep 2; s temalar; k BACK; sleep 2; s ana
  k DPAD_DOWN DPAD_DOWN DPAD_RIGHT DPAD_CENTER; sleep 1; k DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_CENTER; sleep 1; s ayarlar; k BACK; sleep 1; k DPAD_UP DPAD_UP DPAD_UP
  k DPAD_CENTER; sleep 3; for i in 1 2 3; do k DPAD_CENTER; sleep 1; k BACK; sleep 1; done; s kadro
  k DPAD_RIGHT DPAD_CENTER; sleep 1; adb shell input keyevent DPAD_CENTER; dinle baslangic; s baslangic; sleep 4
  for i in 1 2 3 4 5 6; do adb shell input keyevent DPAD_CENTER; dinle "noel $i"; s noel$i; sleep 3; done
  adb logcat -d | grep -E "FATAL|AndroidRuntime|ANR in|MediaPlayer.*rror" | head -20 >> $O/log.txt; exit 0
fi
adb install /tmp/apk/eski.apk; adb logcat -c; ac
# Eski sürümde iki oyuncuyla otomatik oyun
k DPAD_CENTER; sleep 3; for i in 1 2; do k DPAD_CENTER; sleep 1; k BACK; sleep 1; done; s eski_soru
k DPAD_RIGHT DPAD_CENTER; sleep 1; k DPAD_CENTER; sleep 14; s eski_oyun
adb install -r /tmp/apk/app-release.apk >> $O/log.txt; ac; s yeni_acilis
k DPAD_CENTER; sleep 3; s devam; sleep 14; s kendiliginden_cekmedi
k DPAD_CENTER; sleep 7; s tek_basis; sleep 11; s hala_ayni
hold; s secenekler; k BACK; sleep 6; s basili_tutma_cekmedi
hold; k DPAD_CENTER; sleep 8; s oto1; sleep 9; s oto2; sleep 9; s oto3
k BACK; sleep 5; s geri_soru; sleep 12; s soruda_bekliyor; k BACK; sleep 7; s oyunda_kaldi
k HOME; sleep 14; echo "arka planda cekilen=$(drawn)" >> $O/log.txt; ac; s geri_geldi
hold; s secenekler2; k DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_CENTER; sleep 13; s elle
k DPAD_CENTER; sleep 1; k HOME; sleep 2; adb shell am kill $P; adb shell am force-stop $P; echo "kapatildi, surec: [$(adb shell pidof $P)]" >> $O/log.txt; ac; s kapanip_acildi
k DPAD_CENTER; sleep 6; s kapanma_sonrasi_cekti
k BACK; sleep 1; k DPAD_RIGHT DPAD_CENTER; sleep 2; s ana_ekran; k BACK; sleep 1; s ana_cikis_sorusu; k BACK; sleep 1; k DPAD_CENTER; sleep 3; s devam2
# Oyun sonuna kadar elle
for i in $(seq 1 100); do pref | grep -q 'name="stats"' && break; k DPAD_CENTER; sleep 4.2; done
sleep 9; s sonuc1; sleep 6; s sonuc2; k BACK; sleep 1; s sonuc_cikis; k BACK; sleep 1; k HOME; sleep 2; adb shell am force-stop $P; ac; s sonuc_kapanip_acildi
k BACK; sleep 1; k DPAD_RIGHT DPAD_CENTER; sleep 2; k DPAD_CENTER; sleep 4; k BACK; sleep 1; k BACK; sleep 1; s kadro_cikis_sorusu
k BACK; sleep 1; k BACK; sleep 1; k DPAD_RIGHT DPAD_CENTER; sleep 2; k BACK; sleep 1; k DPAD_RIGHT DPAD_CENTER; sleep 3; s uygulamadan_cikti
adb logcat -d | grep -E "FATAL|AndroidRuntime|ANR in" | head -20 >> $O/log.txt
true
