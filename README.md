# Hypixel Bedwars Tab List Upgrade

A LabyMod 4 addon that replaces the tab list during Hypixel Bed Wars matches with a clear overview per team.

> This project is not affiliated with, endorsed by or sponsored by Hypixel, LabyMod or Mojang.

![Preview with sample data](docs/doubles.png)

*Preview rendered with sample data, not an in-game screenshot.*

## Features

- One panel per team; the layout adapts to the number of teams and players
- Bed status, remaining players and final-killed players at a glance
- Health of every player, as Hypixel shows it in the tab list or below names
- Countdown to the next match phase plus the phases after it, also available as a movable HUD widget
- Optional, with your own API key: Bed Wars level and FKDR, with a highlight for enemies above a configurable FKDR
- Works with LabyMod's tab list interaction (hover, search, player menu)
- Outside a running Bed Wars match, LabyMod's own tab list stays untouched

## Requirements

- LabyMod 4 with its tab list enabled. Developed on Minecraft 1.8.9; other versions are untested.

## Hypixel API key (Optional)

Level and FKDR come from the [Hypixel Public API](https://api.hypixel.net). **Every user needs their own API key**; none is included in the addon or this repository. Everything else works without a key.

1. Create your own application on [developer.hypixel.net](https://developer.hypixel.net) and copy its key.
2. Paste it into **Hypixel API key** in the addon settings.

> Hypixel's [API policy](https://developer.hypixel.net/policies/) says not to enter keys into publicly available mods. Unless Hypixel has approved this setup, using a key here is at your own risk.

How the addon handles your key:

- It is always masked in the settings, cannot be revealed and cannot be copied or cut from the field
- The addon sends it only to `api.hypixel.net` and never writes it to the chat or to `debug.txt`
- It is stored unencrypted in the addon's local config file, so do not share that file

How the addon uses the API:

- It requests only players of the match you are in, one at a time
- Results are cached locally for 12 hours, and rate limits are respected
- Players without public data, for example nicked players, simply show no stats

## Building

Windows with Git Bash and an installed LabyMod (its launcher must have started Minecraft 1.8.9 once). The script uses the Java runtime and API that LabyMod ships with, and runs the tests:

```
bash build.sh
```

The addon is written to `build/`. Copy the jar into the `addons` folder of your LabyMod instance and restart the game.

## Diagnostics

`/bwtab` writes the raw scoreboard and tab list to `debug.txt` in the addon's config folder. The addon also writes it on its own if no health values arrive during a match. The file stays on your computer and contains player names.
