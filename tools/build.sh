#!/usr/bin/env bash
# Rebuilds the scenario and map from tools/Make.java and jsons/, then runs a crash check.
# Needs Unciv 5.0.10+. Usage: tools/build.sh /path/to/Unciv.jar     (needs JDK 21 and unzip; Linux or macOS)
set -euo pipefail
JAR="$(cd "$(dirname "$1")" && pwd)/$(basename "$1")"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
WORK="$ROOT/tools/work"
MOD="$WORK/mods/Operation Barbarossa"
rm -rf "$WORK"; mkdir -p "$WORK/classes" "$MOD/scenarios"
cp -r "$ROOT/jsons" "$ROOT/game.atlas" "$ROOT/game.png" "$MOD/"
javac -nowarn -cp "$JAR" -d "$WORK/classes" "$ROOT/tools/Make.java" "$ROOT/tools/Check.java" "$ROOT/tools/Mechanics.java"
cd "$WORK"
unzip -q "$JAR" 'jsons/*'
java -cp "classes:$JAR" Make
java -cp "classes:$JAR" Make small
for NAME in "Operation Barbarossa" "Operation Barbarossa Small"; do
  cp "out/scenarios/$NAME" "$MOD/scenarios/"
  java -cp "classes:$JAR" Check "mods/Operation Barbarossa/scenarios/$NAME" 1
  java -cp "classes:$JAR" Mechanics "mods/Operation Barbarossa/scenarios/$NAME"
  cp "out/scenarios/$NAME" "$ROOT/scenarios/"
done
cp "out/maps/Eastern Europe 1941" "out/maps/Eastern Europe 1941 Small" "$ROOT/maps/"
echo "Done. Map preview (needs Pillow): python3 tools/draw.py tools/work/out/tiles.csv preview.png"
