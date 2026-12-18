#!/bin/bash
set -eu
cd "$(dirname "$0")"
tmp=$(mktemp -d)
sdk=${ANDROID_JAR:-$ANDROID_HOME/platforms/android-35/android.jar}
export PATH="${BUILD_TOOLS:-$ANDROID_HOME/build-tools/35.0.0}:$PATH"
apk=../downloads/caldera-v4.2.apk
mkdir "$tmp/classes"
if [ -n "${ECJ:-}" ]; then
    java -jar "$ECJ" -8 -proc:none -classpath "$sdk" -d "$tmp/classes" Main.java Arena.java TunnelMesh.java TunnelFrame.java TunnelRenderer.java Triangles.java BattleMesh.java BattleFrame.java BattleRenderer.java Kraken.java
else
    javac --release 8 -classpath "$sdk" -d "$tmp/classes" Main.java Arena.java TunnelMesh.java TunnelFrame.java TunnelRenderer.java Triangles.java BattleMesh.java BattleFrame.java BattleRenderer.java Kraken.java
fi
d8 --min-api 24 --lib "$sdk" --output "$tmp" "$tmp"/classes/fr/elotoha/caldera/*.class
aapt package -f -M AndroidManifest.xml -I "$sdk" -S res -A assets -0 ogg -0 mp3 -F "$tmp/base.apk"
(cd "$tmp" && aapt add base.apk classes.dex)
zipalign -f 4 "$tmp/base.apk" "$tmp/aligned.apk"
apksigner sign --v4-signing-enabled false --ks "$KEYSTORE" --ks-pass env:STOREPASS --out "$apk" "$tmp/aligned.apk"
apksigner verify --verbose "$apk"
