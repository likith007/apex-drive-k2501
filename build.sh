#!/data/data/com.termux/files/usr/bin/bash
# Manual offline build for APEX Drive K2501 (no Gradle required).
set -euo pipefail

cd "$(dirname "$0")"

SDK="${ANDROID_SDK_ROOT:-$HOME/android-sdk}"
BT="$SDK/build-tools/34.0.0"
AJ="$SDK/platforms/android-34/android.jar"

# d8 in build-tools 34 trips over JDK 21 class attributes, so prefer JDK 17.
if [ -z "${JAVAC:-}" ]; then
  if [ -n "${PREFIX:-}" ] && [ -x "$PREFIX/lib/jvm/java-17-openjdk/bin/javac" ]; then
    JAVAC="$PREFIX/lib/jvm/java-17-openjdk/bin/javac"
  else
    JAVAC=javac
  fi
fi

OUT="APEX-Drive-K2501-2.1.2.apk"

rm -rf build
mkdir -p build/gen build/classes build/dex

"$BT/aapt2" compile --dir app/src/main/res -o build/res.zip

"$BT/aapt2" link \
  -o build/base.apk \
  -I "$AJ" \
  --manifest app/src/main/AndroidManifest.xml \
  --java build/gen \
  --min-sdk-version 29 \
  --target-sdk-version 29 \
  -A app/src/main/assets \
  build/res.zip

"$JAVAC" -source 8 -target 8 -bootclasspath "$AJ" \
  -d build/classes \
  build/gen/com/apexdrive/k2501/R.java \
  app/src/main/java/com/apexdrive/k2501/*.java

"$BT/d8" --lib "$AJ" --min-api 29 --output build/dex \
  $(find build/classes -name '*.class')

cp build/base.apk build/unsigned.apk
zip -q -j build/unsigned.apk build/dex/classes.dex

"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
"$BT/apksigner" sign \
  --ks "${KEYSTORE:-$HOME/.android/debug.keystore}" \
  --ks-pass "${KS_PASS:-pass:android}" \
  --key-pass "${KEY_PASS:-pass:android}" \
  --ks-key-alias "${KEY_ALIAS:-androiddebugkey}" \
  --out "$OUT" build/aligned.apk

"$BT/apksigner" verify --print-certs "$OUT" | head -3
ls -lh "$OUT"
