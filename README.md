# Operation Barbarossa: a scenario for Unciv

![Starting map](preview.png)

Eastern Europe, 1941, on a 92 x 68 map. You play Germany; the computer plays the Soviet Union (shown as "Russia").

**Goal:** capture the Moscow capital district and keep the Berlin one.

## Cities are districts

Big cities are clusters of small cities. Each does one job. They do not grow and cannot be razed.

| District | What it does |
|----------|--------------|
| Barracks | builds infantry and machine guns |
| Tank Works | builds tanks |
| Aircraft Works | builds fighters and bombers |
| Arsenal | builds artillery, anti-tank and anti-aircraft guns |
| Shipyard | builds ships |
| Airfield | holds extra aircraft |
| Oil Field | provides oil |
| Town | gold; builds workers and medical trucks |
| Laboratory | science |
| Ammunition Works | 3 ammunition per turn |
| Rail Station | a little gold, at a rail junction |
| Fortress | hard to take |
| Bridge | the only way across a major river; no yields |

Land units cannot embark, so hold the bridges.

**When you capture a district, choose Annex** so that it can build for you.

## Rules

- **Railways** run only on the main lines; other links are roads.
- **Ammunition** is stockpiled. Artillery uses 1 per fight (also when it is attacked) and cannot attack with none left.
- **Medical Truck:** units next to it heal 15 more HP.
- **Research** (from Laboratories) unlocks upgrades with about +15 strength: Medium and Panther tanks (+1 movement), Heavy Howitzer (+1 range), Assault Infantry, better aircraft, Heavy Anti-Tank Gun.
- **Doctrines** are bought with culture, which comes only from combat. Choose one of Mobile Warfare, Mass Assault or Superior Firepower.
- Happiness and unit supply never limit you.

## Install

Needs Unciv 5.0.9 or newer.

- **From GitHub:** in Unciv, open Mods, choose "Download mod from URL" and paste this repository's address. Keep the repository name `Operation-Barbarossa`.
- **By hand:** copy this folder into Unciv's `mods` folder and name it exactly `Operation Barbarossa` (Android: `Android/data/com.unciv.app/files/mods`).

Then start a new game, set **Map Type** to **Scenario** and pick **Operation Barbarossa**.

## Status

- Loads and runs without crashing in an automated test without a screen (Unciv 5.0.9). Not yet checked in the game's interface.
- Balance has not been tuned. The Soviets build many units, and computer turns get longer as they do.
- The computer player keeps captured enemy districts as puppets, so they do not build units for it.
- New units, districts and doctrines reuse Unciv's own pictures; doctrines may show none.
- No winter. Germany's allies are folded into Germany. The calendar is only approximately 1941.

## Project layout

    jsons/       the scenario's ruleset (districts, units, research, doctrines)
    game.atlas   list of pictures for the new units (with game.png)
    scenarios/   the scenario (a saved game)
    maps/        the map on its own
    preview.png  picture of the starting position
    tools/       source that generates all of the above

## Rebuild

Cities, armies, rivers and bridges are in `tools/Make.java`:

    tools/build.sh /path/to/Unciv.jar

To change the rules, edit `tools/ruleset.py` and regenerate `jsons/` first (`pip install json5`):

    python3 tools/ruleset.py "<folder of Gods & Kings json files from Unciv.jar>" jsons

`tools/art.py` rebuilds `game.atlas` and `game.png` (needs Pillow and the picture atlases unpacked from `Unciv.jar`):

    python3 tools/art.py <folder with the unpacked atlases> .

Get `Unciv.jar` from the [Unciv releases page](https://github.com/yairm210/Unciv/releases).

## Credits

The files in `jsons/` are adapted from [Unciv](https://github.com/yairm210/Unciv)'s Gods & Kings rules, and the pictures in `game.png` are copied from Unciv under new names. See that project for its license (MPL-2.0) and artist credits.
