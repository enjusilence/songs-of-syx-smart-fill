# Changelog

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
