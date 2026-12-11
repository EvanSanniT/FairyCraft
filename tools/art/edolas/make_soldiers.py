#!/usr/bin/env python3
"""Royal Army skins for plan step E3.2 (Wanted level). Original pixel art, drawn by code.

  textures/entity/royal_soldier.png   steel helm with a gold crest and blue plume, blue tabard with a gold sigil
  textures/entity/fairy_hunter.png    black plate with a red visor slit, red sash and trim: the squad's elite
  models/item/*_spawn_egg.json, lang

Both use the standard 64x64 humanoid layout (base layer plus the hat layer), so the plain humanoid shape draws
them. E3.4 replaces them with the army's own models.

Run from the repository root:
    python3 tools/art/edolas/make_soldiers.py
"""
import json
import random
from pathlib import Path

from PIL import Image

ASSETS = Path("common/src/main/resources/assets/arcaneguilds")
NS = "arcaneguilds"

# Faces of each part in the 64x64 layout: (u, v) of the part's net, and its size (w, h, d).
PARTS = {
    "head": ((0, 0), (8, 8, 8)),
    "hat": ((32, 0), (8, 8, 8)),
    "body": ((16, 16), (8, 12, 4)),
    "right_arm": ((40, 16), (4, 12, 4)),
    "left_arm": ((32, 48), (4, 12, 4)),
    "right_leg": ((0, 16), (4, 12, 4)),
    "left_leg": ((16, 48), (4, 12, 4)),
}


def faces(part):
    """The rectangles (x, y, w, h) of a part's six faces, by name."""
    (u, v), (w, h, d) = PARTS[part]
    return {
        "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h), "back": (u + d + w + d, v + d, w, h),
    }


class Skin:
    def __init__(self, seed):
        self.img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        self.rng = random.Random(seed)

    def px(self, x, y, c, jitter=6):
        j = self.rng.randint(-jitter, jitter) if jitter else 0
        self.img.putpixel((x, y), tuple(max(0, min(255, ch + j)) for ch in c[:3]) + (c[3] if len(c) > 3 else 255,))

    def fill(self, rect, c, jitter=6):
        x0, y0, w, h = rect
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                self.px(x, y, c, jitter)

    def part(self, part, c, jitter=6):
        for r in faces(part).values():
            self.fill(r, c, jitter)

    def row(self, part, face, y, c, jitter=4):
        x0, y0, w, h = faces(part)[face]
        for x in range(x0, x0 + w):
            self.px(x, y0 + y, c, jitter)

    def rows(self, part, y, c, jitter=4, sides=("front", "back", "left", "right")):
        for f in sides:
            self.row(part, f, y, c, jitter)

    def save(self, path):
        path.parent.mkdir(parents=True, exist_ok=True)
        self.img.save(path)


SKIN = (214, 168, 132)
SKIN_SHADE = (180, 136, 104)
EYE = (40, 44, 60)


def face_under_helm(s, helm, brim):
    """A face showing under an open helm: brim across the brow, cheek guards down the sides."""
    x0, y0, w, h = faces("head")["front"]
    s.fill((x0, y0, w, h), helm)
    s.fill((x0 + 1, y0 + 3, 6, 5), SKIN)
    s.fill((x0 + 1, y0 + 7, 6, 1), SKIN_SHADE)
    s.px(x0 + 2, y0 + 4, EYE, 0)
    s.px(x0 + 5, y0 + 4, EYE, 0)
    s.fill((x0 + 3, y0 + 6, 2, 1), (150, 96, 80), 0)
    for x in range(x0, x0 + w):
        s.px(x, y0 + 2, brim, 3)


