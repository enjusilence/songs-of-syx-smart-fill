# Smart Fill

A terrain-aware flood fill brush for Songs of Syx. Draw farms, pastures,
woodcutters, mines and fisheries over suitable terrain without painting every
tile by hand.

- **Version:** 0.3.0 (first public release)
- **Game version:** Songs of Syx v0.71.95

## Features

| Room | Filters |
| --- | --- |
| Farms and outdoor pastures | Minimum soil fertility and moisture |
| Woodcutters | Minimum forest quality and moisture |
| Mines | Any or Max ore richness, for the selected mineral |
| Fisheries | Placeable shallow water; radius only |
| Indoor farms and pastures | Optional mountain-only filter |

- Set an exact percentage with the native input prompt, or use the slider.
  Soil controls follow the game's actual fertility tiers; other percentage
  controls step by five points.

## How to use

1. Start planning a supported room.
2. Select the green Smart Fill brush in the game's brush selector.
3. Set the filters and radius.
4. Click a suitable tile.

The brush searches within a circular radius (1-55 tiles), using four-way
connectivity. Native placement restrictions and room size limits still apply.

## Manual installation

Close the game before adding a mod. Copy the `dist/Smart Fill` directory
to `%APPDATA%/songsofsyx/mods/` and select Smart Fill in the launcher. Do not overwrite
your main save. Test a new game or a copy of a save first; a changed mod list
can trigger the game's compatibility warning.

## Compatibility

This is a Java code mod. The game's normal code-mod warning is expected.
No game binaries are included.

Smart Fill was developed and player-tested against Songs of Syx v0.71.95.
The pure core tests and headless brush registration test pass against that
version. Other game versions, other code mods and all save transitions have
not been comprehensively tested.

When reporting a problem, include your exact game version, the room type
and steps to reproduce it.

## Build and tests (Windows)

Install a Java 21 JDK (a portable JDK in ignored `.tools/` works too).
Provide the local Songs of Syx game JAR, which is not distributed here.

```powershell
.\build.ps1 -GameJar 'D:\Games\Steam\steamapps\common\Songs of Syx\SongsOfSyx.jar'
```

The build compiles Java source, runs pure core tests and a headless game
brush ABI test, then produces `dist/Smart Fill/`. It does not install
the mod or start the game.

## Implementation

- `smartfill.core`: independently testable search, profile values, persistence.
- `smartfill.game`: narrow game integration.
- `src/brush-template`: compile-time-only parent signature plus an original
  brush subclass. Only the subclass bytecode is embedded as a data resource
  and defined as a hidden nestmate of the game class at runtime.
  This approach avoids replacing the original game class or shipping it.
  It depends on internal game ABI and needs checking on game updates.
- `docs/roadmap.md`: design goals and release checklist.
- `workshop/`: release artwork generator, publishing instructions and description.

The release package contains no game binaries, assets or JDK files.

## Development disclosure

This mod was developed with substantial assistance from Codex. This is a courtesy warning for anyone who wishes to avoid accidental exposure to LLM-assisted code.

## License

Original mod code by EnjuSilence is [MIT-licensed](LICENSE). Songs of Syx
and its assets remain the property of their respective owners; the game JAR
is required to build but is not distributed.
