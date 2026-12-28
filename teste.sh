set -x
mkdir -p telas
adb install out/LiveVoz.apk
adb logcat -c
adb shell am start -n br.livevoz/.Main
sleep 2.2; adb exec-out screencap -p > telas/1-abertura.png
sleep 8;   adb exec-out screencap -p > telas/2-inicio.png
adb shell input swipe 500 1800 500 300 300; sleep 2; adb exec-out screencap -p > telas/3-meio.png
adb shell input swipe 500 1800 500 100 200; sleep 2
adb shell input swipe 500 1800 500 100 200; sleep 2
adb shell input tap 540 2130; sleep 2; adb shell input swipe 500 1800 500 500 400; sleep 2
adb exec-out screencap -p > telas/4-opcoes.png
adb logcat -d -b crash > telas/crash.txt
adb shell pidof br.livevoz > telas/pid.txt || true
