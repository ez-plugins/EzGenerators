# EzGenerators

## What is EzGenerators?

Give players upgradeable cobblestone, basalt and obsidian generators on Bukkit, Spigot, Paper or Purpur. Configure the block weights for each tier, then let players unlock tiers through the in-game menu. EzGenerators runs standalone and does not require a Skyblock core.

## Features

- **Weighted block tables:** Define materials and relative weights per tier for each generator type.
- **Upgrade menu:** Open `/generator` to browse types, costs and levels. Customize inventory layouts, icons and text in `gui.yml`.
- **Flexible progression:** Configure tier permissions, Vault money, XP points, XP levels or free upgrades. Optional PlaceholderAPI island level requirements can gate purchases.
- **Generator ownership:** Choose nearby-player, claimed-block, region or shared levels. Claims apply to individual block coordinates.
- **Mine scopes:** Configure mine profiles and restrict generation by world, cuboid or WorldGuard region.
- **Storage:** Choose file, SQLite or MySQL storage for player tiers. Restart after changing storage and back up data first.
- **Localization:** Bundled English, German, Spanish, French and Brazilian Portuguese messages, with editable translations.
- **PlaceholderAPI:** Expose purchased and accessible tiers, maximum tiers and next-tier costs.

## Gameplay preview

![Minecraft gameplay showing the generator menu and tier screens](https://raw.githubusercontent.com/ez-plugins/EzGenerators/65334edc13d9813c355fa1d0bb71c20e806622f5/listings/assets/gameplay.gif)

Recorded in Minecraft 26.4.1 on a local Paper server. Open the menu to inspect the cobblestone, basalt and obsidian tiers.

## Getting started

1. Install the plugin JAR in your server's `plugins/` folder and start the server.
2. Open `/generator` to browse the upgrade menu.
3. Edit `plugins/EzGenerators/cobblestone.yml`, `basalt.yml` and `obsidian.yml` to configure tiers.
4. Run `/generators reload` to apply configuration changes. Restart for storage changes.

Money upgrades require Vault and a registered economy provider such as EzEconomy. Without one, paid money upgrades are blocked. Free upgrades remain available. PlaceholderAPI and WorldGuard are optional integrations.

## Commands

| Command | Purpose |
| --- | --- |
| `/generator` | Open the upgrade menu |
| `/generator levels [type]` | View configured levels |
| `/generator claim`, `unclaim`, `owner` | Manage or inspect a block claim |
| `/generators inspect <player> [type]` | Inspect player tiers |
| `/generators set`, `grant`, `reset` | Modify player tiers |
| `/generators validate` | Check configuration |
| `/generators reload` | Reload configuration |

Administrative actions require permissions. See the [permissions guide](https://ez-plugins.github.io/EzGenerators/permissions/) for details.

## Compatibility and support

Targets Minecraft 1.21.x and 26.x on Bukkit, Spigot, Paper and Purpur. Paper 26.4.1 was tested with Java 25. Folia is unsupported.

[Documentation](https://ez-plugins.github.io/EzGenerators/) | [Configuration guide](https://ez-plugins.github.io/EzGenerators/configuration/) | [Source and issues](https://github.com/ez-plugins/EzGenerators)
