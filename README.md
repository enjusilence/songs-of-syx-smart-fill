# Smart Fill

Smart Fill adds terrain filters to the Songs of Syx room planner. Use the
green brush to fill a connected area or apply the same filters to any of
the nine vanilla brushes.

- **Release:** 0.5.1
- **Tested with:** Songs of Syx v0.71.96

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

## Brush preview

Both modes keep the brush outline visible even when no tiles qualify.
The green grid shows selected tiles. A gray dashed outline marks filtered
parts of the brush, and red marks terrain where the game blocks placement.

## Smart Filter with vanilla brushes

Select a vanilla brush while expanding a supported room. Click **Smart Filter**
to keep every suitable tile in its shape, including separate patches. For
example, drag a rectangle across a strip of poor soil to select fertile land
on both sides. Vanilla Fill first finds its usual area, then filters the result.

The switch starts off, including when upgrading from 0.4.0. Your saved
thresholds carry over. All vanilla brushes share the switch for the current room
category. Switching categories restores that category's setting. The green
Smart Fill brush always uses the same thresholds and requires a connected
path. Reset restores filter values and leaves the switch alone.

If the game requires a connected room, turn the switch off and draw a bridge
before confirming construction. Shrinking a room is always unfiltered.

## Green Smart Fill brush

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

Smart Fill 0.5.1 was tested on Songs of Syx v0.71.96. Automated tests cover the filter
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
- `src/brush-template`: a compile-time-only signature and two hidden subclasses.
  The mod registers a separate brush and extends the settlement's room area
  tool to filter a completed shape before preview and placement. Both templates
  ship as resources. The compile-time signature stays out of the JAR.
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
