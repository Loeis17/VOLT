#!/bin/bash
# Runs every test in AppTest.
# ROBO: folder with the Robolectric jars (lib, dep) and copies of these tests.
# SDK_JAR: Robolectric's android-all 14 jar. Run build.sh first for build/cls.
APP=${APP:-$(cd "$(dirname "$0")/.." && pwd)}
SDK_JAR=${SDK_JAR:-/tmp/sdk/a14-robolectric-10818077.jar}
cd "${ROBO:-/tmp/robo}"; CP="lib/*:$APP/build/cls"
rm -rf out; mkdir out; javac -nowarn -proc:none -d out -cp "$CP:$SDK_JAR" $(find src -name '*.java') 2>&1 | grep -A3 error
cp -r src/com out/
timeout 280 java -Drobolectric.offline=true -Drobolectric.dependency.dir="$PWD/dep" -Dimages="$APP/test/images" -Drobolectric.usePreinstrumentedJars=false -cp "out:$CP:$SDK_JAR" org.junit.runner.JUnitCore id.driveapp.ujitombol.AppTest 2>&1 | grep -v '^\s*at \(org.junit\|java\|jdk\|org.robolectric\)' | head -3000
