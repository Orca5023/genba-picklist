#!/usr/bin/env bash
set -eu
: "${ANDROID_JAR:?}" "${BUILD_TOOLS:?}" "${ECJ_JAR:?}" "${KEYSTORE:?}" "${KEYSTORE_PASS:?}"
cd "$(dirname "$0")/.."
root=$PWD
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/assets" "$tmp/classes"
cp index.html core.js estimate.js catalog-csv.js ui.js "$tmp/assets/"
java -jar "$ECJ_JAR" -1.8 -proc:none -classpath "$ANDROID_JAR" -d "$tmp/classes" android/MainActivity.java
(cd "$tmp/classes" && zip -qr "$tmp/classes.jar" .)
"$BUILD_TOOLS/d8" --min-api 26 --lib "$ANDROID_JAR" --output "$tmp" "$tmp/classes.jar"
"$BUILD_TOOLS/aapt" package -f -M android/AndroidManifest.xml -I "$ANDROID_JAR" -A "$tmp/assets" -F "$tmp/base.apk"
(cd "$tmp" && zip -q base.apk classes.dex)
"$BUILD_TOOLS/zipalign" -f 4 "$tmp/base.apk" "$tmp/aligned.apk"
"$BUILD_TOOLS/apksigner" sign --ks "$KEYSTORE" --ks-pass env:KEYSTORE_PASS --out "$root/genba-v013.apk" "$tmp/aligned.apk"
"$BUILD_TOOLS/apksigner" verify "$root/genba-v013.apk"
