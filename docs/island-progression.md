---
title: "Island Progression"
layout: default
nav_order: 3
permalink: /island-progression/
parent: "Integrations"
---

# Island progression

Install PlaceholderAPI and an island plugin that exposes numeric progression. For BentoBox, install the Level addon and use its raw placeholder, replacing `bskyblock` with the actual game mode identifier. The example uses the player's island level, including when the player is visiting elsewhere. Island levels are requirements and are never deducted. Missing, unresolved, formatted or nonnumeric values prevent a required upgrade. Other island plugins can be used if their PlaceholderAPI expansion exposes a numeric value. Ensure the provider returns the intended player's island level.

See [BentoBox Level placeholders](https://git.trees.blue/BentoboxDocs/addons/Level/) for the provider's placeholders.
