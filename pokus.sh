mkdir -p ven
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb logcat -c
adb shell am instrument -w -e class 'cz.titulky.tv.StrankaPokus' cz.titulky.tv.fuki.test/androidx.test.runner.AndroidJUnitRunner 2>&1 | tee ven/vysledek.txt
for f in $(adb shell run-as cz.titulky.tv.fuki ls files/snimky | tr -d '\r'); do adb exec-out run-as cz.titulky.tv.fuki cat "files/snimky/$f" > "ven/$f"; done
adb logcat -d -v brief | grep -i "AndroidRuntime\|mlkit" | tail -60 > ven/diag.txt
ls -la ven
