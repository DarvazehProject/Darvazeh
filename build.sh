#!/usr/bin/env bash
# Builds Darvazeh Android APKs (arm64-v8a + armeabi-v7a) without Gradle.
set -euo pipefail
cd "$(dirname "$0")"
APP=app
OUT=build
JDK="$HOME/workspace/android-build/jdk-17.0.21.1+2"
SDK="$HOME/workspace/android-build/sdk"
BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
export JAVA_HOME="$JDK"
export PATH="$JDK/bin:$PATH"
MIN_SDK=24

rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/compiled" "$OUT/gen"

# Resources + manifest (generates R.java)
"$BT/aapt2" compile --dir "$APP/res" -o "$OUT/compiled/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$APP/AndroidManifest.xml" \
  --min-sdk-version $MIN_SDK --target-sdk-version 34 \
  --java "$OUT/gen" \
  "$OUT/compiled/res.zip"

# Java sources
find "$APP/src" "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 17 -target 17 \
  -cp "$ANDROID_JAR" -d "$OUT/classes" @"$OUT/sources.txt"

# Dex
"$BT/d8" --lib "$ANDROID_JAR" --min-api $MIN_SDK \
  --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')

KS="aether-release.keystore"
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -alias aether \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass aether123 -keypass aether123 \
    -dname "CN=Darvazeh, O=DarvazehProject, C=IR" >/dev/null 2>&1
fi

build_abi() {
  local abi="$1" out_name="$2"
  cp "$OUT/base.apk" "$OUT/unsigned-$abi.apk"
  python3 - "$abi" <<'PY'
import zipfile, os, sys
abi = sys.argv[1]
apk = f"build/unsigned-{abi}.apk"
with zipfile.ZipFile(apk, "a") as z:
    z.write("build/dex/classes.dex", "classes.dex",
            compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
    for name in sorted(os.listdir(f"app/jniLibs/{abi}")):
        if name.endswith(".so"):
            # Stored (not deflated) so native libs can be extracted/mapped directly.
            z.write(f"app/jniLibs/{abi}/{name}", f"lib/{abi}/{name}",
                    compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
PY
  "$BT/zipalign" -f -p 4 "$OUT/unsigned-$abi.apk" "$OUT/aligned-$abi.apk"
  "$BT/apksigner" sign --ks "$KS" --ks-pass pass:aether123 \
    --key-pass pass:aether123 --out "$out_name" "$OUT/aligned-$abi.apk"
  "$BT/apksigner" verify --verbose "$out_name" | head -3
  "$BT/aapt2" dump badging "$out_name" | grep -E "package:|sdkVersion|native-code|application-label:" || true
  ls -la "$out_name"
}

build_abi arm64-v8a Darvazeh-1.0.0-arm64-v8a.apk
build_abi armeabi-v7a Darvazeh-1.0.0-armeabi-v7a.apk
