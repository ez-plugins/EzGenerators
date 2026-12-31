# Changelog

All notable changes to EzGenerators are recorded here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.0.0/) and versions follow
[Semantic Versioning](https://semver.org/).

## [Unreleased]

## [1.0.3]

### Changed

- Build against the Spigot 1.21.1 API to support Bukkit, Spigot, Paper and Purpur server environments.
- Publish Modrinth release metadata for Minecraft 1.21.x and 26.x.

### Fixed

- Replace Paper-only nearby-player and offline-player lookup calls with Bukkit API equivalents.

## [1.0.2]

### Added

- Platform descriptions for Modrinth, Hangar and SpigotMC, with a reproducible gameplay GIF captured on Minecraft 26.4.1.
- New EzGenerators artwork and platform icon exports.

### Changed

- Refresh GitHub Pages styling and navigation to match the EzRTP documentation.
- Update listing guidance and installation examples for the standalone Paper plugin.

- Cache WorldGuard lookup methods and use player-specific nearby queries during generation.

### Fixed

- Reject invalid scope bounds and incomplete mine regions instead of allowing unintended world-wide generation.
- Respect disabled generator types when mine profiles are configured.
- Ignore non-block and air materials in generator and mine profiles.

## [1.0.1]

### Added

- Standalone Paper generator upgrades with weighted cobblestone, basalt and obsidian tables.
- Vault and EzEconomy purchases, XP costs and optional island progression requirements.
- SQLite and MySQL storage alongside the file backend.
- PlaceholderAPI expansion, permission tiers and five localized languages.
- Configurable menus with pagination and persistent generator ownership claims.
- Shared, region and nearby ownership modes.
- Administrative commands for inspecting and changing tiers and validating configuration.
- GitHub Pages documentation, CI and a tagged release workflow.
