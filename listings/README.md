# Publishing listings

These files contain the full descriptions for Modrinth, Hangar and SpigotMC.

| Platform | Description |
| --- | --- |
| Modrinth | modrinth.md |
| Hangar | hangar.md |
| SpigotMC | spigot.bbcode |

The descriptions embed assets/gameplay.gif using a commit-pinned raw GitHub URL. Publish a new asset before updating the listings, then update the URL in each description.

The SpigotMC title is EzGenerators | Upgradeable Block Generators. Its tagline is Configurable cobblestone, basalt and obsidian generator tiers for Paper.

The frames in frames/ were captured in Minecraft 26.4.1 on a local Paper server running EzGenerators. The preview shows the showcase area and the actual generator menu and tier screens. Windows title bars are cropped from the GIF.

To rebuild the GIF, install Pillow and run

    python3 listings/tools/render_gameplay.py