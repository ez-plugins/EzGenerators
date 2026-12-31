---
title: "Releases"
layout: default
nav_order: 2
permalink: /releases/
parent: "Developer Guide"
---

# Releases

The stable release workflow publishes a GitHub Release from a `vX.Y.Z` tag. The release includes the shaded JAR, a SHA-256 checksum and the matching changelog section.

## Prepare a release

1. Set the project version in `pom.xml`.
2. Move the relevant entries from `## [Unreleased]` into a new `## [X.Y.Z]` section in `CHANGELOG.md`.
3. Run `mvn clean verify` and `python3 -m unittest discover -s tools/tests`.
4. Check the notes with `python3 tools/release_notes.py X.Y.Z --check-pom --output /tmp/release-notes.md`.
5. Commit and merge the changes into `main`.

To publish manually, open Actions, select Stable Release and choose Run workflow on `main`. Enter `1.0.3` for the version. The workflow also accepts `v1.0.3`. It validates the version against `pom.xml` and the changelog, runs tests, then creates the `v1.0.3` tag and GitHub Release from the selected commit. No tag needs to be pushed beforehand. If the tag already exists, the workflow uses its commit. Existing releases are never overwritten.

Pushing a stable `vX.Y.Z` tag also triggers the workflow.

## Optional publishing

GitHub Releases require the workflow token to have contents write access.

To publish to Modrinth, set the repository variable `MODRINTH_PROJECT_ID` and secret `MODRINTH_TOKEN`. The workflow publishes release versions in the 1.21.x and 26.x series with Bukkit, Spigot, Paper and Purpur loaders. Folia is excluded until region-aware scheduling and thread safety are implemented.

To send a Discord notification, set `ENABLE_DISCORD_RELEASES` to `true` and add the `DISCORD_RELEASE_WEBHOOK` secret. Both optional jobs run after the GitHub Release succeeds. Keep tokens and webhook URLs in GitHub Actions secrets.

If an optional publishing job fails, rerun the failed job from the workflow run. The GitHub Release is already available.
