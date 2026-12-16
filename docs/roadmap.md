# Smart Fill - development roadmap

Target: Songs of Syx v0.71.95 / Java 21.

## Milestone 0.2
- Native separate Smart Fill brush; vanilla Fill untouched.
- Use game's GROW / SHRINK bindings (Q/E by default), native mouse-wheel and +/-.
- Circular radius, cardinal connectivity, native preview and placement.
- Farm, mine, pasture, woodcutter and fishery policies separated from the search.
- Native controls for filters; store one profile per production family independently of saves.

## Before release
- Test in an actual running game: first placement, resize, expand, undo, change brush, save/load, old saves, no-room selection, UI at multiple scales.
- Measure and tune large previews; invalidate on mouse/radius/filter/blueprint/terrain changes.
- Compatibility checks: vanilla Fill, other mods, world editor, room reconstruction.
- README, screenshots, release changelog, Steam Workshop.
- No vanilla game files, assets or JDK binaries published.

## Design constraints
- Search only orthogonal connected suitable cells within radius.
- Game remains authoritative for placement and room limits.
- No automatic room confirmation and no automatic furnishing.
- Strict filters on new cells; poor cells can be added manually with ordinary brushes. Already selected blueprint cells may act as anchors and bridges.
- Stable save behavior; settings stored outside save data.

