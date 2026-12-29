# KORNG CLIENT 5.0 — Black & Gold Edition

This update continues the existing Fabric project. It preserves the `korngclient` mod id, package, entrypoint, Minecraft 1.21.11 target, and Java 21 toolchain.

## Implemented in this source update

- Existing KORNG 4.0 HUD and settings source retained.
- Project version and artifact name updated to 5.0.0.
- `KorngModuleRegistry` adds a searchable catalog for all 21 requested modules.
- Module enable-state storage, favorites, five profile slots, theme selection, and reset defaults.
- Safe `.properties` import/export; only known module keys are imported.
- Registry/config code uses only the Java standard library.

## Module catalog

Inventory: Inventory Preview, Totem Counter, Item Counter, Armor Durability HUD, Potion Effects HUD.

Combat: Target Health, Combo Counter, Hit Counter, Combat Statistics.

Visual: Smooth Camera, Zoom, Motion Effects, Custom Particles.

Client: Config Import/Export, Custom Themes, Favorite Modules, Reset All Settings, Full Click GUI foundation, Module Search, Custom Main Menu integration foundation, Custom Font Manager integration foundation.

## Important implementation status

The module registry, search API, favorites, theme/profile state, reset logic, and configuration import/export are implemented. The Minecraft-rendered inventory preview, live totem/item counters, target/combo/hit tracking, camera/particle effects, complete interactive Click GUI, custom main-menu replacement, and custom font rendering still require version-specific Minecraft/Fabric event and rendering integration. They are listed as experimental and are not claimed as finished gameplay features.

## Registry API

- `KorngModuleRegistry.search("combat")` searches module names, categories, and descriptions.
- `setFavorite("zoom", true)` and `favorites()` manage favorites.
- `setTheme(Theme.KORNG_BLACK_GOLD)` selects the stored theme.
- `setProfile(1)` selects one of five profile slots.
- `importConfig(path)` / `exportConfig(path)` transfer `.properties` profiles.
- `resetDefaults()` restores module defaults, favorites, theme, and profile.

## Build

Minecraft 1.21.11 · Java 21 · Fabric Loader 0.18.1+ · Fabric API 0.141.3+1.21.11.

Run `gradle build` or use GitHub Actions. The JAR is written to `build/libs/`. This environment does not have Gradle installed and did not launch Minecraft, so no successful Gradle build or in-game runtime test is claimed.
