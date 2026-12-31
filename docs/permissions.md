---
title: "Permissions"
layout: default
nav_order: 4
permalink: /permissions/
---

# Permissions

| Permission | Default | Description |
| :--- | :--- | :--- |
| `ezgenerators.command.generator` | `true` | Open the generator menu and view levels |
| `ezgenerators.command.reload` | `op` | Reload configuration and inspect debug metadata |
| `ezgenerators.command.claim` | `op` | Manage trusted generator claims |
| `ezgenerators.command.claim.admin` | `op` | Assign or remove other players' claims |
| `ezgenerators.admin.inspect` | `op` | Inspect stored player tiers |
| `ezgenerators.admin.modify` | `op` | Set, grant or reset player tiers |
| `ezgenerators.admin.validate` | `op` | Validate configuration files |

## Tier permissions

Configure permission nodes per tier in `progression.yml`. Permissions gate both purchases and active tiers. With `permission-grants-tiers` enabled, consecutive permitted tiers are granted automatically.

Grant claim and modification permissions only to trusted staff. See [Administration]({{ '/admin/' | relative_url }}) and [Generator ownership]({{ '/ownership/' | relative_url }}).
