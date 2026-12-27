# Changelog

## 1.1.0 — 2026-12-26

### Added
- Character-select background enhancement: images below 2560×1600 are resampled in memory with bicubic filtering and mild sharpening, then drawn at 2560×1600 in the original 1920×1200 layout rectangle.
- Second config panel toggle: "角色选择立绘增强（2560×1600）".
- LRU cache for enhanced select textures (max 4 entries, ~64 MB).
- Support for reading character-select sources from game/mod files exposed through classpath handles and from `PixmapTextureData`.
- Automated base-profile character-select test (2560×1600 screenshot included in `docs/`).

### Compatibility
- Skips mods that draw their own animated character-select frames (Kaguya, LieRenTV); LieRenTV already uses 2560×1600 frames.
- Card art, combat sprites, camp scenes, event art and UI icons are intentionally out of scope for 1.1.0.

## 1.0.0 — 2026-12-26

### Added
- Native-resolution fullscreen startup patch that works around the vanilla "Monitor resolution is lower than config" reset on Retina displays.
- Config file, in-game panel, badge, and build/install scripts.
