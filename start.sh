#!/usr/bin/env bash
# OpenVoxel ModLoader - dedicated server launcher (Linux/macOS). Console input stays attached.
# Runs the game's GameServer headless (game 0.0.8-Debug has no server jar of its own) through the ModLoader boot.
set -uo pipefail
cd "$(dirname "$0")"
VERSION="1.2.0-pre1"; GAME="0.0.8-Debug"
cfg() { awk -v sec="$1" -v key="$2" '
  /^[^ #][^:]*:[ ]*$/ { s=$1; sub(":","",s); next }
  /^  [a-z-]+:/ { k=$1; sub(":","",k); if (s==sec && k==key) { $1=""; sub(/^ +/,""); gsub(/^["'"'"']|["'"'"']$/,""); print; exit } }' server.properties.yml; }
mkdir -p mods plugins logs crash-reports dist
# Game jar (openvoxel-0.0.8-Debug.jar)
JAR="$(cfg server game-jar)"; [ -z "$JAR" ] && JAR="$(cfg server jar)"
case "$JAR" in ""|/*) ;; *) JAR="$PWD/$JAR";; esac
[ -z "$JAR" ] && JAR="${OPENVOXEL_GAME_JAR:-}"
for c in server/openvoxel.jar "server/openvoxel-$GAME.jar" "../../../Game/versions/$GAME/openvoxel-$GAME.jar"; do [ -z "$JAR" ] && [ -f "$c" ] && JAR="$PWD/$c"; done
if [ -z "$JAR" ] || [ ! -f "$JAR" ]; then
  echo "EN: Game jar not found. Set server.game-jar in server.properties.yml to openvoxel-$GAME.jar (launcher folder Game/versions/$GAME/) or copy it to server/openvoxel.jar." >&2
  echo "ES: No se encontró el jar del juego. Pon en server.game-jar de server.properties.yml la ruta de openvoxel-$GAME.jar (carpeta del launcher Game/versions/$GAME/) o cópialo a server/openvoxel.jar." >&2
  exit 1
fi
# ModLoader server jar (core plugin + boot). It runs from the classpath, not from plugins/.
CORE="dist/ModLoader-v$VERSION-vgame-$GAME-server.jar"
[ -f "$CORE" ] || OPENVOXEL_GAME_JAR="$JAR" ./build.sh || exit 1
rm -f plugins/ModLoader-v*-server.jar
# mods/: server plugins (plugin.yml -> copied to plugins/) and ModLoader mods (read by the agent for native blocks)
has_entry() { if command -v unzip >/dev/null 2>&1; then unzip -l "$1" 2>/dev/null | grep -q " $2$"; else jar tf "$1" 2>/dev/null | grep -qx "$2"; fi; }
if [ "$(cfg runtime auto-deploy-mods)" = "true" ]; then
  for j in mods/*.jar; do [ -f "$j" ] || continue; has_entry "$j" plugin.yml && cp -f "$j" plugins/; done
fi
# Java: auto = the game's Java 11 next to the launcher, else java from PATH
JAVA="$(cfg jvm java)"
if [ -z "$JAVA" ] || [ "$JAVA" = "auto" ]; then
  JAVA=java; [ -x "../../../Game/runtime/jre-11/bin/java" ] && JAVA="../../../Game/runtime/jre-11/bin/java"
fi
ARGS=(-Xms"$(cfg jvm min-memory)" -Xmx"$(cfg jvm max-memory)")
[ "$(cfg jvm use-g1gc)" = "true" ] && ARGS+=(-XX:+UseG1GC)
AGENT="${OPENVOXEL_MODLOADER_AGENT:-$(ls -t agent/ModLoader-v*-client.jar 2>/dev/null | head -n 1)}"
if [ -n "$AGENT" ] && [ -f "$AGENT" ]; then ARGS+=("-javaagent:$AGENT=server"); echo "ModLoader agent: $AGENT (native blocks enabled)"; else echo "ModLoader agent not found in agent/ - native mod blocks are disabled (plugins still work)."; fi
CP="$JAR:$PWD/$CORE"
case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) CP="$(cygpath -w "$JAR");$(cygpath -w "$PWD/$CORE")";; esac   # Git Bash on Windows runs a Windows JVM
ARGS+=(-cp "$CP" com.happyuky7.openvoxelmoding.server.boot.ServerBoot "$@")
echo "OpenVoxel ModLoader $VERSION server (game $GAME) - output is shown here and saved to logs/latest.log"
echo "Console: help, say <msg>, players, kick <name>, save, stop   |   Consola: help, say <msg>, players, kick <nombre>, save, stop"
"$JAVA" "${ARGS[@]}" 2>&1 | tee logs/latest.log
CODE=${PIPESTATUS[0]}
[ "$CODE" != "0" ] && [ "$(cfg runtime crash-reports)" = "true" ] && printf 'Exit code: %s\nSee: logs/latest.log\n' "$CODE" > crash-reports/latest-crash.txt
exit "$CODE"
