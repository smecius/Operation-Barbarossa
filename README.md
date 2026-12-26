# Operation Barbarossa: a scenario for Unciv

![Starting map](preview.png)

Eastern Europe at the start of the German invasion of the Soviet Union. You play Germany; the computer plays the Soviet Union (shown as "Russia"). Ruleset: Gods & Kings.

**Goal:** capture Moscow and keep Berlin.

|            | Germany | Soviet Union |
|------------|---------|--------------|
| Cities     | 10      | 17           |
| Units      | 53      | 48           |

## Install

Needs Unciv 5.0.9 or newer.

- **From GitHub:** in Unciv, open Mods, choose "Download mod from URL" and paste this repository's address.
- **By hand:** copy this folder into Unciv's `mods` folder (Android: `Android/data/com.unciv.app/files/mods`).

Then start a new game, set **Map Type** to **Scenario** and pick **Operation Barbarossa**.

## Status

- Loads and runs without crashing in an automated test without a screen (Unciv 5.0.9). Not yet checked in the game's interface.
- Balance has not been tuned.

## Simplifications

- Germany's allies are folded into Germany.
- No winter effect.
- The calendar is only approximately 1941.

## Project layout

    scenarios/   the scenario (a saved game)
    maps/        the map on its own
    preview.png  picture of the starting position
    tools/       source that generates the scenario

## Rebuild

Edit cities, armies or terrain in `tools/Make.java`, then run:

    tools/build.sh /path/to/Unciv.jar

Get `Unciv.jar` from the [Unciv releases page](https://github.com/yairm210/Unciv/releases).
