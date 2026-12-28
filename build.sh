#!/usr/bin/env bash
# Uso: build.sh VERSION_CODE  (precisa de KEYSTORE e KEYSTORE_PASSWORD)
set -euo pipefail
code=$1
bt=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
jar=$(ls -d "$ANDROID_HOME"/platforms/android-*/android.jar | sort -V | tail -1)
rm -rf out && mkdir -p out/classes out/dex
"$bt/aapt2" compile --dir app/res -o out/res.zip
"$bt/aapt2" link -o out/base.apk -I "$jar" --manifest app/AndroidManifest.xml -A app/assets \
  --min-sdk-version 23 --target-sdk-version 28 --version-code "$code" --version-name "0.$code" --java out/gen out/res.zip
javac -encoding UTF-8 --release 8 -cp "$jar" -d out/classes app/src/br/livevoz/*.java out/gen/br/livevoz/R.java
"$bt/d8" --min-api 23 --lib "$jar" --output out/dex $(find out/classes -name '*.class')
(cd out/dex && zip -q ../base.apk classes.dex)
"$bt/zipalign" -f 4 out/base.apk out/aligned.apk
"$bt/apksigner" sign --ks "$KEYSTORE" --ks-key-alias livevoz --ks-pass env:KEYSTORE_PASSWORD \
  --key-pass env:KEYSTORE_PASSWORD --out out/LiveVoz.apk out/aligned.apk
"$bt/apksigner" verify out/LiveVoz.apk
