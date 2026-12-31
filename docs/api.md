---
title: "Developer API"
layout: default
nav_order: 1
permalink: /api/
parent: "Developer Guide"
---

# Developer API

EzGenerators registers enabled generator services with Bukkit's `ServicesManager`. The interfaces live in `com.ezplugins.ezgenerators.api`.

| Service | Generator |
| :--- | :--- |
| `CobbleGeneratorUpgradeService` | Cobblestone and stone |
| `BasaltGeneratorUpgradeService` | Basalt |
| `ObsidianGeneratorUpgradeService` | Obsidian |

## Example

```java
var service = Bukkit.getServicesManager().load(CobbleGeneratorUpgradeService.class);
if (service != null) {
    var level = service.getLevel(2);
    double cost = level.cost();
}
```

Services expose the maximum tier, level descriptions and weighted material selection. Reacquire services after a configuration reload. Disabled generator types have no registered service.
