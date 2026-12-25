#!/usr/bin/env bash
# Açık bir sanal cihazda (adb root) güncelleme zinciri dener: ilk APK kurulur, veri yazılır, sıradakiler üstüne kurulur.
# Kullanım: tools/guncelleme_dene.sh paket.adi ilk.apk sonraki.apk [...]
set -euo pipefail
P="$1"; shift
API=$(adb shell getprop ro.build.version.sdk | tr -d '\r')
adb root >/dev/null; sleep 3; adb wait-for-device
# Root vermeyen görüntüde (Android TV) dosyalar yerine kullanıcı numarası ve ilk kurulum zamanı karşılaştırılır
ROOT=0; for i in 1 2 3 4; do [ "$(adb shell id -u | tr -d '\r')" = 0 ] && ROOT=1 && break; sleep 3; done
dosyalar() { [ $ROOT = 1 ] && adb shell "cd /data/data/$P && find shared_prefs databases files -type f 2>/dev/null | sort" | tr -d '\r' || true; }
kimlik() { adb shell dumpsys package "$P" | grep -oE '(userId|appId)=[0-9]+|firstInstallTime=.*' | tr -d '\r' | sort -u | tr '\n' ' ' || true; }
adb uninstall "$P" >/dev/null 2>&1 || true
hata() { echo "::error::API $API: $*"; exit 1; }
ac() { adb logcat -c || true; adb shell monkey -p "$P" -c android.intent.category.LAUNCHER -c android.intent.category.LEANBACK_LAUNCHER 1 >/dev/null 2>&1 || true; sleep "${BEKLE:-12}"
  ! adb logcat -d -b crash | grep -q "Process: $P" || { adb logcat -d -b crash | head -30; hata "$1 açılınca kapandı"; }; }
IZ=""; I=0; ZINCIR=""
for APK in "$@"; do
  S=$(adb install -r "$APK" 2>&1) || hata "$(basename "$APK") kurulmadı: $S"
  UID2=$(kimlik)
  if [ $I = 0 ]; then
    UID1=$UID2; ac "$(basename "$APK")"
    U=0; [ $ROOT = 0 ] || U=$(adb shell stat -c %u "/data/data/$P" | tr -d '\r')
    [ $ROOT = 0 ] || adb shell "cd /data/data/$P && mkdir -p files && echo veri-duruyor > files/deneme.txt && chown $U:$U files files/deneme.txt"
    adb shell am force-stop "$P"
    # Uygulamanın kendi yazdığı kalıcı dosyaların listesi
    ILK=$(dosyalar)
  else
    [ "$UID1" = "$UID2" ] || hata "kurulum kimliği değişti: $UID1 / $UID2"
    [ $ROOT = 0 ] || [ "$(adb shell cat "/data/data/$P/files/deneme.txt" | tr -d '\r')" = veri-duruyor ] || hata "veri kayboldu"
    SON=$(dosyalar)
    KAYIP=$(comm -23 <(echo "$ILK") <(echo "$SON")); [ -z "$KAYIP" ] || hata "dosya kayboldu: $KAYIP"
    ac "$(basename "$APK")"; adb shell am force-stop "$P"
  fi
  V=$(adb shell dumpsys package "$P" | grep -o 'versionName=[^ ]*' | tr -d '\r' | sed -n 1p); ZINCIR="$ZINCIR > ${V#versionName=}"; I=$((I+1))
done
echo "::notice::API $API TAMAM:${ZINCIR#" >"} ($([ $ROOT = 1 ] && echo "$(echo "$ILK" | wc -l) dosya duruyor" || echo "aynı kurulum sürüyor, dosyalara bakılamadı"))"
