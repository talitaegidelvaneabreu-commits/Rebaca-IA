#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "$SDK" ]; then echo "Android SDK ausente"; exit 1; fi
BUILD_TOOLS="$(find "$SDK/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)"
if [ -z "$BUILD_TOOLS" ]; then echo "Build tools ausentes"; exit 1; fi
PLATFORM="$SDK/platforms/android-35"
if [ ! -f "$PLATFORM/android.jar" ]; then echo "Instale Android SDK platform 35"; exit 1; fi
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/assets" "$TMP/classes" "$TMP/dex" "$ROOT/dist"
cp "$ROOT/Rebeca-Villa-Europa.html" "$TMP/assets/index.html"
javac -source 8 -target 8 -bootclasspath "$PLATFORM/android.jar" -d "$TMP/classes" "$ROOT/android/MainActivity.java"
jar cf "$TMP/classes.jar" -C "$TMP/classes" .
"$BUILD_TOOLS/d8" --min-api 23 --lib "$PLATFORM/android.jar" --output "$TMP/dex" "$TMP/classes.jar"
"$BUILD_TOOLS/aapt2" link -I "$PLATFORM/android.jar" --manifest "$ROOT/android/AndroidManifest.xml" -A "$TMP/assets" -o "$TMP/base.apk"
(cd "$TMP/dex"; zip -q "$TMP/base.apk" classes.dex)
"$BUILD_TOOLS/zipalign" -f 4 "$TMP/base.apk" "$TMP/aligned.apk"
# Chave descartável apenas para a prévia de testes, não para distribuição de produção.
keytool -genkeypair -keystore "$TMP/preview.jks" -storepass android -keypass android -alias preview -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Rebeca Preview" >/dev/null 2>&1
"$BUILD_TOOLS/apksigner" sign --ks "$TMP/preview.jks" --ks-pass pass:android --key-pass pass:android --out "$ROOT/dist/Rebeca-2027-preview.apk" "$TMP/aligned.apk"
"$BUILD_TOOLS/apksigner" verify --verbose "$ROOT/dist/Rebeca-2027-preview.apk"
unzip -t "$ROOT/dist/Rebeca-2027-preview.apk"
