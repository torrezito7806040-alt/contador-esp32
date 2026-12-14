#!/usr/bin/env bash
set -euo pipefail
sdk="${ANDROID_HOME:?Indica la ruta del SDK}"
bt="$sdk/build-tools/35.0.0"
jar="$sdk/platforms/android-35/android.jar"
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
mkdir "$out/classes"
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -source 8 -target 8 -classpath "$jar" -d "$out/classes" android/MainActivity.java
"$bt/d8" --lib "$jar" --min-api 23 --output "$out" "$out"/classes/bo/prueba/pasos/*.class
"$bt/aapt2" link -I "$jar" --manifest android/AndroidManifest.xml -o "$out/base.apk"
(cd "$out" && zip -q base.apk classes.dex)
"$bt/zipalign" -f 4 "$out/base.apk" "$out/aligned.apk"
keytool -genkeypair -keystore "$out/test.jks" -alias prueba -keyalg RSA -keysize 2048 -validity 3650 -storepass android -keypass android -dname "CN=Sensor Test"
"$bt/apksigner" sign --ks "$out/test.jks" --ks-pass pass:android --out Sensor.apk "$out/aligned.apk"
"$bt/apksigner" verify --verbose Sensor.apk
