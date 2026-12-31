# EzGenerators

![EzGenerators plugin icon](branding/ezgenerators-256.png)

Standalone Minecraft generator upgrades for Bukkit, Spigot, Paper and Purpur servers. Configure weighted block outcomes, player upgrades, and optional mine regions.

[Documentation](https://ez-plugins.github.io/EzGenerators/) · [Source and issues](https://github.com/ez-plugins/EzGenerators)

## Installation

1. Build with Java 25 and Maven 3.8+ using `mvn clean package`.
2. Copy `target/EzGenerators-1.0.3.jar` into the server's `plugins/` directory.
3. Start the server and edit the generated files in `plugins/EzGenerators/`.
4. Run `/generators reload` after editing generator configuration.

The plugin targets Minecraft 1.21.x and 26.x. Paper 26.4.1 was tested with Java 25. Use the Java version required by your server. Folia is unsupported.

## Economy

Paid upgrades require Vault and a registered economy provider such as EzEconomy. Without a provider, free upgrades remain available and paid upgrades are blocked.

## Commands

| Command | Permission |
| --- | --- |
| `/generator` | `ezgenerators.command.generator` |
| `/generator levels [type]` | `ezgenerators.command.generator` |
| `/generators reload` | `ezgenerators.command.reload` |

## Releases

Stable releases use version tags and [CHANGELOG.md](CHANGELOG.md). See the [release guide](docs/releases.md) for publishing and optional Modrinth and Discord setup.

## Development

Run `mvn clean verify` for tests and packaging. See [the developer guide](docs/development.md) for the service API and compatibility notes.

Licensed under the [MIT License](LICENSE).
