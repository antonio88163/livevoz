set -x
mkdir -p telas
shot() { adb exec-out screencap -p > telas/$1.png; }
adb install out/LiveVoz.apk
adb logcat -c
adb shell am start -n br.livevoz/.Main
sleep 12; shot 1-inicio
adb shell input tap 930 300; sleep 2; shot 2-config
adb shell input keyevent 4; sleep 1
adb shell input tap 540 610; sleep 1; adb shell input text tiktok; adb shell input keyevent 4; sleep 1
adb shell input tap 540 750; sleep 25; shot 3-conectado
adb logcat -d -b crash > telas/crash.txt
adb shell pidof br.livevoz > telas/pid.txt || true
# segunda rodada com uma chave falsa, só para ver a tela de login
sed -i 's#\(name="firebase_key" translatable="false">\)<#\1chave-de-teste<#' app/res/values/config.xml
export KEYSTORE="$RUNNER_TEMP/t.jks" KEYSTORE_PASSWORD=apenas-teste
bash build.sh 1000 && adb install -r out/LiveVoz.apk && adb shell am start -S -n br.livevoz/.Main && sleep 10; shot 4-login
adb logcat -d -b crash >> telas/crash.txt
