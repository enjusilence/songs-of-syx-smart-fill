# Smart Fill

Smart Fill adds a green brush to the Songs of Syx room planner. Click a tile
to select connected ground that meets your filters.

- **Version:** 0.4.0
- **Game version:** Songs of Syx v0.71.95

## Features

| Room | Filters |
| --- | --- |
| Heavy buildings with a drawable area | Minimum foundation (0%, 33%, 50%, 67%, 100%) |
| Farms and outdoor pastures | Minimum soil fertility and moisture |
| Woodcutters | Minimum forest quality and moisture |
| Mines | Any or Max ore richness, for the selected mineral |
| Fisheries | Placeable shallow water |
| Indoor farms | Minimum moisture; optional mountain-only filter |
| Balticrawler pastures | Minimum moisture; optional mountain-only filter including a one-tile perimeter |

Soil and foundation sliders follow terrain tiers. Other percentage sliders
step by five points. You can also type a percentage with the native input prompt.

## How to use

1. Start planning a supported room.
2. Select the green Smart Fill brush in the game's brush selector.
3. Set filters where available. Use the game's brush size controls.
4. Click a suitable tile.

Smart Fill uses the native round brush sizes (1×1 to 16×16) and four-way
connectivity. Native placement restrictions and room size limits still apply.
Start on an already selected tile to extend the plan. Reset restores the
current category's filters without changing the brush size.

**Upgrading from 0.3.x** preserves your filters. The game now manages brush
size, so Smart Fill ignores saved radii. The largest brush is now 16×16.

Buildings flagged as heavy share one profile. Min. foundation includes tiles at or above
the selected whole percentage. The default is 67%. Choose 100% for the best
ground or 0% to allow all levels. Typed and saved minimums between tiers
round up to the next tier, preserving which tiles qualify.
Indoor farms and pastures retain their own filters. Fixed layouts
do not use the area brush.

For Balticrawler pastures, Mountain only can include tiles immediately outside
mountains, freeing mountain terrain for productive pasture tiles. Minimum
moisture applies to the whole selected area, including its perimeter.

## Manual installation

Close the game before adding a mod. Copy the `dist/Smart Fill` directory
to `%APPDATA%/songsofsyx/mods/` and select Smart Fill in the launcher. Do not overwrite
your main save. Test a new game or a copy of a save first; a changed mod list
can trigger the game's compatibility warning.

## Compatibility

This is a Java code mod. The game's normal code-mod warning is expected.
No game binaries are included.

Smart Fill targets Songs of Syx v0.71.95. Automated tests cover the filter
logic, brush registration and all 16 round brush sizes. Compatibility with
other versions, other code mods and all save transitions remains unverified.

When reporting a problem, include your exact game version, the room type
and steps to reproduce it.

## Build and tests (Windows)

Install a Java 21 JDK (a portable JDK in ignored `.tools/` works too).
Provide the local Songs of Syx game JAR, which is not distributed here.

```powershell
.\build.ps1 -GameJar 'D:\Games\Steam\steamapps\common\Songs of Syx\SongsOfSyx.jar'
```

The build compiles Java source, runs pure core tests and a headless game
brush ABI test with native footprint comparisons for all 16 sizes, then produces `dist/Smart Fill/`. It does not install
the mod or start the game.

Use `./build.ps1 -Dev` for a separately named development build.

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
