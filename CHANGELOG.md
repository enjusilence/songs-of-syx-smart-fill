# Changelog

## 0.5.1 — Brush outlines

- Keep the brush visible when every tile is filtered out, including when the starting tile blocks Smart Fill.
- Draw the native dashed outline in gray for filtered terrain and red for placement restrictions. Keep the green grid on selected tiles.
- Selection, room limits and undo behavior are unchanged.

## 0.5.0 — Smart Filter

- Filter all nine vanilla brushes while expanding a supported room. Separate patches inside the shape are eligible, even if the starting tile fails the filter.
- Smart Filter starts off and remembers your choice per room category. Existing filter values carry over. Reset keeps the switch in its current state.
- When no tiles qualify, the preview shows "No matching tiles." Clicking leaves the plan and undo history unchanged.
- The green Smart Fill brush still selects connected tiles. The game still checks room dimensions, area and final connectivity.

## 0.4.0 — Foundation filters and native brush sizes

- Use Smart Fill when drawing heavy buildings that take Foundation into account. The shared minimum defaults to 67%. Choose 0%, 33%, 50%, 67% or 100% to match the terrain.
- The round brush now matches all 16 vanilla sizes, from 1×1 to 16×16. This removes the single-tile bumps on all four sides and makes the largest sizes smaller than in 0.3.1.
- Use the game's brush controls to resize Smart Fill. Existing room filters carry over. The mod ignores old per-room radii and no longer displays Radius.
- Reset sits at the bottom right and restores only the current category's filters. Fisheries have no filters, so the panel stays hidden.

## 0.3.1

- Improved mountain-only placement for Balticrawler pastures to maximize productive mountain area. The brush can include the one-tile perimeter outside mountains, including diagonals.
- Added minimum moisture filtering for indoor farms and pastures (20% by default, including perimeter tiles).
- Migrated the previous hidden indoor moisture defaults while preserving other saved settings.
- Added isolated DEV packaging and tests for terrain boundaries, moisture, migration, and build settings.

## 0.3.0 - First public release

- A separate bounded, terrain-aware Smart Fill brush, with native preview and size controls.
- Filters for soil, moisture, forest quality and ore richness; mountain-only mode for indoor rooms.
- Soil controls snap to actual terrain fertility tiers, with exact integer entry available.
- Fisheries require no density configuration.
- Expansion can begin on an already selected blueprint tile.
- Per-production profiles, saved independently of game saves, with reset.
- Verified by 52 core checks and a headless game ABI registration test against v0.71.95; player-tested in development builds. Other versions and comprehensive compatibility are not verified.
