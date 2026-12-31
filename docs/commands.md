---
title: "Commands"
layout: default
nav_order: 3
permalink: /commands/
---

# Commands and permissions

| Command | Permission | Default |
| :--- | :--- | :--- |
| `/generator` | `ezgenerators.command.generator` | Everyone |
| `/generator levels [type]` | `ezgenerators.command.generator` | Everyone |
| `/generator claim`, `unclaim`, `owner` | `ezgenerators.command.claim` | Operators |
| `/generators reload` | `ezgenerators.command.reload` | Operators |
| `/generator debugmeta` | `ezgenerators.command.reload` | Operators |
| `/generators inspect` | `ezgenerators.admin.inspect` | Operators |
| `/generators set`, `grant`, `reset` | `ezgenerators.admin.modify` | Operators |
| `/generators validate` | `ezgenerators.admin.validate` | Operators |

Types are `cobble`, `basalt` and `obsidian`. Levels must be purchased in order. See [Administration]({{ '/admin/' | relative_url }}) for arguments and [Generator Ownership]({{ '/ownership/' | relative_url }}) for claim behavior.
