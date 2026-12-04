#!/bin/bash
# Manual (no-Gradle) APK build for AQI Weather — the fixed build command.
# Route: kotlinc (+Compose plugin) -> aapt2 resources -> d8 -> zipalign -> apksigner.
# The Gradle daemon cannot hold a localhost connection in this sandbox, so this
# script is the build of record. Run:  bash manual/build_manual.sh
set -e
export JAVA_HOME=/home/hatch/workspace/tools/jdk17
export PATH=$JAVA_HOME/bin:$PATH

ROOT=/home/hatch/workspace/aqi_weather_app
M=$ROOT/manual
SDK=/home/hatch/workspace/tools/android-sdk
BT=$SDK/build-tools/36.0.0
ANDROID_JAR=$SDK/platforms/android-36/android.jar
APP_SRC=$ROOT/app/src/main
WORK=$M/work
rm -rf "$WORK"
mkdir -p "$WORK"/{extracted,flats,gen,rsrc,dex,stage}

echo "== 1. Extract AARs =="
for aar in "$M"/deps/*.aar; do
  name=$(basename "$aar" .aar)
  mkdir -p "$WORK/extracted/$name"
  (cd "$WORK/extracted/$name" && unzip -oq "$aar")
done
ls "$WORK/extracted" | wc -l

echo "== 1b. Dedupe library values resources (AGP merger equivalent) =="
python3 "$M/dedupe_res.py" "$WORK/extracted"

echo "== 2. Unpack Kotlin compiler =="
if [ ! -d "$M/kotlinc" ]; then
  (cd "$M" && unzip -oq kotlin-compiler.zip)
fi
KOTLINC=$M/kotlinc/bin/kotlinc
ls "$M/kotlinc/lib/" | grep -i compose || true

echo "== 3. aapt2 compile resources (app + libraries) =="
FLATS=()
"$BT/aapt2" compile --dir "$APP_SRC/res" -o "$WORK/flats/app.zip"
FLATS+=("$WORK/flats/app.zip")
i=0
for d in "$WORK"/extracted/*/; do
  if [ -d "$d/res" ] && [ -n "$(ls -A "$d/res" 2>/dev/null)" ]; then
    i=$((i+1))
    if "$BT/aapt2" compile --dir "$d/res" -o "$WORK/flats/lib$i.zip" 2>"$WORK/flats/lib$i.err"; then
      FLATS+=("$WORK/flats/lib$i.zip")
    else
      echo "  (skip res of $(basename "$d"): $(head -1 "$WORK/flats/lib$i.err"))"
    fi
  fi
done
echo "  resource sets: ${#FLATS[@]}"

echo "== 4. aapt2 link =="
"$BT/aapt2" link -o "$WORK/res.apk" -I "$ANDROID_JAR" \
  --manifest "$M/merged_manifest.xml" \
  --java "$WORK/gen" \
  --output-text-symbols "$WORK/symbols.txt" \
  --auto-add-overlay \
  --min-sdk-version 26 --target-sdk-version 36 \
  "${FLATS[@]}"
echo "  linked res.apk"

echo "== 5. Generate + compile R classes (app + libraries) =="
python3 "$M/gen_lib_r.py" "$WORK/symbols.txt" "$WORK/extracted" "$WORK/rsrc"
find "$WORK/gen" "$WORK/rsrc" -name "R.java" > "$WORK/r_sources.txt"
wc -l < "$WORK/r_sources.txt"
javac -d "$WORK/rclasses" @"$WORK/r_sources.txt"
(cd "$WORK/rclasses" && jar cf "$WORK/r.jar" .)

