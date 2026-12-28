#!/usr/bin/env python3
"""Pictures of the spell styles for the My Look page, and their names and hints in en_us.json, from SpellStyles.java.

Circles get theirs from tools/art/fx/make_style_seals.py. Run from the repository root, after make_particles.py:
    python3 tools/art/wardrobe/make_style_icons.py
"""
import json
import re
from pathlib import Path
from PIL import Image, ImageDraw

RES = Path("common/src/main/resources/assets/arcaneguilds")
JAVA = Path("common/src/main/java/com/arcaneguilds/magic/cosmetic/SpellStyles.java").read_text()
FX = Path("common/src/main/java/com/arcaneguilds/magic/client/StyleFx.java").read_text()
PARTICLES = Path("common/src/main/java/com/arcaneguilds/magic/client/fx/FxParticles.java").read_text()
INK, NIGHT = (22, 18, 31, 255), (46, 40, 66, 255)

frames, k = {}, 0
for name, n in re.findall(r"([A-Z]+)\((\d), (?:true|false)\)", PARTICLES):
    frames[name] = k
    k += int(n)
sheet = Image.open(RES / "textures/fx/particles.png").convert("RGBA")

def rgb(v):
    return (v >> 16 & 255, v >> 8 & 255, v & 255, 255)

def sprite(kind, colour):
    i = frames[kind]
    img = sheet.crop((i % 16 * 16, i // 16 * 16, i % 16 * 16 + 16, i // 16 * 16 + 16))
    img.putdata([(p[0] * colour[0] // 255, p[1] * colour[1] // 255, p[2] * colour[2] // 255, p[3]) for p in img.getdata()])
    return img

def sprite_of(shape):
    for names, kind in re.findall(r"case (.+?) -> Sprite\.([A-Z]+);", FX):
        if f'"{shape}"' in names: return kind
    return "STAR"

def dark():
    img = Image.new("RGBA", (24, 24))
    ImageDraw.Draw(img).rounded_rectangle([0, 0, 23, 23], radius=3, fill=NIGHT)
    return img

feats = dict(re.findall(r'^        ([A-Z]+)\("([^"]+)"\)', JAVA, re.M))
lang_file = RES / "lang/en_us.json"
text = {}
def hint(feat, need):
    out = feats[feat].replace("%d", need)
    for a, b in re.findall(r'replace\("([^"]+)", "([^"]*)"\)', JAVA): out = out.replace(a, b)
    return out

for kind, name, title, feat, need, rest in re.findall(r'^        (colour|circle|trail|burst|entrance)\("(\w+)", "([^"]+)", Feat\.(\w+), (\d+)(.*)\);', JAVA, re.M):
    key = f"style_{kind}_{name}"
    text[f"cosmetic.arcaneguilds.{key}"] = title
    text[f"cosmetic.arcaneguilds.{key}.hint"] = hint(feat, need)
    colours = [int(c, 16) for c in re.findall(r"0x([0-9A-F]{6})", rest)]
    img = dark()
    if kind == "colour":
        d = ImageDraw.Draw(img)
        light, mid, low = colours
        if "RAINBOW" in rest:
            for i, c in enumerate((0xFF5050, 0xFF9A3C, 0xFFE04A, 0x5CE08A, 0x5AB8FF, 0x6E6EFF, 0xC47BFF)):
                d.pieslice([3, 3, 20, 20], i * 360 / 7, (i + 1) * 360 / 7, fill=rgb(c))
            d.ellipse([3, 3, 20, 20], outline=INK)
        else:
            other = {"HEALTH": (0xFFFFFF, 0xFF4A28), "NIGHT": (0xF4F8FF, 0x3E5CF0)}.get(re.search(r"Mood\.(\w+)", rest)[1])
            d.ellipse([3, 3, 20, 20], fill=rgb(low), outline=INK); d.ellipse([5, 4, 18, 17], fill=rgb(mid))
            if other: d.pieslice([5, 4, 18, 17], -45, 135, fill=rgb(other[1]))
        d.ellipse([8, 7, 14, 13], fill=rgb(light))
    elif kind == "trail":
        for i, (x, y) in enumerate(((-3, 9), (3, 3), (9, -2))): img.alpha_composite(sprite(sprite_of(name), rgb(colours[0])), (max(0, x), max(0, y)))
    elif kind == "burst":
        one = sprite(sprite_of(name), rgb(colours[0])).resize((10, 10), 0)
        for x, y in ((7, 0), (13, 4), (13, 12), (7, 14), (1, 12), (1, 4)): img.alpha_composite(one, (x, y))
        img.alpha_composite(sprite("GLINT", (255, 255, 255, 255)).resize((10, 10), 0), (7, 7))
    elif kind == "entrance":
        d = ImageDraw.Draw(img)
        d.ellipse([3, 17, 20, 22], fill=rgb(colours[0]), outline=INK)
        if name == "front_door":
            d.rectangle([6, 2, 17, 19], fill=(143, 134, 152, 255), outline=INK); d.rectangle([8, 5, 15, 19], fill=rgb(colours[0]), outline=INK)
            d.line([12, 5, 12, 19], fill=INK); d.point([(10, 12), (14, 12)], fill=rgb(0xFFCB3C))
        elif name == "circle":
            for y in (3, 9): d.ellipse([5, y, 18, y + 6], outline=rgb(colours[0]))
            d.line([11, 2, 11, 19], fill=(255, 255, 255, 255))
        else:
            kinds = {"blossom": "PETAL", "lightning": "BOLT", "glacier": "SHARD", "hatchling": "FEATHER", "riches": "COIN", "star": "STAR"}
            img.alpha_composite(sprite(kinds[name], rgb(colours[0])).resize((20, 20), 0), (2, 0))
    else: continue
    img.save(RES / f"textures/gui/wardrobe/{key}.png")

lang = json.loads(lang_file.read_text())
raw = lang_file.read_text().rstrip()
new = {k: v for k, v in text.items() if k not in lang}
for k, v in text.items():
    if k in lang and lang[k] != v: raw = raw.replace(json.dumps(k) + ": " + json.dumps(lang[k], ensure_ascii=False), json.dumps(k) + ": " + json.dumps(v, ensure_ascii=False))
if new:
    raw = raw[:-1].rstrip() + "".join(",\n  " + json.dumps(k) + ": " + json.dumps(v, ensure_ascii=False) for k, v in new.items()) + "\n}"
lang_file.write_text(raw + "\n")
print(len(text) // 2, "styles,", len(new), "new texts")
