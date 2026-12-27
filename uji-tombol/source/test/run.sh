cd /tmp/robo; CP="lib/*:/home/user/ujitombol/build/cls"
rm -rf out; mkdir out; javac -nowarn -proc:none -d out -cp "$CP:/tmp/sdk/a14-robolectric-10818077.jar" $(find src -name '*.java') 2>&1 | grep -A3 error
cp -r src/com out/
timeout 280 java -Drobolectric.offline=true -Drobolectric.dependency.dir=/tmp/robo/dep -Drobolectric.usePreinstrumentedJars=false -cp "out:$CP:/tmp/sdk/a14-robolectric-10818077.jar" org.junit.runner.JUnitCore id.driveapp.ujitombol.AppTest 2>&1 | grep -v '^\s*at \(org.junit\|java\|jdk\|org.robolectric\)' | head -3000
