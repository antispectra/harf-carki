# Sürüm sayfasındaki gerçek APK'yı kurar, açar, çökme var mı bakar (kullanıcıya verilecek dosyanın kendisi)
H=io.github.harfcarki.app; adb uninstall $H > /dev/null; curl -sSfL -o y.apk https://github.com/antispectra/harf-carki/releases/download/android/HarfCarki.apk; sha256sum y.apk; adb install y.apk
adb shell pm grant $H android.permission.POST_NOTIFICATIONS; adb logcat -c; adb shell am start -W -n $H/.PermActivity | grep Status; sleep 5
adb shell am start -n $H/.MainActivity; sleep 25; adb exec-out screencap -p > cikti/9-yayin.png
adb shell input keyevent 4; sleep 2; adb shell am start -n $H/.MainActivity; sleep 4; adb exec-out screencap -p > cikti/9-yayin-geri.png
echo "yayın sürümü $(adb shell dumpsys package $H | grep -m1 versionName) açık ekran: $(adb shell dumpsys activity activities | grep -m1 topResumed | cut -c1-140)"
adb logcat -d -b crash | grep -E "FATAL|Caused|signal" | head; echo "ÇÖKME SAYISI: $(adb logcat -d -b crash | grep -cE 'FATAL EXCEPTION|Fatal signal')"