def royal_soldier():
    s = Skin(7)
    steel, steel_dark, gold, blue, blue_dark = (168, 176, 190), (112, 120, 138), (226, 180, 64), (46, 78, 150), (30, 50, 104)
    boot, cloth = (88, 60, 40), (52, 56, 70)
    # Helm: steel all round, gold brim, an open face, a gold crest ridge on top.
    s.part("head", steel)
    face_under_helm(s, steel, gold)
    for f in ("left", "right", "back"):
        s.row("head", f, 2, gold)
        s.row("head", f, 7, steel_dark)
    x0, y0, w, h = faces("head")["top"]
    s.fill((x0 + 3, y0, 2, 8), gold, 3)
    # Hat layer: a blue plume rising from the crest, at the back half of the top.
    hx, hy, hw, hh = faces("hat")["top"]
    s.fill((hx + 3, hy + 4, 2, 4), blue, 8)
    bx, by, bw, bh = faces("hat")["back"]
    s.fill((bx + 3, by, 2, 3), blue, 8)
    # Body: blue tabard over a steel cuirass, gold trim and belt, a gold sigil on the chest.
    s.part("body", steel)
    for f in ("front", "back"):
        x0, y0, w, h = faces("body")[f]
        s.fill((x0 + 1, y0, w - 2, h), blue)
        s.fill((x0 + 1, y0, 1, h), gold, 3)
        s.fill((x0 + w - 2, y0, 1, h), gold, 3)
        s.fill((x0, y0 + 8, w, 1), boot, 3)
        s.px(x0 + 3, y0 + 8, gold, 0)
        s.px(x0 + 4, y0 + 8, gold, 0)
    x0, y0, w, h = faces("body")["front"]
    for dx, dy in [(3, 2), (4, 2), (2, 3), (5, 3), (3, 3), (4, 3), (3, 4), (4, 4), (3, 5), (4, 5), (2, 4), (5, 4)]:
        s.px(x0 + dx, y0 + dy, gold, 2)
    for f in ("left", "right"):
        s.rows("body", 8, boot, sides=(f,))
    # Arms: blue sleeves, steel pauldrons and gauntlets.
    for arm in ("right_arm", "left_arm"):
        s.part(arm, blue_dark)
        for y in range(0, 4):
            s.rows(arm, y, steel)
        s.rows(arm, 3, gold)
        for y in range(9, 12):
            s.rows(arm, y, steel_dark)
        s.fill(faces(arm)["top"], steel)
        s.fill(faces(arm)["bottom"], steel_dark)
    # Legs: dark breeches, steel greaves, brown boots.
    for leg in ("right_leg", "left_leg"):
        s.part(leg, cloth)
        for y in range(5, 9):
            s.rows(leg, y, steel)
        for y in range(9, 12):
            s.rows(leg, y, boot)
        s.fill(faces(leg)["bottom"], (60, 40, 28))
    return s


def fairy_hunter():
    s = Skin(13)
    plate, plate_hi, red, red_dark, black = (34, 34, 42), (70, 70, 84), (176, 36, 36), (112, 20, 24), (18, 18, 22)
    # Closed helm: black plate, a glowing red visor slit, red trim and a short red crest.
    s.part("head", plate)
    x0, y0, w, h = faces("head")["front"]
    s.fill((x0 + 1, y0 + 3, 6, 1), (235, 70, 60), 10)
    s.fill((x0 + 3, y0 + 5, 2, 3), plate_hi, 4)
    for f in ("front", "left", "right", "back"):
        s.row("head", f, 7, red_dark)
    x0, y0, w, h = faces("head")["top"]
    s.fill((x0 + 3, y0 + 1, 2, 6), red, 6)
    # Hat layer: two swept horns of plate at the temples.
    hx, hy, hw, hh = faces("hat")["front"]
    for dx, dy in [(0, 0), (0, 1), (7, 0), (7, 1)]:
        s.px(hx + dx, hy + dy, plate_hi, 4)
    # Body: black cuirass, red sash from shoulder to hip, red trim at the waist; back plate with a cape strip.
    s.part("body", plate)
    x0, y0, w, h = faces("body")["front"]
    for i in range(10):
        s.px(x0 + min(w - 1, i * 7 // 9), y0 + i, red, 6)
        s.px(x0 + min(w - 1, i * 7 // 9 + 1), y0 + i, red_dark, 4)
    s.fill((x0, y0 + 9, w, 1), red_dark, 3)
    s.fill((x0 + 2, y0 + 2, 1, 2), plate_hi, 2)
    bx, by, bw, bh = faces("body")["back"]
    s.fill((bx + 1, by, bw - 2, bh), red_dark, 6)
    s.fill((bx + 1, by, bw - 2, 1), red, 3)
    # Arms: plate with red-lined pauldrons, black gauntlets.
    for arm in ("right_arm", "left_arm"):
        s.part(arm, plate)
        for y in range(0, 3):
            s.rows(arm, y, plate_hi)
        s.rows(arm, 3, red)
        for y in range(9, 12):
            s.rows(arm, y, black)
        s.fill(faces(arm)["top"], plate_hi)
    # Legs: plate, red knee bands, black boots.
    for leg in ("right_leg", "left_leg"):
        s.part(leg, plate)
        s.rows(leg, 5, red_dark)
        for y in range(9, 12):
            s.rows(leg, y, black)
    return s


def main():
    royal_soldier().save(ASSETS / "textures/entity/royal_soldier.png")
    fairy_hunter().save(ASSETS / "textures/entity/fairy_hunter.png")
    for name in ("royal_soldier", "fairy_hunter"):
        (ASSETS / f"models/item/{name}_spawn_egg.json").write_text(
            json.dumps({"parent": "minecraft:item/template_spawn_egg"}, indent=2) + "\n")
    lang = ASSETS / "lang/en_us.json"
    data = json.loads(lang.read_text())
    data.update({
        f"entity.{NS}.royal_soldier": "Royal Soldier",
        f"entity.{NS}.fairy_hunter": "Fairy Hunter",
        f"item.{NS}.royal_soldier_spawn_egg": "Royal Soldier Spawn Egg",
        f"item.{NS}.fairy_hunter_spawn_egg": "Fairy Hunter Spawn Egg",
    })
    lang.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n")
    print("wrote the Royal Army skins, spawn egg models and lang")


if __name__ == "__main__":
    main()
