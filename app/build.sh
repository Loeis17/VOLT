#!/bin/bash
# Builds without Gradle: needs javac, aapt, dalvik-exchange, zipalign, apksigner.
# ANDROID_JAR = android.jar API 34 (or robolectric android-all 14).
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?set ANDROID_JAR}"
KS=${KEYSTORE:-uji.keystore}
# Key password from KS_PASS, or from a <key>.pass file (not in the repo).
if [ -z "${KS_PASS:-}" ] && [ -f "$KS.pass" ]; then KS_PASS=$(cat "$KS.pass"); fi
: "${KS_PASS:?set KS_PASS or create $KS.pass}"
export KS_PASS
rm -rf build && mkdir -p build/gen build/cls build/t
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -A assets -I "$ANDROID_JAR" -F build/u.apk -0 wav
javac -nowarn --release 8 -encoding UTF-8 -cp "$ANDROID_JAR" -d build/cls $(find src build/gen -name '*.java')
javac -nowarn -encoding UTF-8 -cp build/cls -d build/t test/GestureTest.java test/ChatTextTest.java test/PhoneTest.java
java -cp build/cls:build/t id.driveapp.ujitombol.GestureTest
java -cp build/cls:build/t id.driveapp.ujitombol.ChatTextTest
java -cp build/cls:build/t id.driveapp.ujitombol.PhoneTest
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/cls
(cd build && aapt add u.apk classes.dex >/dev/null)
zipalign -f 4 build/u.apk build/a.apk
[ -f "$KS" ] || keytool -genkeypair -keystore "$KS" -storepass:env KS_PASS -alias uji -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Uji Tombol"
apksigner sign --ks "$KS" --ks-pass env:KS_PASS --out build/volt.apk build/a.apk
apksigner verify --verbose --min-sdk-version 26 build/volt.apk | head -5
