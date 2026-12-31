"""Render an illustrative walkthrough of the bundled cobblestone tier weights.

Requires Pillow and PyYAML. Run from the repository root.
"""
from pathlib import Path
import random

from PIL import Image, ImageDraw, ImageFont
import yaml

ROOT = Path(__file__).resolve().parents[2]
LEVELS = yaml.safe_load((ROOT / "src/main/resources/cobblestone.yml").read_text())["levels"][:3]
OUT = ROOT / "listings/assets/cobble-tiers.gif"
FONT_DIR = Path("/usr/share/fonts/truetype/dejavu")


def font(size, bold=False):
    name = "DejaVuSans-Bold.ttf" if bold else "DejaVuSans.ttf"
    try:
        return ImageFont.truetype(str(FONT_DIR / name), size)
    except OSError:
        return ImageFont.truetype(name, size)


PALETTE = {
    "COBBLESTONE": (126, 139, 154),
    "STONE": (157, 167, 180),
    "COAL_ORE": (72, 81, 96),
    "IRON_ORE": (194, 139, 104),
    "GOLD_ORE": (230, 178, 61),
    "REDSTONE_ORE": (205, 69, 72),
}
BG = (10, 17, 32)
FG = (232, 241, 252)
MUTED = (155, 176, 199)
CYAN = (68, 214, 246)


def shade(color, factor):
    return tuple(min(255, int(c * factor)) for c in color)


def cube(draw, x, y, scale, material):
    # Pixel-like flecks stay inside each face using a mask.
    color = PALETTE.get(material, (130, 145, 165))
    w, h = scale, scale // 2
    faces = [
        ([(x, y), (x+w, y+h//2), (x, y+h), (x-w, y+h//2)], 1.2),
        ([(x-w, y+h//2), (x, y+h), (x, y+h+ w), (x-w, y+h//2+w)], .75),
        ([(x, y+h), (x+w, y+h//2), (x+w, y+h//2+w), (x, y+h+w)], .94),
    ]
    for index, (points, light) in enumerate(faces):
        mask = Image.new("L", (800, 440))
        md = ImageDraw.Draw(mask)
        md.polygon(points, fill=255)
        layer = Image.new("RGB", (800, 440), shade(color, light))
        ld = ImageDraw.Draw(layer)
        rng = random.Random(material + str(index))
        xs, ys = zip(*points)
        for _ in range(max(16, w)):
            px = rng.randint(min(xs), max(xs))
            py = rng.randint(min(ys), max(ys))
            size = max(2, w // 12)
            tone = shade(color, light * rng.uniform(.72, 1.18))
            if material.endswith("_ORE") and rng.random() < .48:
                tone = shade((44, 49, 61) if material == "COAL_ORE" else color, light * 1.35)
            ld.rectangle((px, py, px+size, py+max(2, size//2)), fill=tone)
        # Paste through the face mask before outlining.
        draw._image.paste(layer, (0, 0), mask)
        draw.line(points + [points[0]], fill=shade(color, .46), width=2)


def frame(stage, progress):
    im = Image.new("RGB", (800, 440), BG)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((14, 14, 786, 426), radius=20, fill=(17, 28, 48), outline=(43, 62, 86), width=2)
    d.text((36, 27), "EZGENERATORS", font=font(15, True), fill=CYAN)
    d.text((610, 28), "CONFIG DEMO", font=font(13, True), fill=MUTED)
    d.text((36, 55), "Cobblestone generator", font=font(29, True), fill=FG)
    d.line((36, 101, 764, 101), fill=(43, 62, 86), width=2)
    d.rounded_rectangle((36, 117, 300, 385), radius=14, fill=(12, 21, 37), outline=(38, 55, 77), width=2)
    d.text((52, 132), "LEVEL " + str(stage + 1), font=font(20, True), fill=CYAN)
    d.text((52, 160), "Default tier", font=font(14), fill=MUTED)
    cube(d, 165, 190, 62, "COBBLESTONE" if stage == 0 else ("IRON_ORE" if stage == 1 else "GOLD_ORE"))
    for i in range(3):
        x = 119 + i * 31
        d.rounded_rectangle((x, 361, x+22, 366), radius=3, fill=CYAN if i == stage else (54, 72, 95))
    d.text((322, 121), "Block weights", font=font(20, True), fill=FG)
    items = list(LEVELS[stage]["blocks"].items())
    total = sum(v for _, v in items)
    for i, (name, value) in enumerate(items):
        y = 160 + i * 42
        fraction = value / total
        d.text((322, y), name.replace("_", " ").title(), font=font(15), fill=FG)
        d.text((705, y), f"{fraction*100:.0f}%", font=font(15, True), fill=MUTED)
        d.rounded_rectangle((322, y+23, 760, y+31), radius=4, fill=(40, 55, 75))
        end = 322 + int(438 * fraction * min(1, progress * 2))
        if end > 326:
            d.rounded_rectangle((322, y+23, end, y+31), radius=4, fill=CYAN)
    d.text((36, 398), "Illustration of bundled defaults. Actual outcomes are random.", font=font(13), fill=MUTED)
    return im


def main():
    OUT.parent.mkdir(parents=True, exist_ok=True)
    frames = [frame(stage, step / 7) for stage in range(3) for step in range(1, 9)]
    # One shared palette avoids color flicker across frames.
    palette = frames[-1].quantize(colors=128)
    frames = [im.quantize(palette=palette, dither=Image.Dither.NONE) for im in frames]
    durations = [110 if i % 8 != 7 else 1250 for i in range(len(frames))]
    frames[0].save(OUT, save_all=True, append_images=frames[1:], duration=durations,
                   loop=0, optimize=True, disposal=2)
    print(f"{OUT}: {OUT.stat().st_size} bytes")


if __name__ == "__main__":
    main()
