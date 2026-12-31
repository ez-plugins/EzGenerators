# Progression and integrations

## Storage

Set `storage.type` in `config.yml` to `sqlite` and restart. Levels are stored in `plugins/EzGenerators/generators.db`. The default is `file`. MySQL remains available with `storage.type: mysql` and the connection settings in `mysql.yml`. Legacy `mysql.enabled` is honored. Changing storage does not migrate existing data. Back up your data before switching.

## Permissions and purchases

Configure individual tiers in `progression.yml`. Types are `cobble`, `basalt`, and `obsidian`. Tier 1 is always available. Unconfigured tiers use the cost from the generator's YAML file and Vault money.

```yaml
permission-grants-tiers: false
island:
  placeholder: "%Level_bskyblock_island_level_raw%"
tiers:
  cobble:
    2:
      permission: ezgenerators.tier.cobble.2
      currency: xp
      amount: 100
      island-minimum: 50
    3:
      currency: xp-levels
      amount: 5
    4:
      currency: none
      island-minimum: 1000
```

Currencies are `money`, `xp` (experience points), `xp-levels` (whole levels), and `none`. Requirements are checked before any payment. Permissions gate both upgrades and active tiers. With `permission-grants-tiers: true`, consecutive tiers with explicit permissions are granted automatically without payment or island checks. Use this only for ranks intended to bypass purchase requirements. Revoking a permission removes access to that tier and subsequent tiers.

## Island progression

Install PlaceholderAPI and an island plugin that exposes numeric progression. For BentoBox, install the Level addon and use its raw placeholder, replacing `bskyblock` with the actual game mode identifier. The example uses the player's island level, including when the player is visiting elsewhere. Island levels are requirements and are never deducted. Missing, unresolved, formatted or nonnumeric values prevent a required upgrade. Other island plugins can be used if their PlaceholderAPI expansion exposes a numeric value. Ensure the provider returns the intended player's island level.

See [BentoBox Level placeholders](https://git.trees.blue/BentoboxDocs/addons/Level/) for the provider's placeholders.

## PlaceholderAPI

Install PlaceholderAPI to enable the built-in expansion. Replace `cobble` with `basalt` or `obsidian`.

| Placeholder | Value |
| --- | --- |
| `%ezgenerators_cobble_level%` | Purchased level |
| `%ezgenerators_cobble_active%` | Accessible level after permission rules |
| `%ezgenerators_cobble_max%` | Maximum configured level |
| `%ezgenerators_cobble_next_cost%` | Next purchased tier's cost, or empty at maximum |

Player-specific values require an online player with loaded data. The expansion persists through PlaceholderAPI reloads.

## Localization

Set `language` in `config.yml` to `en_US`, `de_DE`, `es_ES`, `fr_FR`, `pt_BR`, or `auto` for the player's client language. Edit the generated files in `messages/` to customize text. Missing translations fall back to English. Color codes use `&`. Run `/generators reload` after edits.
