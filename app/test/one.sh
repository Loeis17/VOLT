#!/bin/bash
# Runs only the named tests.
# ROBO: folder with the Robolectric jars (lib, dep) and copies of these tests.
# SDK_JAR: Robolectric's android-all 14 jar. Run build.sh first for build/cls.
APP=${APP:-$(cd "$(dirname "$0")/.." && pwd)}
SDK_JAR=${SDK_JAR:-/tmp/sdk/a14-robolectric-10818077.jar}
cd "${ROBO:-/tmp/robo}"; CP="lib/*:$APP/build/cls:$SDK_JAR"
javac -nowarn -proc:none -d out -cp "$CP" One.java $(find src -name '*.java') 2>&1 | grep -A3 error
timeout 200 java -Drobolectric.offline=true -Drobolectric.dependency.dir="$PWD/dep" -Dimages="$APP/test/images" -Drobolectric.usePreinstrumentedJars=false -cp "out:$CP" One "$@" 2>&1 | grep -E -A12 'PASS|FAIL'
