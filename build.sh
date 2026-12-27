#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
tools="${BUILD_TOOLS:-$sdk/build-tools/35.0.0}"
platform="${ANDROID_JAR:-$sdk/platforms/android-35/android.jar}"
export PATH="$tools:$PATH"
test -r "$platform" || { echo 'Install Android SDK Platform 35'; exit 1; }
out=build/Pararel-Clicker.apk
rm -rf build
mkdir -p build/{classes,gen,lib/arm64-v8a}
python3 -m ziglang cc -target aarch64-linux-musl -static -Os -s src/tap.c -o build/lib/arm64-v8a/libtap.so
aapt2 compile --dir res -o build/res.zip
aapt2 link -A assets -I "$platform" --manifest AndroidManifest.xml --java build/gen -o build/base.apk build/res.zip
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -source 8 -target 8 -Xlint:-options -proc:none \
  -bootclasspath "$platform:$tools/core-lambda-stubs.jar" -cp 'deps/api.jar:deps/aidl.jar:deps/provider.jar:deps/shared.jar' -d build/classes src/*.java build/gen/id/hoyoslave/holdtap/R.java
d8 --release --min-api 26 --lib "$platform" --output build deps/*.jar $(find build/classes -name '*.class')
(cd build && zip -q base.apk classes.dex lib/arm64-v8a/libtap.so)
zipalign -f 4 build/base.apk build/aligned.apk
if [[ -n "${KEYSTORE_BASE64:-}" || -n "${KEYSTORE_PASSWORD:-}" ]]; then
  : "${KEYSTORE_BASE64:?Missing KEYSTORE_BASE64}" "${KEYSTORE_PASSWORD:?Missing KEYSTORE_PASSWORD}"
  keystore=$(mktemp)
  trap 'rm -f "$keystore"' EXIT
  printf '%s' "$KEYSTORE_BASE64" | base64 --decode > "$keystore"
else
  echo "Building with a local test certificate"
  keystore=.debug.keystore
  export KEYSTORE_PASSWORD=android
  if [[ ! -f "$keystore" ]]; then
    keytool -genkeypair -keystore "$keystore" -storepass android -keypass android -alias androiddebugkey \
      -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=Android Debug,O=Android,C=US'
  fi
fi
export KEY_PASSWORD="${KEY_PASSWORD:-$KEYSTORE_PASSWORD}"
apksigner sign --ks "$keystore" --ks-pass env:KEYSTORE_PASSWORD --key-pass env:KEY_PASSWORD --out "$out" build/aligned.apk
apksigner verify --verbose --print-certs "$out"
zipalign -c 4 "$out"
unzip -tq "$out"
