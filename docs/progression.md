---
title: "Progression"
layout: default
nav_order: 2
permalink: /progression/
parent: "Configuration Reference"
---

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

See [Island progression]({{ '/island-progression/' | relative_url }}) and [PlaceholderAPI]({{ '/placeholderapi/' | relative_url }}) for integration setup.
