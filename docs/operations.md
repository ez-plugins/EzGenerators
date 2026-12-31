---
title: "Operations & Troubleshooting"
layout: default
nav_order: 6
permalink: /operations/
has_children: true
---

# Operations & Troubleshooting

## Verify a deployment

1. Run `/generators validate` to check configuration files on disk.
2. Run `/generators reload` after correcting any issues.
3. Open `/generator` and check the available tiers and costs.
4. Test a formation event in the intended world and ownership mode.

## Common issues

### Paid upgrades are blocked

Confirm Vault and an economy provider are enabled, or configure an XP or free tier. Check the player's tier permission and island requirement.

### A generator uses level 1

In `OWNER` mode, the exact formation coordinate must have a claim and its owner must be online. In `REGION` mode, check the world name and inclusive bounds. Review the [ownership modes]({{ '/ownership/' | relative_url }}).

### Storage does not load

Check server logs for database errors. Restart after changing storage backends. Back up the data before switching backends because migration is manual.
