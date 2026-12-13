#!/usr/bin/env python3
"""Textures for plan step E3.4 (Edolas mobs). Original pixel art, drawn by code.

Each texture paints the boxes its model declares (same texture offsets and sizes as the Java model in
common/.../world/edolas/mobs/client/), so keep the two in step:

  royal_soldier / royal_lancer / royal_rifleman / fairy_hunter   ArmyModel, 64x64 (humanoid + crest, tabard, cape, pauldrons)
  drained_husk                                                    HuskModel, 64x64 (humanoid + dead crystals)
  legion, legion_tamed                                            LegionModel, 128x64
  exceed_0..2                                                     ExceedModel, 64x32 (white, black, ginger coats)
  lacrima_mite                                                    MiteModel, 64x32
  skyfin_ray                                                      RayModel, 64x64
  item/royal_lance, item/royal_rifle                              the soldiers' gear (handheld)
  spawn egg models and lang

This replaces make_soldiers.py (E3.2), whose skins used the player layout.

Run from the repository root:
    python3 tools/art/edolas/make_mobs.py
"""
import json
import random
from pathlib import Path

from PIL import Image

ASSETS = Path("common/src/main/resources/assets/arcaneguilds")
NS = "arcaneguilds"
ENTITY = ASSETS / "textures/entity"
INK = (24, 20, 28)
FACE_SHADE = {"top": 1.15, "bottom": 0.7, "front": 1.0, "back": 0.8, "right": 0.88, "left": 0.88}


def shade(c, k):
    return tuple(max(0, min(255, int(ch * k))) for ch in c[:3])


