from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SEQUENCE = [
    ("01-scene.png", 2200),
    ("02-menu.png", 1800),
    ("03-cobble-tiers.png", 3000),
    ("02-menu.png", 1000),
    ("04-basalt-tiers.png", 2200),
    ("02-menu.png", 1000),
    ("05-obsidian-tiers.png", 2200),
    ("02-menu.png", 1400),
]

frames = []
for name, _ in SEQUENCE:
    with Image.open(ROOT / "frames" / name) as source:
        # Remove the Windows title bar and border from the captured window.
        frame = source.convert("RGB").crop((1, 31, 855, 511))
        frames.append(frame.quantize(colors=256))

frames[0].save(
    ROOT / "assets" / "gameplay.gif",
    save_all=True,
    append_images=frames[1:],
    duration=[duration for _, duration in SEQUENCE],
    loop=0,
    disposal=2,
    optimize=True,
)
