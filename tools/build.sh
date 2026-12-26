#!/usr/bin/env bash
# Rebuilds the scenario and map, then runs a crash check.
# Usage: tools/build.sh /path/to/Unciv.jar     (needs JDK 21 and unzip; Linux or macOS)
set -euo pipefail
JAR="$(cd "$(dirname "$1")" && pwd)/$(basename "$1")"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
WORK="$ROOT/tools/work"
MOD="$WORK/mods/Operation Barbarossa"
rm -rf "$WORK"; mkdir -p "$WORK/classes" "$MOD/scenarios"
javac -nowarn -cp "$JAR" -d "$WORK/classes" "$ROOT/tools/Make.java" "$ROOT/tools/Check.java"
cd "$WORK"
unzip -q "$JAR" 'jsons/*'
java -cp "classes:$JAR" Make
cp "out/scenarios/Operation Barbarossa" "$MOD/scenarios/"
java -cp "classes:$JAR" Check "mods/Operation Barbarossa/scenarios/Operation Barbarossa" 1
cp "out/scenarios/Operation Barbarossa" "$ROOT/scenarios/"
cp "out/maps/Eastern Europe 1941" "$ROOT/maps/"
echo "Done. Map preview (needs Pillow): python3 tools/draw.py tools/work/out/tiles.csv preview.png"