class Tex:
    def __init__(self, w, h, seed):
        self.img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self.rng = random.Random(seed)

    def px(self, x, y, c, jitter=5):
        if not (0 <= x < self.img.width and 0 <= y < self.img.height):
            return
        j = self.rng.randint(-jitter, jitter) if jitter else 0
        self.img.putpixel((x, y), tuple(max(0, min(255, ch + j)) for ch in c[:3]) + (255,))

    def rect(self, r, c, jitter=5):
        x0, y0, w, h = r
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                self.px(x, y, c, jitter)

    def box(self, u, v, w, h, d, c, jitter=5, faces=None):
        """Paints a model box's six faces (vanilla cube net) in colour c, shaded per face. Returns the face rects."""
        f = {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
             "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + d + w + d, v + d, w, h)}
        for name, r in f.items():
            col = (faces or {}).get(name, c)
            self.rect(r, shade(col, FACE_SHADE[name]), jitter)
        return f

    def save(self, name):
        self.img.save(ENTITY / f"{name}.png")


# ---------------------------------------------------------------- the Royal Army

ARMY = {
    #                 helm/plate        cloth (tabard, cape)  trim             crest            leg               skin
    "royal_soldier": ((176, 182, 194), (47, 79, 143), (224, 176, 64), (40, 90, 200), (58, 52, 62), (226, 178, 140)),
    "royal_lancer": ((206, 212, 222), (40, 70, 130), (236, 236, 240), (240, 240, 245), (64, 60, 70), (214, 168, 128)),
    "royal_rifleman": ((122, 90, 58), (47, 79, 143), (150, 110, 60), (110, 80, 50), (70, 58, 50), (198, 150, 112)),
    "fairy_hunter": ((40, 40, 48), (28, 28, 34), (176, 40, 40), (190, 34, 34), (30, 30, 36), (40, 40, 48)),
}


def army(name, seed):
    plate, cloth, trim, crest, leg, skin = ARMY[name]
    t = Tex(64, 64, seed)
    hunter, rifleman = name == "fairy_hunter", name == "royal_rifleman"
    head = t.box(0, 0, 8, 8, 8, plate)
    fx, fy, _, _ = head["front"]
    if hunter:  # closed black helm with a red slit
        t.rect((fx, fy + 3, 8, 1), (200, 30, 30), 8)
    else:  # open-faced helm (riflemen: a leather cap): face, eyes, cheek guards
        t.rect((fx + 1, fy + 3, 6, 5), skin, 4)
        t.px(fx + 2, fy + 4, (30, 30, 40), 0)
        t.px(fx + 5, fy + 4, (30, 30, 40), 0)
        t.rect((fx + 3, fy + 6, 2, 1), shade(skin, .75), 2)
        if rifleman:
            t.rect((fx, fy + 2, 8, 1), shade(plate, .7), 3)  # cap brim
    for side in ("right", "left", "back"):  # helm band
        x, y, w, h = head[side]
        t.rect((x, y + 2, w, 1), shade(trim, .9), 4)
    body = t.box(16, 16, 8, 12, 4, shade(plate, .9) if not rifleman else (96, 84, 70))
    bx, by, _, _ = body["front"]
    t.rect((bx, by + 10, 8, 2), shade(leg, 1.2), 3)  # belt
    t.rect((bx + 3, by + 10, 2, 2), trim, 3)
    arm = t.box(40, 16, 4, 12, 4, plate if not rifleman else (92, 80, 66))
    for face in ("front", "right", "left", "back"):
        x, y, w, h = arm[face]
        t.rect((x, y + 9, w, 3), (64, 56, 50), 4)  # gloves
    legs = t.box(0, 16, 4, 12, 4, leg)
    for face in ("front", "right", "left", "back"):
        x, y, w, h = legs[face]
        t.rect((x, y + 9, w, 3), (40, 32, 28), 3)  # boots
    t.box(0, 32, 1, 4, 7, crest)  # crest
    tab = t.box(16, 32, 7, 14, 1, cloth)  # tabard
    x, y, w, h = tab["front"]
    t.rect((x, y, w, 1), trim, 3)
    t.rect((x, y + h - 1, w, 1), trim, 3)
    if name == "royal_lancer":  # a white chevron
        for k in range(4):
            t.px(x + k, y + 3 + k, trim, 2)
            t.px(x + 6 - k, y + 3 + k, trim, 2)
    elif rifleman:  # a bandolier
        for k in range(7):
            t.px(x + k, y + 1 + k, (110, 80, 50), 3)
    else:  # a sigil: a small diamond
        cx, cy = x + 3, y + 5
        for dx, dy in ((0, -2), (-1, -1), (1, -1), (-2, 0), (2, 0), (-1, 1), (1, 1), (0, 2), (0, 0)):
            t.px(cx + dx, cy + dy, trim, 3)
    cape = t.box(34, 32, 8, 16, 1, cloth if not rifleman else (110, 80, 50))
    x, y, w, h = cape["back"]
    t.rect((x, y + h - 1, w, 1), trim, 3)
    for u in (0, 20):  # pauldrons
        p = t.box(u, 48, 5, 3, 5, plate)
        x, y, w, h = p["front"]
        t.rect((x, y + h - 1, w, 1), trim, 3)
    t.save(name)


# ---------------------------------------------------------------- Drained Husk

def husk():
    t = Tex(64, 64, 41)
    ash, rag, dead = (122, 116, 110), (88, 80, 72), (74, 106, 112)
    head = t.box(0, 0, 8, 8, 8, ash, 8)
    x, y, _, _ = head["front"]
    for ex in (x + 1, x + 5):  # hollow eyes with a faint teal ember
        t.rect((ex, y + 3, 2, 2), (20, 18, 22), 0)
        t.px(ex + 1, y + 3, (90, 180, 190), 0)
    t.rect((x + 3, y + 6, 2, 1), (40, 36, 36), 2)
    for k in range(4):  # a crack across the cheek
        t.px(x + 6 - (k // 2), y + 1 + k, (60, 56, 54), 0)
    body = t.box(16, 16, 8, 12, 4, rag, 8)
    bx, by, _, _ = body["front"]
    for k in range(5):  # torn hem
        t.px(bx + t.rng.randint(0, 7), by + 11, (0, 0, 0), 0)
    t.box(40, 16, 4, 12, 4, ash, 8)
    t.box(0, 16, 4, 12, 4, shade(rag, .85), 8)
    for u, v, w, h, d in ((0, 32, 2, 3, 2), (8, 32, 1, 2, 1), (12, 32, 3, 5, 3), (24, 32, 2, 3, 2), (32, 32, 2, 3, 2)):
        f = t.box(u, v, w, h, d, dead, 6)
        t.px(f["front"][0], f["front"][1], (120, 150, 150), 0)
    # Transparent corners of the net stay clear; fill the leg net's unused top-left with nothing.
    t.save("drained_husk")


# ---------------------------------------------------------------- Legion

def legion(tamed):
    t = Tex(128, 64, 7 if not tamed else 8)
    hide, belly, stripe, membrane, edge = (78, 106, 142), (232, 221, 192), (52, 72, 104), (226, 216, 190), (78, 106, 142)
    body = t.box(0, 0, 10, 8, 22, hide, 6, faces={"bottom": belly})
    x, y, w, h = body["top"]
    for k in range(2, h - 1, 4):  # stripes across the back
        t.rect((x, y + k, w, 1), stripe, 3)
    if tamed:  # a red harness and a saddle pad
        t.rect((x, y + 6, w, 1), (176, 40, 40), 2)
        t.rect((x + 1, y + 7, w - 2, 6), (120, 70, 40), 4)
        t.rect((x + 1, y + 7, w - 2, 1), (224, 176, 64), 2)
        for side in ("right", "left"):
            sx, sy, sw, sh = body[side]
            t.rect((sx + 6, sy, 1, sh), (176, 40, 40), 2)
    t.box(64, 0, 3, 10, 3, hide, 6)  # legs
    t.rect((64, 3 + 8, 12, 2), (40, 36, 40), 2)  # claws
    t.box(76, 0, 5, 4, 5, shade(hide, .85), 5, faces={"bottom": belly})  # snout
    t.px(76 + 5 + 1, 0 + 5 + 1, (20, 20, 24), 0)  # nostrils
    t.px(76 + 5 + 3, 0 + 5 + 1, (20, 20, 24), 0)
    t.box(96, 0, 1, 4, 1, (236, 228, 210), 3)  # horns
    neck = t.box(0, 30, 6, 6, 10, hide, 6, faces={"bottom": belly})
    head = t.box(32, 30, 8, 7, 8, hide, 6, faces={"bottom": belly})
    for side in ("right", "left"):  # amber eyes
        x, y, w, h = head[side]
        t.rect((x + 1, y + 2, 2, 2), (250, 190, 60), 0)
        t.px(x + 2, y + 2, (40, 20, 10), 0)
    for (u, v, w, d) in ((64, 13, 14, 10), (64, 24, 12, 8), (64, 33, 10, 7), (64, 41, 9, 6)):  # wings
        f = t.box(u, v, w, 1, d, membrane, 4)
        for name in ("top", "bottom"):
            x, y, fw, fh = f[name]
            t.rect((x, y, fw, 1), shade(edge, 1.0), 3)  # leading edge
            for k in range(2, fw, 4):  # ribs
                t.rect((x + k, y + 1, 1, fh - 1), shade(membrane, .82), 2)
    t.box(0, 46, 5, 4, 10, hide, 6, faces={"bottom": belly})
    t.box(30, 46, 3, 3, 10, hide, 6, faces={"bottom": belly})
    t.box(64, 48, 8, 1, 5, membrane, 4)  # tail fin
    t.save("legion_tamed" if tamed else "legion")


# ---------------------------------------------------------------- Exceed

COATS = [((242, 238, 230), (255, 250, 245)), ((43, 43, 51), (80, 80, 92)), ((232, 154, 74), (250, 220, 180))]


def exceed(i):
    fur, light = COATS[i]
    t = Tex(64, 32, 20 + i)
    head = t.box(0, 0, 8, 7, 7, fur, 4)
    x, y, w, h = head["front"]
    t.rect((x + 1, y + 2, 6, 5), light, 3)  # muzzle and face
    for ex in (x + 1, x + 5):  # big eyes
        t.rect((ex, y + 2, 2, 2), (30, 30, 40), 0)
        t.px(ex, y + 2, (255, 255, 255), 0)
    t.px(x + 3, y + 4, (230, 120, 140), 0)  # nose
    t.px(x + 4, y + 4, (230, 120, 140), 0)
    ear = t.box(30, 0, 2, 2, 1, fur, 3)
    t.px(ear["front"][0], ear["front"][1] + 1, (240, 160, 170), 0)
    body = t.box(0, 14, 6, 6, 4, fur, 4)
    x, y, w, h = body["front"]
    t.rect((x + 1, y + 1, 4, 5), light, 3)
    t.box(30, 4, 2, 4, 2, fur, 4)  # arms
    t.box(40, 4, 2, 4, 2, fur, 4)  # legs
    tail = t.box(20, 14, 1, 1, 6, fur, 4)
    t.box(36, 14, 6, 5, 1, (250, 250, 252), 3)  # wings are always white
    t.save(f"exceed_{i}")


# ---------------------------------------------------------------- Lacrima Mite

def mite():
    t = Tex(64, 32, 31)
    shell, crystal = (58, 51, 64), (127, 232, 240)
    body = t.box(0, 0, 6, 3, 8, shell, 6)
    x, y, w, h = body["top"]
    for k in range(1, h, 3):  # plates
        t.rect((x, y + k, w, 1), shade(shell, .7), 2)
    head = t.box(28, 0, 4, 3, 3, shade(shell, .9), 5)
    x, y, w, h = head["front"]
    t.px(x + 1, y + 1, (230, 50, 60), 0)
    t.px(x + 2, y + 1, (230, 50, 60), 0)
    for u, v, w, h, d in ((42, 0, 2, 4, 2), (50, 0, 1, 3, 1), (54, 0, 1, 2, 1)):
        f = t.box(u, v, w, h, d, crystal, 8)
        t.px(f["front"][0], f["front"][1], (240, 255, 255), 0)
    t.box(0, 12, 4, 1, 1, shade(shell, .8), 4)
    t.save("lacrima_mite")


# ---------------------------------------------------------------- Skyfin Ray

def ray():
    t = Tex(64, 64, 51)
    sky, under, edge = (108, 143, 184), (240, 230, 210), (70, 96, 132)
    body = t.box(0, 0, 12, 2, 12, sky, 5, faces={"bottom": under})
    x, y, w, h = body["top"]
    for _ in range(7):  # cream spots
        t.px(x + t.rng.randint(1, w - 2), y + t.rng.randint(1, h - 2), under, 4)
    t.rect((x + 3, y + 1, 2, 1), (20, 24, 34), 0)  # eyes near the front
    t.rect((x + 7, y + 1, 2, 1), (20, 24, 34), 0)
    for (u, v, w, d) in ((0, 14, 9, 10), (0, 25, 7, 6)):
        f = t.box(u, v, w, 1, d, sky, 5, faces={"bottom": under})
        x, y, fw, fh = f["top"]
        t.rect((x, y, fw, 1), edge, 3)
        t.rect((x, y + fh - 1, fw, 1), edge, 3)
        for _ in range(3):
            t.px(x + t.rng.randint(0, fw - 1), y + t.rng.randint(1, fh - 2), under, 4)
    t.box(40, 14, 2, 1, 3, edge, 4)  # head lobes
    t.box(0, 32, 1, 1, 14, edge, 4)  # tail
    t.save("skyfin_ray")


# ---------------------------------------------------------------- gear, eggs, lang

def put(img, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16:
        img.putpixel((x, y), c + (255,))


def outline(img):
    src = img.copy()
    for y in range(16):
        for x in range(16):
            if src.getpixel((x, y))[3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < 16 and 0 <= ny < 16 and src.getpixel((nx, ny))[3] and src.getpixel((nx, ny))[:3] != INK:
                    img.putpixel((x, y), INK + (255,))
                    break


def lance():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for i in range(0, 12):
        put(img, i, 15 - i, (120, 90, 60) if i < 4 else (200, 204, 214))
    for i in range(12, 16):
        put(img, i, 15 - i, (236, 238, 244))
    put(img, 13, 3, (200, 204, 214))
    put(img, 12, 2, (200, 204, 214))
    for x, y in ((8, 5), (9, 5), (8, 4), (7, 6), (9, 6), (10, 6)):  # pennant
        put(img, x, y, (47, 79, 143))
    put(img, 8, 6, (224, 176, 64))
    outline(img)
    return img


def rifle():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for i in range(1, 15):  # barrel
        put(img, i, 15 - i, (90, 92, 100) if i > 6 else (130, 92, 56))
        if i < 7:
            put(img, i + 1, 15 - i, (110, 76, 46))  # stock is wider
    for x, y in ((6, 8), (7, 8)):  # lacrima chamber
        put(img, x, y, (127, 232, 240))
    put(img, 4, 12, (180, 140, 70))  # trigger guard
    outline(img)
    return img


EGGS = ["royal_lancer", "royal_rifleman", "legion", "exceed_citizen", "lacrima_mite", "skyfin_ray", "drained_husk"]
NAMES = {
    "entity.arcaneguilds.royal_lancer": "Royal Lancer",
    "entity.arcaneguilds.royal_rifleman": "Royal Rifleman",
    "entity.arcaneguilds.legion": "Legion",
    "entity.arcaneguilds.exceed_citizen": "Exceed Citizen",
    "entity.arcaneguilds.lacrima_mite": "Lacrima Mite",
    "entity.arcaneguilds.skyfin_ray": "Skyfin Ray",
    "entity.arcaneguilds.drained_husk": "Drained Husk",
    "item.arcaneguilds.royal_lance": "Royal Lance",
    "item.arcaneguilds.royal_rifle": "Royal Rifle",
}


def main():
    for i, name in enumerate(ARMY):
        army(name, 100 + i)
    husk()
    legion(False)
    legion(True)
    for i in range(3):
        exceed(i)
    mite()
    ray()
    lance().save(ASSETS / "textures/item/royal_lance.png")
    rifle().save(ASSETS / "textures/item/royal_rifle.png")
    for item in ("royal_lance", "royal_rifle"):
        (ASSETS / f"models/item/{item}.json").write_text(json.dumps(
            {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{NS}:item/{item}"}}, indent=2) + "\n")
    for egg in EGGS:
        (ASSETS / f"models/item/{egg}_spawn_egg.json").write_text(json.dumps(
            {"parent": "minecraft:item/template_spawn_egg"}, indent=2) + "\n")
    lang_path = ASSETS / "lang/en_us.json"
    lang = json.loads(lang_path.read_text())
    lang.update(NAMES)
    for egg in EGGS:
        key = f"entity.{NS}.{egg}"
        lang[f"item.{NS}.{egg}_spawn_egg"] = lang[key] + " Spawn Egg"
    lang_path.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")
    print("wrote", len(ARMY) + 1 + 2 + 3 + 2, "entity textures, 2 items,", len(EGGS), "eggs and lang")


if __name__ == "__main__":
    main()
