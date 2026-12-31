# Publishing listings

These files contain the full descriptions for Modrinth, Hangar and SpigotMC.

| Platform | Description |
| --- | --- |
| Modrinth | modrinth.md |
| Hangar | hangar.md |
| SpigotMC | spigot.bbcode |

The descriptions embed assets/cobble-tiers.gif from the repository's main branch. Merge asset changes before publishing descriptions that reference them. The animation illustrates the first three bundled cobblestone tiers, with weights normalized to percentages. It is not a recording of the in-game menu.

To regenerate the animation on Linux, install Pillow and PyYAML, then run:

    python3 listings/tools/render_tiers.py

The renderer reads src/main/resources/cobblestone.yml. It uses DejaVu Sans fonts.
