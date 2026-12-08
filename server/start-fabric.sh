#!/usr/bin/env bash
# Starts a FairyCraft Fabric server. Install Fabric Loader 0.16.14 for Minecraft 1.21.1 in this
# folder first (see README.md). Change memory with MIN_RAM / MAX_RAM, e.g. MAX_RAM=8G ./start-fabric.sh
set -euo pipefail
cd "$(dirname "$0")"
JAR=fabric-server-launch.jar
[ -f "$JAR" ] || JAR=$(ls fabric-server-mc.*.jar 2>/dev/null | head -n 1 || true)
if [ -z "$JAR" ] || [ ! -f "$JAR" ]; then
  echo "Fabric is not installed here. Run:"
  echo "  java -jar fabric-installer.jar server -mcversion 1.21.1 -loader 0.16.14 -downloadMinecraft"
  exit 1
fi
[ -f server.properties ] || cp server.properties.example server.properties
exec java -Xms"${MIN_RAM:-4G}" -Xmx"${MAX_RAM:-6G}" $(cat jvm-flags.txt) -jar "$JAR" nogui "$@"
