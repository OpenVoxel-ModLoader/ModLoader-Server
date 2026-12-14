#!/usr/bin/env bash
# Plain-javac build of the ModLoader server jar (core plugin + dedicated server boot). Equivalent to: ./gradlew jar
set -euo pipefail
cd "$(dirname "$0")"
VERSION="1.2.0-pre1"; GAME="0.0.8-Debug"
JAR="${OPENVOXEL_GAME_JAR:-${OPENVOXEL_SERVER_JAR:-}}"
for c in server/openvoxel.jar "server/openvoxel-$GAME.jar" "../../../Game/versions/$GAME/openvoxel-$GAME.jar"; do [ -z "$JAR" ] && [ -f "$c" ] && JAR="$c"; done
[ -n "$JAR" ] && [ -f "$JAR" ] || { echo "Game JAR not found. Set OPENVOXEL_GAME_JAR=<openvoxel-$GAME.jar> or copy it to server/openvoxel.jar" >&2; exit 1; }
OUT="dist/ModLoader-v$VERSION-vgame-$GAME-server.jar"
rm -rf build/classes && mkdir -p build/classes dist
find src/main/java -name '*.java' > build/sources.txt
javac --release 11 -encoding UTF-8 -Xlint:-options -classpath "$JAR" -d build/classes @build/sources.txt
rm build/sources.txt
cp -r src/main/resources/. build/classes/
jar --create --file "$OUT" --main-class com.happyuky7.openvoxelmoding.server.boot.ServerBoot -C build/classes .
echo "Built $OUT"
