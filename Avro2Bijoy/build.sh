#!/bin/bash
# Avro2Bijoy manual build: aapt2 -> javac -> d8 -> zipalign -> apksigner.
# Signing password is read from keystore_pass.txt (local only, never commit/push).
set -e
export JAVA_HOME=$HOME/workspace/tools/jdk17
export PATH=$JAVA_HOME/bin:$PATH
SDK=$HOME/workspace/tools/android-sdk
BT=$SDK/build-tools/34.0.0
AJAR=$SDK/platforms/android-35/android.jar
ROOT=$HOME/workspace/bijoy_float/android
cd "$ROOT"
rm -rf build; mkdir -p build/gen build/classes build/dex
$BT/aapt2 compile --dir app/src/main/res -o build/res.zip
$BT/aapt2 link -o build/base.apk -I "$AJAR" --manifest app/src/main/AndroidManifest.xml \
  --java build/gen --min-sdk-version 26 --target-sdk-version 35 \
  --version-code 1 --version-name 1.0 build/res.zip
find app/src/main/java build/gen -name "*.java" > build/sources.txt
javac -encoding UTF-8 -source 8 -target 8 -nowarn -cp "$AJAR" -d build/classes @build/sources.txt
$BT/d8 --min-api 26 --lib "$AJAR" --output build/dex \
  $(find build/classes -name "*.class") 2>&1 | grep -v "^Warning" | head -5 || true
cd build/dex && zip -q ../base.apk classes*.dex && cd "$ROOT"
$BT/zipalign -f 4 build/base.apk build/aligned.apk
PW=$(cat keystore_pass.txt)
$BT/apksigner sign --ks "$ROOT/avro2bijoy.jks" --ks-pass pass:"$PW" --key-pass pass:"$PW" \
  --out $HOME/workspace/your_files/Avro2Bijoy.apk build/aligned.apk
echo "BUILT: $HOME/workspace/your_files/Avro2Bijoy.apk"
