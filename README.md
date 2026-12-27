# Hypixel Bedwars Tab List Upgrade

A LabyMod 4 addon that replaces the tab list during Hypixel Bed Wars matches with a clear overview per team.

> This project is not affiliated with, endorsed by or sponsored by Hypixel, LabyMod or Mojang.

![Preview with sample data](docs/doubles.png)

*Preview rendered with sample data, not an in-game screenshot.*

## Features

- One panel per team; the layout adapts to the number of teams and players
- Bed status, remaining players and final-killed players at a glance
- Countdown to the next match phase plus the phases after it, also available as a movable HUD widget
- Optional: Bed Wars level and FKDR, with a highlight for enemies above a configurable FKDR
- Works with LabyMod's tab list interaction (hover, search, player menu)
- Outside a running Bed Wars match, LabyMod's own tab list stays untouched

## Requirements

- LabyMod 4 with its tab list enabled. Developed on Minecraft 1.8.9; other versions are untested.

## Hypixel API

Level and FKDR come from the [Hypixel Public API](https://api.hypixel.net) and are off unless an API key is set in the addon settings. Everything else works without a key.

- The addon requests only players of the match you are in, one at a time
- Results are cached locally for 12 hours, and rate limits are respected
- Players without public data, for example nicked players, simply show no stats
- No API key is included in this repository. Never commit or share your key.
- Hypixel's [API policy](https://developer.hypixel.net/policies/) does not allow entering your key into publicly available mods. The key field is meant for the developer's own registered application.

## Building

Windows with Git Bash and an installed LabyMod (its launcher must have started Minecraft 1.8.9 once). The script uses the Java runtime and API that LabyMod ships with, and runs the tests:

```
bash build.sh
```

The addon is written to `build/`. Copy the jar into the `addons` folder of your LabyMod instance and restart the game.

## Diagnostics

`/bwtab` writes the raw scoreboard and tab list to `debug.txt` in the addon's config folder. The file contains player names.
