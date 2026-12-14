#!/usr/bin/env bash
# Generates the Javadoc of the whole server (plugin API first, then internals) into dist/javadoc.
set -euo pipefail
cd "$(dirname "$0")"
GAME="0.0.8-Debug"
JAR="${OPENVOXEL_GAME_JAR:-${OPENVOXEL_SERVER_JAR:-}}"
for c in server/openvoxel.jar "server/openvoxel-$GAME.jar" "../../../Game/versions/$GAME/openvoxel-$GAME.jar"; do [ -z "$JAR" ] && [ -f "$c" ] && JAR="$c"; done
[ -n "$JAR" ] && [ -f "$JAR" ] || { echo "Game JAR not found; set OPENVOXEL_GAME_JAR." >&2; exit 1; }
rm -rf dist/javadoc
javadoc --release 11 -quiet -Xdoclint:none -encoding UTF-8 -charset UTF-8 -windowtitle "OpenVoxel ModLoader server 1.2.1" \
  -doctitle "OpenVoxel ModLoader server 1.2.1 (game 0.0.8-Debug)" -sourcepath src/main/java -classpath "$JAR" \
  -link https://docs.oracle.com/en/java/javase/11/docs/api/ -d dist/javadoc \
  -overview src/main/javadoc/overview.html -subpackages com.happyuky7.openvoxelmoding.server -group "Plugin API" "com.happyuky7.openvoxelmoding.server.api:com.happyuky7.openvoxelmoding.server.permissions" -group "Internals" "com.happyuky7.openvoxelmoding.server.*"
echo "Javadoc in dist/javadoc"
