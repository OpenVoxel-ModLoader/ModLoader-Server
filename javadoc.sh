#!/usr/bin/env bash
# Generates the plugin API Javadoc (packages api + permissions) into dist/javadoc.
set -euo pipefail
cd "$(dirname "$0")"
GAME="0.0.8-Debug"
JAR="${OPENVOXEL_GAME_JAR:-${OPENVOXEL_SERVER_JAR:-}}"
for c in server/openvoxel.jar "server/openvoxel-$GAME.jar" "../../../Game/versions/$GAME/openvoxel-$GAME.jar"; do [ -z "$JAR" ] && [ -f "$c" ] && JAR="$c"; done
[ -n "$JAR" ] && [ -f "$JAR" ] || { echo "Game JAR not found; set OPENVOXEL_GAME_JAR." >&2; exit 1; }
rm -rf dist/javadoc
javadoc --release 11 -quiet -Xdoclint:none -encoding UTF-8 -charset UTF-8 -windowtitle "OpenVoxel ModLoader server API" \
  -doctitle "OpenVoxel ModLoader server API" -sourcepath src/main/java -classpath "$JAR" \
  -link https://docs.oracle.com/en/java/javase/11/docs/api/ -d dist/javadoc \
  com.happyuky7.openvoxelmoding.server.api com.happyuky7.openvoxelmoding.server.permissions
echo "Javadoc in dist/javadoc"
