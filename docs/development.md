---
title: "Developer Guide"
layout: default
nav_order: 9
permalink: /development/
has_children: true
---

# Development

Build with `mvn clean verify`. The Paper API and Vault API are provided dependencies. The release jar includes the MySQL JDBC driver.

## Service API

Enabled generator types register their respective interfaces from `com.ezplugins.ezgenerators.api` with Bukkit's ServicesManager. Query `CobbleGeneratorUpgradeService`, `BasaltGeneratorUpgradeService` or `ObsidianGeneratorUpgradeService` after EzGenerators has enabled. Services expose level data and material selection. Reacquire services after a configuration reload.

The former Skyblock package names and service types have moved to the standalone namespace. Plugins using the old interfaces must recompile against the new API. No Skyblock plugin is required.

## Performance

Unrelated block formation events exit immediately. Weighted tables are prepared during configuration loading. Player lookup is restricted to the local box and uses a spatial entity query filtered to players. MySQL reads and writes run on a serialized worker; file writes use a background worker. Benchmark with your world and player workload before deploying at scale.

## Verification

Run the unit tests and start an isolated Paper server with the packaged jar. Check startup, reload, menus, block formation, purchases, persistence across restart, and optional economy and WorldGuard integrations.

## Documentation

From `docs/`, install Ruby and Bundler, run `bundle install`, then `bundle exec jekyll serve --baseurl /EzGenerators`. Open the local URL printed by Jekyll. Pages builds also run on documentation pull requests.
