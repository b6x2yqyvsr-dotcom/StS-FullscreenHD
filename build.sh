#!/usr/bin/env bash
# Build FullscreenHD.jar. Requires a JDK 8+ (javac --release 8) and the game
# plus ModTheSpire/BaseMod jars for compile-time classes. No game jars are
# bundled into the output.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
GAME_DIR="${STS_GAME_DIR:-$HOME/Library/Application Support/Steam/steamapps/common/SlayTheSpire/SlayTheSpire.app/Contents/Resources}"
MTS_JAR="${MTS_JAR:-$HOME/Library/Application Support/Steam/steamapps/workshop/content/646570/1605060445/ModTheSpire.jar}"
BASEMOD_JAR="${BASEMOD_JAR:-$HOME/Library/Application Support/Steam/steamapps/workshop/content/646570/1605833019/BaseMod.jar}"
GAME_JAR="${GAME_JAR:-$GAME_DIR/desktop-1.0.jar}"
BUILD="$ROOT/build"
CLASSES="$BUILD/classes"
SOURCES="$BUILD/sources.txt"
OUT="$ROOT/dist/FullscreenHD.jar"

for f in "$GAME_JAR" "$MTS_JAR" "$BASEMOD_JAR"; do
    if [[ ! -f "$f" ]]; then
        echo "Missing compile dependency: $f" >&2
        echo "Set STS_GAME_DIR, MTS_JAR or BASEMOD_JAR and retry." >&2
        exit 1
    fi
done

if ! command -v javac >/dev/null 2>&1; then
    echo "javac was not found in PATH." >&2
    exit 1
fi

rm -rf "$BUILD"
mkdir -p "$CLASSES" "$ROOT/dist"
find "$ROOT/src/main/java" -name '*.java' | sort > "$SOURCES"

javac --release 8 -Xlint:-options -encoding UTF-8 \
    -cp "$GAME_JAR:$MTS_JAR:$BASEMOD_JAR" \
    -d "$CLASSES" \
    @"$SOURCES"

cp -R "$ROOT/src/main/resources/." "$CLASSES/"
jar cfm "$OUT" "$ROOT/manifest.mf" -C "$CLASSES" .

echo "Built: $OUT"
ls -lh "$OUT"
