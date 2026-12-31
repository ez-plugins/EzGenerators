---
title: "Generator Ownership"
layout: default
nav_order: 3
permalink: /ownership/
parent: "Configuration Reference"
---

# Generator ownership

Configure `plugins/EzGenerators/ownership.yml` and run `/generators reload`. Ownership determines which player's tier or fixed level supplies the weighted block table for each formation event. Existing mine profiles in `mines.yml` take precedence, and scope restrictions still apply.

## Modes

| Mode | Level source |
| --- | --- |
| `HIGHEST_NEARBY_PLAYER` | Highest accessible tier in the search box. This is the compatibility default. |
| `NEAREST_PLAYER` | Closest player in the search box, with UUID ordering to break ties. |
| `OWNER` | The online owner of the exact claimed block coordinate. Unclaimed blocks and offline owners use level 1. |
| `REGION` | Fixed levels from the first matching configured cuboid. Unmatched blocks use level 1. |
| `SHARED` | Fixed server-wide levels from `shared-levels`. |

Nearby modes use `radius` and `vertical-radius` as the horizontal and vertical half-widths of the search box. Players outside it do not affect generation. No nearby player means level 1. Permission restrictions apply to player-derived levels. Fixed levels are clamped to the available generator levels.

## Claims

Set `mode: OWNER`. Look at the block where the generator forms and run `/generator claim`. The claim persists at that world and block coordinate when the block is mined and regenerated. A claim applies to that single coordinate.

- `/generator owner` displays the claim UUID.
- `/generator unclaim` removes the claim.
- `/generator claim <online-player>` assigns a new claim to another player.

Claim commands require `ezgenerators.command.claim`, which defaults to operators. Assigning to another player or removing another player's claim additionally requires `ezgenerators.command.claim.admin`. Grant claim access only to trusted users. Claims do not check land ownership or protection-plugin permissions. Remove claims when dismantling generators to prevent a later generator at the same coordinate inheriting the claim.

Claims are stored in `generator-claims.yml`. Back up this file alongside player data. If it cannot be read, claim changes are disabled to protect the existing file. Repair the file and restart the server.

## Region example

```yaml
mode: REGION
regions:
  quarry:
    world: world
    min: {x: 0, y: 0, z: 0}
    max: {x: 100, y: 80, z: 100}
    levels: {cobble: 3, basalt: 2, obsidian: 1}
```

Bounds are inclusive. Region order matters when cuboids overlap. Region levels are shared by everyone in the region.
