#!/bin/bash
# Sanal cihazı kendimiz açarız ki kapanırsa çıkış kodu, çökme dökümü ve bellek ölçümü elimizde kalsın.
# emu.sh <api> <hedef: android-tv|google_apis|default> <abi> <ram MB> <gpu> <profil> -- <komut…>
API=$1 T=$2 ABI=$3 RAM=$4 GPU=$5 PRO=$6; shift 7
O=/tmp/o; mkdir -p $O; S=${ANDROID_HOME:-/usr/local/lib/android/sdk}; export PATH=$S/platform-tools:$S/emulator:$S/cmdline-tools/latest/bin:$PATH
I="system-images;android-$API;$T;$ABI"
yes | sdkmanager --install platform-tools emulator "$I" >/tmp/sdk.txt 2>&1 || tail -5 /tmp/sdk.txt
export ANDROID_AVD_HOME=/tmp/avd; mkdir -p $ANDROID_AVD_HOME
mkdir -p $HOME/.android; [ -f $HOME/.android/adbkey ] || adb keygen $HOME/.android/adbkey; adb start-server >/dev/null 2>&1
echo no | avdmanager create avd -f -n a -k "$I" -d "$PRO" >/tmp/avd.txt 2>&1 || cat /tmp/avd.txt
C=/tmp/avd/a.avd/config.ini
sed -i '/hw.ramSize\|vm.heapSize\|disk.dataPartition.size\|hw.keyboard=/d' $C; printf 'hw.ramSize=%s\ndisk.dataPartition.size=2048M\nhw.keyboard=yes\n' $RAM >> $C
# EKRAN=3840x2160x640: gerçek ekran; PENCERE=1920x1080x320: sistemin uygulamalara verdiği boyut
if [ -n "$EKRAN" ]; then IFS=x read -r EW EH ED <<< "$EKRAN"; sed -i '/hw.lcd\|skin\|hw.gpu/d' $C; printf 'hw.lcd.width=%s\nhw.lcd.height=%s\nhw.lcd.density=%s\nskin.name=%sx%s\nskin.path=%sx%s\nshowDeviceFrame=no\n' $EW $EH $ED $EW $EH $EW $EH >> $C; fi
sudo sysctl -qw kernel.core_pattern=/tmp/core.%e.%p; sudo apt-get install -y -qq gdb >/dev/null 2>&1; ulimit -c unlimited
{ $S/emulator/emulator -avd a -port 5554 -no-window -gpu $GPU -no-snapshot -noaudio -no-boot-anim -no-metrics -memory $RAM -cores ${CORES:-4}; echo "CIKIS $? $(date +%T)"; } > $O/emu.txt 2>&1 &
sleep 5; grep -q "^CIKIS" $O/emu.txt && { echo "SONUC açılmadı" >> $O/emu.txt; exit 0; }
timeout 280 adb wait-for-device; for i in $(seq 1 140); do [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && break; sleep 2; done; sleep 8
adb shell true 2>/dev/null || { echo 'SONUC adb bağlanamadı' >> $O/emu.txt; adb devices >> $O/emu.txt; exit 0; }
if [ -n "$PENCERE" ]; then adb shell wm size ${PENCERE%x*}; adb shell wm density ${PENCERE##*x}; sleep 6; fi
{ adb shell wm size | tr '\n' ' '; adb shell wm density | tr '\n' ' '; echo "Android $(adb shell getprop ro.build.version.release | tr -d '\r') api $API ram $RAM gpu $GPU"; adb shell cat /proc/meminfo | head -3; adb shell getprop ro.config.low_ram; adb shell getprop dalvik.vm.heapgrowthlimit; adb shell dumpsys webviewupdate 2>/dev/null | grep -i current; adb shell dumpsys package com.google.android.webview com.android.webview | grep versionName; } > $O/cihaz.txt 2>&1
adb logcat -v time > $O/logcat.txt 2>/dev/null &
( while sleep 4; do pgrep -f qemu-system >/dev/null || { echo "$(date +%T) oykunucu yok"; free -m | sed -n 2p; break; }; echo "$(date +%T) host $(ps -o rss= -p $(pgrep -f qemu-system | head -1)) KB bos $(free -m | awk 'NR==2{print $7}') MB; $(timeout 8 adb shell 'dumpsys meminfo com.virtus.tombala' 2>/dev/null | grep -E '^ +TOTAL|TOTAL PSS' | head -1 | tr -s ' ' | cut -c1-60); $(timeout 5 adb shell cat /proc/meminfo 2>/dev/null | grep -E 'MemAvailable|MemFree' | tail -1 | tr -d '\r'); sayfa $(timeout 8 adb shell 'dumpsys meminfo com.google.android.webview:sandboxed_process0' 2>/dev/null | grep -E '^ +TOTAL|TOTAL PSS' | head -1 | tr -s ' ' | cut -c1-20)"; done ) > $O/bellek.txt 2>&1 &
"$@"; R=$?
sleep 2; if ! pgrep -f qemu-system >/dev/null; then echo "SONUC oykunucu kapandi"; else echo "SONUC oykunucu acik"; fi | tee -a $O/emu.txt
timeout 20 adb shell dumpsys gfxinfo com.virtus.tombala 2>/dev/null | grep -E 'Total frames|Janky frames:|percentile' | head -6 > $O/kare.txt
# Çökme dökümü: hangi kütüphanede, hangi işaretle
for c in $(ls /tmp/core.* 2>/dev/null | head -2); do ls -la $c; sudo timeout 100 gdb -batch -ex 'info threads' -ex bt -ex 'info registers rip' $(ls $S/emulator/qemu/linux-x86_64/qemu-system-x86_64-headless) $c 2>&1 | grep -v "^warning\|^\[New" | tail -90; done > $O/cokme.txt 2>&1
find /tmp/android-* $HOME/.android -name '*.dmp' 2>/dev/null | head -3 | while read d; do cp "$d" $O/; pip install -q minidump >/dev/null 2>&1; python3 - "$d" <<'P'
import sys
from minidump.minidumpfile import MinidumpFile
m=MinidumpFile.parse(sys.argv[1]); mods=m.modules.modules
def at(a):
    for x in mods:
        if x.baseaddress<=a<x.endaddress: return x.name.split('/')[-1]+'+'+hex(a-x.baseaddress)
    return hex(a)
if m.exception:
    for e in m.exception.exception_records:
        r=e.ExceptionRecord; print('ISTISNA', r.ExceptionCode_raw if hasattr(r,'ExceptionCode_raw') else r.ExceptionCode, at(r.ExceptionAddress), 'thread', e.ThreadId)
        t=[t for t in m.threads.threads if t.ThreadId==e.ThreadId][0]; rd=m.get_reader().get_buffered_reader(); rd.move(t.Stack.StartOfMemoryRange); b=rd.read(min(t.Stack.MemoryLocation.DataSize,40000))
        n=0
        for i in range(0,len(b)-7,8):
            s=at(int.from_bytes(b[i:i+8],'little'))
            if '+' in s: print('  ',s); n+=1
            if n>60: break
P
done > $O/dokum.txt 2>&1
sudo dmesg | grep -iE 'oom|killed|segfault|trap|qemu' | tail -10 > $O/dmesg.txt; ls -la /tmp/core* /tmp/android* > $O/ls.txt 2>&1
grep -E 'FATAL|Fatal signal|AndroidRuntime|has died|lowmemory|Low on memory|ANR in|chromium.*(Uncaught|rror)|Render process|F DEBUG' $O/logcat.txt | head -60 > $O/olay.txt; tail -c 300000 $O/logcat.txt > $O/l; mv $O/l $O/logcat.txt; adb emu kill >/dev/null 2>&1; exit 0
