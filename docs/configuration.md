---
title: "Configuration Reference"
layout: default
nav_order: 7
permalink: /configuration/
has_children: true
---

# Configuration

## Generator levels

Edit `cobblestone.yml`, `basalt.yml` and `obsidian.yml`. Each list entry has a cost and a map of material weights. Weights are relative and must be positive finite numbers.

```yaml
levels:
  - cost: 0
    blocks:
      COBBLESTONE: 90
      STONE: 10
  - cost: 100
    blocks:
      COBBLESTONE: 70
      IRON_ORE: 30
```

Level 1 is the default. Costs apply when purchasing the corresponding next level. Run `/generators reload` to apply changes.

## Scope

In `config.yml`, disable individual types under `generators`. Under `prison-mine-scope`, set allowed worlds, cuboid bounds or WorldGuard region IDs. Empty restrictions allow all worlds. When bounds or regions are configured, either a matching bound or region is required. World restrictions also apply. Region checks fail closed when WorldGuard is unavailable.

```yaml
prison-mine-scope:
  worlds: [world]
  worldguard-regions: []
  bounds:
    - world: world
      min: {x: 0, y: 0, z: 0}
      max: {x: 100, y: 100, z: 100}
```

## Mines

`mines.yml` contains named profiles and ordered regions. A matching profile takes precedence over the normal generator outcome for supported formation events. The first matching region wins. Regions are disabled by default.

```yaml
mines:
  profiles:
    quarry:
      blocks:
        - {material: STONE, weight: 80}
        - {material: IRON_ORE, weight: 20}
  regions:
    - id: quarry
      world: world
      profile: quarry
      min: {x: 0, y: 0, z: 0}
      max: {x: 100, y: 80, z: 100}
```

## Storage

Set `storage.type` to `file`, `sqlite` or `mysql` and restart. For file storage, also set `mysql.enabled` to false in `mysql.yml`. The legacy setting still selects MySQL when `storage.type` is file. Player levels default to `player-generators.yml`. Enable MySQL in `mysql.yml` and configure its connection details to use a database. Restart after changing storage. Database failures prevent upgrades until player data loads successfully. Back up the database separately.

See [progression and integrations]({{ '/progression/' | relative_url }}) for storage, permissions, localization and purchase options.
