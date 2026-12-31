---
title: "PlaceholderAPI"
layout: default
nav_order: 2
permalink: /placeholderapi/
parent: "Integrations"
---

# PlaceholderAPI

Install PlaceholderAPI to enable the built-in expansion. Replace `cobble` with `basalt` or `obsidian`.

| Placeholder | Value |
| --- | --- |
| `%ezgenerators_cobble_level%` | Purchased level |
| `%ezgenerators_cobble_active%` | Accessible level after permission rules |
| `%ezgenerators_cobble_max%` | Maximum configured level |
| `%ezgenerators_cobble_next_cost%` | Next purchased tier's cost, or empty at maximum |

Player-specific values require an online player with loaded data. The expansion persists through PlaceholderAPI reloads.
