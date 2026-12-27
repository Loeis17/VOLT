# jalankan hanya tes yang disebut
cd /tmp/robo; CP="lib/*:/home/user/ujitombol/build/cls:/tmp/sdk/a14-robolectric-10818077.jar"
javac -nowarn -proc:none -d out -cp "$CP" One.java $(find src -name '*.java') 2>&1 | grep -A3 error
timeout 200 java -Drobolectric.offline=true -Drobolectric.dependency.dir=/tmp/robo/dep -Drobolectric.usePreinstrumentedJars=false -cp "out:$CP" One "$@" 2>&1 | grep -E -A12 'PASS|FAIL'
