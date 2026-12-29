#!/usr/bin/env bash
# Manual Android build (no Gradle): aapt2 -> javac -> d8 -> zipalign -> apksigner
# Requires a JDK and an Android SDK (build-tools + platform API 37); set
# JAVA_HOME / ANDROID_HOME, or drop them under tools/jdk and tools/android-sdk.
set -euo pipefail
cd "$(dirname "$0")"

# Uses $JAVA_HOME / $ANDROID_HOME when set; falls back to a local tools/
# directory (tools/jdk + tools/android-sdk) if present.
if [ -z "${JAVA_HOME:-}" ] && [ -d "$PWD/tools/jdk" ]; then
    export JAVA_HOME="$PWD/tools/jdk"
fi
[ -n "${JAVA_HOME:-}" ] && export PATH="$JAVA_HOME/bin:$PATH"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$PWD/tools/android-sdk}}"
# Pick the newest installed build-tools / platform if the pinned ones are absent.
BT="$SDK/build-tools/android-37.0"
[ -d "$BT" ] || BT="$(ls -d "$SDK"/build-tools/*/ 2>/dev/null | sort -V | tail -1)"
ANDROID_JAR="$SDK/platforms/android-37.2/android.jar"
[ -f "$ANDROID_JAR" ] || ANDROID_JAR="$(ls "$SDK"/platforms/*/android.jar 2>/dev/null | sort -V | tail -1)"
if [ -z "${BT:-}" ] || [ -z "${ANDROID_JAR:-}" ]; then
    echo "Android SDK not found. Set ANDROID_HOME to an SDK with build-tools and a platform (API 37)." >&2
    exit 1
fi
SRC=app/src/main
OUT=build
rm -rf "$OUT"
mkdir -p "$OUT/compiled-res" "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "== aapt2 compile =="
"$BT/aapt2" compile --dir "$SRC/res" -o "$OUT/compiled-res/res.zip"

echo "== aapt2 link =="
"$BT/aapt2" link \
    -o "$OUT/cleartune-unsigned.apk" \
    -I "$ANDROID_JAR" \
    --manifest "$SRC/AndroidManifest.xml" \
    --java "$OUT/gen" \
    --min-sdk-version 26 \
    --target-sdk-version 37 \
    --version-code 21 \
    --version-name 1.7.0-modern \
    "$OUT/compiled-res/res.zip"

echo "== javac =="
find "$SRC/java" "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -source 8 -target 8 -nowarn \
    -bootclasspath "$ANDROID_JAR" \
    -d "$OUT/classes" \
    @"$OUT/sources.txt"

echo "== d8 =="
"$BT/d8" --release --min-api 26 --lib "$ANDROID_JAR" \
    --output "$OUT/dex" \
    $(find "$OUT/classes" -name '*.class')

echo "== package =="
cp "$OUT/cleartune-unsigned.apk" "$OUT/cleartune-unaligned.apk"
(cd "$OUT/dex" && zip -q ../cleartune-unaligned.apk classes.dex)
"$BT/zipalign" -f -p 4 "$OUT/cleartune-unaligned.apk" "$OUT/cleartune-aligned.apk"

echo "== sign =="
if [ ! -f cleartune.keystore ]; then
    keytool -genkeypair -keystore cleartune.keystore -alias cleartune \
        -keyalg RSA -keysize 2048 -validity 10000 \
        -storepass cleartune -keypass cleartune \
        -dname "CN=Cleartune Modernized, O=Personal rebuild"
fi
"$BT/apksigner" sign \
    --ks cleartune.keystore --ks-pass pass:cleartune --key-pass pass:cleartune \
    --out "$OUT/Cleartune-1.7.0-modern.apk" \
    "$OUT/cleartune-aligned.apk"

echo "== verify =="
"$BT/apksigner" verify --verbose "$OUT/Cleartune-1.7.0-modern.apk"
"$BT/zipalign" -c -v 4 "$OUT/Cleartune-1.7.0-modern.apk" | tail -1
"$BT/aapt2" dump badging "$OUT/Cleartune-1.7.0-modern.apk" | head -8
ls -lh "$OUT/Cleartune-1.7.0-modern.apk"
