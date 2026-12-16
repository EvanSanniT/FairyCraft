"""Step S1.8: textures and models for the Celestial Gate block (original pixel art, 16x16).

Writes three textures (stone base, gilded posts, the star panel), the block model, the item model and the
blockstate with a FACING rotation. Run from the repository root:  python3 tools/art/spirit/make_gate_block.py
"""
import json
import os
import random

from PIL import Image

ROOT = os.path.join("common", "src", "main", "resources", "assets", "arcaneguilds")
TEX = os.path.join(ROOT, "textures", "block")


def clamp(c):
    return tuple(max(0, min(255, int(v))) for v in c)


def mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def stone(rng):
    """Pale celestial marble: cool white with lavender veins and a few gold flecks."""
    img = Image.new("RGB", (16, 16))
    base, vein = (226, 224, 236), (168, 160, 200)
    for y in range(16):
        for x in range(16):
            n = rng.uniform(-9, 9)
            c = [v + n for v in base]
            img.putpixel((x, y), clamp(c))
    for start in (2, 9):                                  # two meandering veins
        x = start
        for y in range(16):
            x = (x + rng.choice((-1, 0, 0, 1))) % 16
            img.putpixel((x, y), clamp(mix(vein, base, rng.uniform(0, .3))))
    for _ in range(4):
        img.putpixel((rng.randrange(16), rng.randrange(16)), (236, 196, 92))
    for i in range(16):                                   # a carved border
        for p in ((i, 0), (i, 15), (0, i), (15, i)):
            img.putpixel(p, clamp([v * .82 for v in img.getpixel(p)]))
    return img


def gold(rng):
    """Gilded metal with an engraved band and a bright edge."""
    img = Image.new("RGB", (16, 16))
    lo, hi = (176, 118, 34), (252, 214, 106)
    for y in range(16):
        for x in range(16):
            t = .45 + .35 * ((x + y) % 7) / 6 + rng.uniform(-.08, .08)
            img.putpixel((x, y), clamp(mix(lo, hi, t)))
    for x in range(16):
        for y in (4, 11):
            img.putpixel((x, y), clamp(mix(lo, (0, 0, 0), .25)))
        if x % 3 == 0:
            img.putpixel((x, 7), (255, 240, 170))
            img.putpixel((x, 8), clamp(lo))
    for y in range(16):
        img.putpixel((0, y), (255, 236, 150))
    return img


def star(rng):
    """The panel inside the arch: night blue deepening to violet, a ring of stars, one bright key-star."""
    img = Image.new("RGB", (16, 16))
    top, bot = (24, 22, 74), (62, 32, 110)
    for y in range(16):
        for x in range(16):
            c = mix(top, bot, y / 15)
            img.putpixel((x, y), clamp([v + rng.uniform(-4, 4) for v in c]))
    import math
    for i in range(12):
        a = i * math.pi / 6
        x, y = 7.5 + math.cos(a) * 5.4, 7.5 + math.sin(a) * 5.4
        img.putpixel((round(x), round(y)), (250, 226, 140) if i % 3 == 0 else (196, 206, 255))
    for p in ((7, 7), (8, 7), (7, 8), (8, 8)):
        img.putpixel(p, (255, 248, 214))
    for p in ((7, 6), (8, 9), (6, 8), (9, 7)):
        img.putpixel(p, (236, 200, 110))
    for _ in range(6):
        img.putpixel((rng.randrange(16), rng.randrange(16)), (150, 160, 220))
    return img


def element(frm, to, tex, faces=None):
    faces = faces or ("north", "south", "east", "west", "up", "down")
    out = {}
    for f in faces:
        if f in ("north", "south"):
            uv = [frm[0], 16 - to[1], to[0], 16 - frm[1]]
        elif f in ("east", "west"):
            uv = [frm[2], 16 - to[1], to[2], 16 - frm[1]]
        else:
            uv = [frm[0], frm[2], to[0], to[2]]
        out[f] = {"texture": "#" + tex, "uv": uv}
        if f == "down":
            out[f]["cullface"] = "down"
    return {"from": frm, "to": to, "faces": out}


def model():
    return {
        "parent": "minecraft:block/block",
        "ambientocclusion": False,
        "textures": {
            "particle": "arcaneguilds:block/celestial_gate_gold",
            "stone": "arcaneguilds:block/celestial_gate_stone",
            "gold": "arcaneguilds:block/celestial_gate_gold",
            "star": "arcaneguilds:block/celestial_gate_star",
        },
        "elements": [
            element([0, 0, 0], [16, 3, 16], "stone"),
            element([2, 3, 2], [14, 5, 14], "stone"),
            element([2, 5, 6], [4, 16, 10], "gold"),
            element([12, 5, 6], [14, 16, 10], "gold"),
            element([4, 14, 6], [12, 16, 10], "gold"),
            element([4, 5, 7.5], [12, 14, 8.5], "star", ("north", "south")),
            element([6.5, 12, 7], [9.5, 15, 9], "gold"),            # the key-bow keystone
        ],
        "display": {
            "gui": {"rotation": [30, 225, 0], "scale": [0.625, 0.625, 0.625]},
            "ground": {"translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
            "fixed": {"scale": [0.5, 0.5, 0.5]},
            "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
            "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.4, 0.4, 0.4]},
        },
    }


def main():
    rng = random.Random(1801)
    os.makedirs(TEX, exist_ok=True)
    stone(rng).save(os.path.join(TEX, "celestial_gate_stone.png"))
    gold(rng).save(os.path.join(TEX, "celestial_gate_gold.png"))
    star(rng).save(os.path.join(TEX, "celestial_gate_star.png"))
    with open(os.path.join(ROOT, "models", "block", "celestial_gate.json"), "w") as f:
        json.dump(model(), f, indent=2)
        f.write("\n")
    with open(os.path.join(ROOT, "models", "item", "celestial_gate.json"), "w") as f:
        f.write('{ "parent": "arcaneguilds:block/celestial_gate" }\n')
    rot = {"north": 0, "east": 90, "south": 180, "west": 270}
    variants = {f"facing={k}": {"model": "arcaneguilds:block/celestial_gate", **({"y": v} if v else {})} for k, v in rot.items()}
    with open(os.path.join(ROOT, "blockstates", "celestial_gate.json"), "w") as f:
        json.dump({"variants": variants}, f, indent=2)
        f.write("\n")


if __name__ == "__main__":
    main()
