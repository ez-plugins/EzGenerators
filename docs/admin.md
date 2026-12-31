---
title: "Administration"
layout: default
nav_order: 1
permalink: /admin/
parent: "Operations & Troubleshooting"
---

# Administration

Run these commands from the console or as an authorized player.

| Command | Permission |
| --- | --- |
| `/generators inspect <player> [type]` | `ezgenerators.admin.inspect` |
| `/generators set <player> <type> <level>` | `ezgenerators.admin.modify` |
| `/generators grant <player> <type> <amount>` | `ezgenerators.admin.modify` |
| `/generators reset <player> <type>` | `ezgenerators.admin.modify` |
| `/generators validate` | `ezgenerators.admin.validate` |
| `/generators reload` | `ezgenerators.command.reload` |

Permissions default to operators. Types are `cobble`, `basalt`, and `obsidian`. Player names must be online or cached from a previous visit. Explicit UUIDs also work for players who have never joined this server.

`set` assigns a level within the configured range. `grant` adds levels up to the configured maximum. `reset` sets the selected type or all types to level 1. These commands change stored levels without charging money or XP. Permission restrictions and automatic permission grants still affect the active level.

Changes are logged with the sender, player UUID, type and old and new levels. Database-backed changes are queued for writing. Check server logs for storage errors.

Validation reads the files on disk and reports up to 20 issues. It checks YAML, generator materials and weights, GUI sizes and selected materials, progression values, and ownership regions. Correct issues before reloading. Validation leaves the running configuration unchanged.
