# EvergreenHUD preview-disable build

The optimized test build removes the Player Preview HUD factory registration and offscreen renderer initialization. The FPS HUD remains configured to update every frame. The NeoForge manual bridge validates Armor and FPS providers only; Player Preview is intentionally not registered.
