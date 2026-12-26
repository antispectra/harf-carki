# Yayın APK'sını (küçültülmüş sürüm) açar; saniye saniye görüntü ve kayıt alır. APK yolu: $1
H=io.github.harfcarki.app; adb uninstall $H > /dev/null; adb install "$1"; adb shell pm grant $H android.permission.POST_NOTIFICATIONS
ust() { adb shell dumpsys activity activities | grep -m1 topResumed | grep -oE '\S+/\S+' ; }
adb logcat -c; adb shell am start -W -n $H/.PermActivity | grep -E "Status|TotalTime"; sleep 6; echo "ilk ekran: $(ust)"
adb shell input tap 540 1055; sleep 1; echo "Oyuna başla'ya dokunuldu: $(ust)"          # gerçek düğme
case "$(ust)" in *MainActivity*) ;; *) adb shell am start -n $H/.MainActivity ;; esac
t=0; for s in 4 8 12 20 26; do sleep $s; t=$((t+s)); echo "$t. sn: $(ust)"; adb exec-out screencap -p > cikti/9-yayin-$t.png; done
adb shell dumpsys gfxinfo $H | grep -E "Total frames" ; P=$(adb shell pidof $H); echo "süreç $P"
adb logcat -d --pid=$P | grep -vE "nativeloader|CompatChange|VariationsUtils|AssetManager2" | cut -c1-230 | grep -E " [EWF] |chromium|cr_|harf|Exception" | head -50
echo "ÇÖKME SAYISI: $(adb logcat -d -b crash | grep -cE 'FATAL EXCEPTION|Fatal signal')"; adb logcat -d | grep -E "ANR in|Skipped [0-9]+ frames" | tail -5
