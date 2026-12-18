#!/bin/bash
# Monta o APK direto com as ferramentas do Android SDK (sem Gradle).
set -euo pipefail
D=$(cd "$(dirname "$0")" && pwd); SDK=${ANDROID_HOME:-/opt/android-sdk}; BT=$SDK/build-tools/35.0.0; JAR=$SDK/platforms/android-34/android.jar
O=$D/out; rm -rf "$O"; mkdir -p "$O"/{gen,classes,dex}
"$D/build-www.sh"
sed 's#<manifest xmlns:android="http://schemas.android.com/apk/res/android">#<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="app.meuamor.meupet">#' "$D/app/src/main/AndroidManifest.xml" > "$O/AndroidManifest.xml"
"$BT/aapt2" compile --dir "$D/app/src/main/res" -o "$O/res.zip"
VC=$(cat "$D/versionCode" 2>/dev/null || echo 1)
"$BT/aapt2" link -o "$O/base.apk" -I "$JAR" --manifest "$O/AndroidManifest.xml" --java "$O/gen" \
  --min-sdk-version 26 --target-sdk-version 34 --version-code "$VC" --version-name "1.$VC" -A "$D/app/src/main/assets" "$O/res.zip"
javac -nowarn -source 11 -target 11 -encoding UTF-8 -classpath "$JAR" -d "$O/classes" $(find "$D/app/src/main/java" "$O/gen" -name '*.java') 2>&1 | grep -v "^warning\|bootstrap\|^1 warning" || true
"$BT/d8" --release --min-api 26 --lib "$JAR" --output "$O/dex" $(find "$O/classes" -name '*.class')
cp "$O/base.apk" "$O/unsigned.apk"; (cd "$O/dex" && zip -q -j "$O/unsigned.apk" classes.dex)
"$BT/zipalign" -f -p 4 "$O/unsigned.apk" "$O/aligned.apk"
"$BT/apksigner" sign --ks "$D/meupet.keystore" --ks-pass pass:meuamormeupet --key-pass pass:meuamormeupet --out "$D/../MeuAmorMeuPet.apk" "$O/aligned.apk"
"$BT/apksigner" verify --print-certs "$D/../MeuAmorMeuPet.apk" | head -3
ls -la "$D/../MeuAmorMeuPet.apk"
