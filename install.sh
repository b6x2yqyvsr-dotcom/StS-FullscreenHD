#!/usr/bin/env bash
# Copy the built mod into the local ModTheSpire mods folder for this Mac.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
GAME_DIR="${STS_GAME_DIR:-$HOME/Library/Application Support/Steam/steamapps/common/SlayTheSpire/SlayTheSpire.app/Contents/Resources}"
JAR="$ROOT/dist/FullscreenHD.jar"
MODS_DIR="$GAME_DIR/mods"

if [[ ! -f "$JAR" ]]; then
    echo "dist/FullscreenHD.jar not found; run ./build.sh first." >&2
    exit 1
fi
if [[ ! -d "$GAME_DIR" ]]; then
    echo "Slay the Spire Resources folder not found: $GAME_DIR" >&2
    exit 1
fi

mkdir -p "$MODS_DIR"
cp -f "$JAR" "$MODS_DIR/FullscreenHD.jar"
echo "Installed: $MODS_DIR/FullscreenHD.jar"
echo "Launch Slay the Spire via 'Play with Mods', enable BaseMod + Fullscreen HD, then start the game."
