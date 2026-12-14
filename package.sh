#!/usr/bin/env bash
# Builds the ready-to-use server bundle: dist/ModLoader-Server-v1.2.0-pre1-vgame-0.0.8-Debug.zip
set -euo pipefail
cd "$(dirname "$0")"
JAR="dist/ModLoader-v1.2.0-pre1-vgame-0.0.8-Debug-server.jar"
[ -f "$JAR" ] || ./build.sh
STAGE="$(mktemp -d)/ModLoader-Server"
mkdir -p "$STAGE/dist" "$STAGE"/{mods,plugins,server,logs,agent}
cp agent/README.txt "$STAGE/agent/"
AGENT_JAR="$(ls -t ../ModLoader-Client/dist/ModLoader-v*-client.jar 2>/dev/null | head -n 1 || true)"
[ -n "$AGENT_JAR" ] && cp "$AGENT_JAR" "$STAGE/agent/"
cp "$JAR" "$STAGE/dist/"
cp start.bat start.ps1 start.sh server.properties.yml README.md LICENSE "$STAGE/"
chmod +x "$STAGE/start.sh"
echo "Copy openvoxel-0.0.8-Debug.jar (launcher folder Game/versions/0.0.8-Debug/) here as openvoxel.jar, or set server.game-jar in server.properties.yml. / Copia openvoxel-0.0.8-Debug.jar aqui como openvoxel.jar o indica server.game-jar." > "$STAGE/server/PUT-openvoxel.jar-HERE.txt"
ZIP="$PWD/dist/ModLoader-Server-v1.2.0-pre1-vgame-0.0.8-Debug.zip"
rm -f "$ZIP"
(cd "$STAGE/.." && zip -qr "$ZIP" ModLoader-Server)
rm -rf "$(dirname "$STAGE")"
echo "Built $ZIP"
