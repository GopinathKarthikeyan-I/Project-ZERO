#!/usr/bin/env bash
# Build without Maven/AGP resolution, using official Android SDK and Gradle 8.9's bundled Kotlin compiler.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Set ANDROID_HOME to Android SDK root}"
: "${GRADLE_HOME:?Set GRADLE_HOME to unpacked official Gradle 8.9}"
SDK="$ANDROID_HOME/platforms/android-35/android.jar"
TOOLS="$ANDROID_HOME/build-tools/35.0.0"
LIB="$GRADLE_HOME/lib"
STDLIB="$LIB/kotlin-stdlib-1.9.23.jar"
OUT="$PWD/app/build/native"
mkdir -p "$OUT/classes" "$OUT/dex"
rm -rf "$OUT/classes" "$OUT/dex"
mkdir -p "$OUT/classes" "$OUT/dex"
# Classpath includes compiler dependencies from the Gradle distribution.
java -cp "$LIB/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -jvm-target 1.8 \
  -classpath "$SDK:$STDLIB" -d "$OUT/classes" $(find app/src/main/java -name '*.kt')
rm -f "$OUT/zero-classes.jar"
(cd "$OUT/classes" && zip -qr "$OUT/zero-classes.jar" .)
"$TOOLS/d8" --release --min-api 28 --lib "$SDK" --output "$OUT/dex" "$OUT/zero-classes.jar" "$STDLIB"
"$TOOLS/aapt2" compile --dir app/src/main/res -o "$OUT/res.zip"
"$TOOLS/aapt2" link -o "$OUT/unsigned.apk" -I "$SDK" --manifest app/src/main/AndroidManifest.xml --min-sdk-version 28 --target-sdk-version 35 "$OUT/res.zip"
(cd "$OUT/dex" && zip -q "$OUT/unsigned.apk" classes*.dex)
"$TOOLS/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
KEY="${ZERO_DEBUG_KEY:-$HOME/.android/project-zero-debug.keystore}"
if [[ ! -f "$KEY" ]];then
  mkdir -p "$(dirname "$KEY")"
  keytool -genkeypair -keystore "$KEY" -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=Project ZERO Debug,O=Development,C=IN'
fi
"$TOOLS/apksigner" sign --ks "$KEY" --ks-pass pass:android --key-pass pass:android --ks-key-alias androiddebugkey --out "$OUT/Project-ZERO-debug.apk" "$OUT/aligned.apk"
"$TOOLS/apksigner" verify --verbose "$OUT/Project-ZERO-debug.apk"
"$TOOLS/aapt2" dump badging "$OUT/Project-ZERO-debug.apk" | head -12
echo "APK: $OUT/Project-ZERO-debug.apk"
