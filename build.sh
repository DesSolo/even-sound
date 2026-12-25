#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
sdk="${ANDROID_HOME:-$HOME/Android/Sdk}"
bt="$sdk/build-tools/36.0.0"
api="$sdk/platforms/android-36/android.jar"
export PATH="${JAVA_HOME:?Set JAVA_HOME to JDK 21}/bin:$PATH"
mkdir -p build/res/drawable-xhdpi build/classes
magick -size 320x180 xc:'#103447' -stroke '#69ebd1' -strokewidth 8 \
  -draw 'line 100,53 100,73 line 120,40 120,86 line 140,27 140,99 line 160,45 160,81 line 180,34 180,92 line 200,44 200,82 line 220,53 220,73' \
  -stroke none -fill white -gravity center -font "$(fc-match sans -f '%{file}')" -pointsize 31 \
  -annotate +0+45 'Ровный звук' build/res/drawable-xhdpi/banner.png
"$bt/aapt2" compile --dir res -o build/res.zip
"$bt/aapt2" compile --dir build/res -o build/art.zip
"$bt/aapt2" link -I "$api" --manifest AndroidManifest.xml -o build/base.apk build/res.zip build/art.zip
javac -encoding UTF-8 --release 8 -classpath "$api" -d build/classes src/*.java
"$bt/d8" --min-api 28 --lib "$api" --output build build/classes/lan/home/tvlevel/*.class
zip -qj build/base.apk build/classes.dex
"$bt/zipalign" -f 4 build/base.apk build/aligned.apk
keydir="${XDG_DATA_HOME:-$HOME/.local/share}/tv-level"
mkdir -p -m 700 "$keydir"
if [[ ! -e "$keydir/signing.p12" ]]; then
    (umask 077
     openssl rand -hex 32 > "$keydir/pass"
     keytool -genkeypair -alias tvlevel -keystore "$keydir/signing.p12" -storepass:file "$keydir/pass" \
       -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=TV Level")
fi
"$bt/apksigner" sign --ks "$keydir/signing.p12" --ks-pass "file:$keydir/pass" \
  --v4-signing-enabled false --out TvLevel.apk build/aligned.apk
"$bt/apksigner" verify --verbose TvLevel.apk
