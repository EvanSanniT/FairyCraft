#!/usr/bin/env bash
# Starts a FairyCraft NeoForge server. Run the NeoForge 21.1.268 installer with --installServer
# in this folder first. Change memory with MIN_RAM / MAX_RAM, e.g. MAX_RAM=8G ./start-neoforge.sh
set -euo pipefail
cd "$(dirname "$0")"
NEOFORGE_VERSION="${NEOFORGE_VERSION:-21.1.268}"
ARGS="libraries/net/neoforged/neoforge/$NEOFORGE_VERSION/unix_args.txt"
if [ ! -f "$ARGS" ]; then
  echo "NeoForge $NEOFORGE_VERSION is not installed here. Run:"
  echo "  java -jar neoforge-$NEOFORGE_VERSION-installer.jar --installServer"
  exit 1
fi
./fetch-mods.sh
[ -f server.properties ] || cp server.properties.example server.properties
exec java -Xms"${MIN_RAM:-4G}" -Xmx"${MAX_RAM:-6G}" $(cat jvm-flags.txt) @"$ARGS" nogui "$@"