echo "== 6. Compile app Kotlin sources with Compose plugin =="
CP="$ANDROID_JAR:$WORK/r.jar"
for j in "$M"/deps/*.jar; do
  case "$j" in *kotlin-compiler-embeddable*|*compose-compiler-plugin*) continue;; esac
  CP="$CP:$j"
done
for d in "$WORK"/extracted/*/; do
  [ -f "$d/classes.jar" ] && CP="$CP:$d/classes.jar"
  # v1.1 fix: AAR internal libs/*.jar (e.g. emoji2's repackaged flatbuffer)
  # are real runtime deps — AGP puts them on the classpath; v1.0 ignored them.
  for lj in "$d"libs/*.jar; do [ -f "$lj" ] && CP="$CP:$lj"; done
done
find "$APP_SRC/java" -name "*.kt" > "$WORK/kt_sources.txt"
"$KOTLINC" -cp "$CP" -jvm-target 17 \
  -Xplugin="$M/kotlinc/lib/compose-compiler-plugin.jar" \
  -d "$WORK/app.jar" @"$WORK/kt_sources.txt"
echo "  app.jar built"

echo "== 7. Stage java resources (META-INF/services for coroutines etc.) =="
mkdir -p "$WORK/stage"
for j in "$M"/deps/*.jar "$WORK"/extracted/*/classes.jar "$WORK"/extracted/*/libs/*.jar; do
  [ -f "$j" ] || continue
  case "$j" in *kotlin-compiler-embeddable*|*compose-compiler-plugin*) continue;; esac
  (cd "$WORK/stage" && unzip -oq "$j" "META-INF/services/*" 2>/dev/null) || true
done
find "$WORK/stage" -type f | head -20

echo "== 8. d8 dexing =="
DEX_INPUTS=("$WORK/app.jar" "$WORK/r.jar")
for j in "$M"/deps/*.jar; do
  case "$j" in *kotlin-compiler-embeddable*|*compose-compiler-plugin*) continue;; esac
  DEX_INPUTS+=("$j")
done
for d in "$WORK"/extracted/*/; do
  [ -f "$d/classes.jar" ] && DEX_INPUTS+=("$d/classes.jar")
  # v1.1 fix: dex AAR internal libs/*.jar too (emoji2 flatbuffer was missing
  # from the v1.0 dex — see CRASH_FIX_REPORT.md).
  for lj in "$d"libs/*.jar; do [ -f "$lj" ] && DEX_INPUTS+=("$lj"); done
done
java -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 \
  --release --min-api 26 --lib "$ANDROID_JAR" \
  --output "$WORK/dex" "${DEX_INPUTS[@]}"
ls -lh "$WORK/dex"

echo "== 9. Package, align, sign =="
cp "$WORK/res.apk" "$WORK/app-unsigned.apk"
(cd "$WORK/dex" && zip -q "$WORK/app-unsigned.apk" classes*.dex)
(cd "$WORK/stage" && find . -type f -print0 | xargs -0 zip -q "$WORK/app-unsigned.apk" 2>/dev/null) || true
"$BT/zipalign" -f 4 "$WORK/app-unsigned.apk" "$WORK/app-aligned.apk"
PASS=$(cat "$ROOT/keystore_pass.txt")
"$BT/apksigner" sign \
  --ks "$ROOT/aqiweather-release.jks" \
  --ks-pass "pass:$PASS" --key-pass "pass:$PASS" \
  --out "$WORK/AQI_Weather.apk" "$WORK/app-aligned.apk"

echo "== 10. Verify =="
"$BT/apksigner" verify --print-certs "$WORK/AQI_Weather.apk" | head -4
"$BT/aapt2" dump badging "$WORK/AQI_Weather.apk" | head -4
unzip -l "$WORK/AQI_Weather.apk" | grep -E "classes.*dex|AndroidManifest" | head -8
mkdir -p "$ROOT/app/build/outputs/apk/release"
# v2.2: deliver as its own file; the shipped v1.0/v1.1/v1.2/v2.0/v2.1 APKs stay untouched.
cp "$WORK/AQI_Weather.apk" "$ROOT/AQI_Weather_v2.3.apk"
cp "$WORK/AQI_Weather.apk" "$ROOT/app/build/outputs/apk/release/app-release.apk"
ls -lh "$ROOT/AQI_Weather_v2.3.apk"
echo "BUILD OK"
