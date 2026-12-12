#!/usr/bin/env python3
"""Item art for plan step E3.3 (legendary and illegal arms). Original pixel art, drawn by code.

  textures/item/<arm>.png           16x16 icons, held diagonally like vanilla swords (handle bottom left)
  textures/mob_effect/softened.png  the Rose Sword's debuff icon (18x18)
  models/item/<arm>.json            handheld models
  lang entries                      names and one-line descriptions

Run from the repository root:
    python3 tools/art/edolas/make_arms.py
"""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path("common/src/main/resources/assets/arcaneguilds")
NS = "arcaneguilds"
INK = (24, 20, 28)

ARMS = {
    "sealed_flame_blade": ("Sealed Flame Blade",
                           "Hold use, then release: a sweep of sealed flame burns the mobs in front of you."),
    "air_shatter_cannon": ("Air Shatter Cannon",
                           "Hold use, then release: a blast of air throws back the mobs in front of you."),
    "ten_form_spear": ("Ten-Form Spear",
                       "Hold use, then release: a thrust in the spear's form. Sneak-use to change form."),
    "shifting_greatsword": ("Shifting Greatsword", "Each hit in a combo makes the blade reach further."),
    "conductors_baton": ("Conductor's Baton", "Use to draw mobs in; sneak-use to push them away."),
    "rose_sword": ("Rose Sword", "Each hit softens the target's armour, up to three times."),
}


def diag(n):
    """Pixels of the diagonal from the handle (bottom left) to the tip (top right): (x, y) for step i."""
    return [(i, 15 - i) for i in range(n)]


def put(img, x, y, c):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), c + (255,) if len(c) == 3 else c)


def outline(img):
    """A one-pixel ink outline around everything drawn, like vanilla items."""
    src = img.copy()
    for y in range(img.height):
        for x in range(img.width):
            if src.getpixel((x, y))[3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < img.width and 0 <= ny < img.height and src.getpixel((nx, ny))[3] and src.getpixel((nx, ny))[:3] != INK:
                    img.putpixel((x, y), INK + (255,))
                    break


def blade(img, start, end, edge, body, width=1):
    """A diagonal blade from step start to end: a light edge above, the body below."""
    for i in range(start, end):
        x, y = i, 15 - i
        put(img, x, y, body)
        put(img, x + 1, y, edge)  # upper edge catches the light
        if width > 1:
            put(img, x, y - 1, edge)
            put(img, x - 1, y, body)
        if width > 2:
            put(img, x + 1, y - 1, edge)
            put(img, x - 1, y + 1, body)


def handle(img, n, wrap, cap):
    for i in range(1, n):
        put(img, i, 15 - i, wrap if i % 2 else tuple(max(0, c - 40) for c in wrap))
    put(img, 0, 15, cap)


def guard(img, at, c, size=2):
    x, y = at, 15 - at
    for k in range(-size, size + 1):
        put(img, x + k, y + k, c)


def flame_blade():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    handle(img, 4, (150, 40, 34), (200, 160, 70))
    guard(img, 4, (110, 100, 96))
    blade(img, 5, 14, (190, 186, 196), (70, 66, 78), width=2)
    for i in (7, 10, 12):  # the seals: glowing runes along the dark blade
        put(img, i, 15 - i, (255, 150, 60))
    put(img, 14, 1, (255, 210, 120))
    put(img, 15, 0, (255, 120, 40))
    put(img, 13, 0, (255, 170, 70))
    outline(img)
    return img


def air_cannon():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    brass, dark, mid, core = (214, 172, 92), (120, 86, 40), (176, 130, 64), (150, 240, 255)
    for x in range(1, 13):  # a straight barrel with two bands
        for y in range(5, 9):
            c = brass if y == 5 else dark if y == 8 else mid
            if x in (4, 10):
                c = (240, 210, 140) if y < 7 else brass
            put(img, x, y, c)
    for y in range(4, 10):  # muzzle ring
        put(img, 13, y, (240, 210, 140) if y in (4, 9) else dark)
    put(img, 14, 6, (60, 50, 44))
    put(img, 14, 7, (60, 50, 44))
    for x, y in ((6, 6), (7, 6), (6, 7), (7, 7)):  # the lacrima core in a window
        put(img, x, y, core)
    put(img, 6, 6, (230, 255, 255))
    for x, y in ((3, 9), (3, 10), (4, 10), (4, 11), (4, 12)):  # grip
        put(img, x, y, (90, 60, 40))
    outline(img)
    return img


def ten_form_spear():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for i in range(0, 11):
        put(img, i, 15 - i, (120, 84, 52) if i % 3 else (90, 62, 40))
    for i, c in zip((3, 5, 7, 9), ((255, 122, 46), (155, 232, 255), (90, 95, 115), (255, 217, 74))):
        put(img, i, 15 - i, c)  # one gem per form
    blade(img, 11, 15, (236, 236, 240), (150, 152, 168), width=2)
    put(img, 15, 0, (255, 255, 255))
    guard(img, 10, (200, 170, 90), 1)
    outline(img)
    return img


def greatsword():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    handle(img, 3, (60, 50, 70), (217, 183, 106))
    guard(img, 3, (217, 183, 106), 2)
    blade(img, 4, 14, (240, 228, 196), (176, 150, 92), width=3)
    for i in (6, 9, 12):  # the joints where the blade shifts
        put(img, i, 15 - i, (90, 70, 40))
    outline(img)
    return img


def baton():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for i in range(3, 13):
        put(img, i, 15 - i, (240, 240, 232) if i % 2 else (210, 210, 204))
    for i in range(0, 3):
        put(img, i, 15 - i, (40, 36, 44))
    put(img, 3, 12, (200, 170, 90))
    for x, y in ((13, 2), (14, 1), (13, 1), (14, 2)):
        put(img, x, y, (143, 227, 194))
    put(img, 15, 0, (220, 255, 240))
    outline(img)
    return img


def rose_sword():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    handle(img, 3, (60, 110, 60), (200, 60, 90))
    rose = (232, 80, 122)
    for x, y in ((3, 11), (4, 12), (2, 12), (3, 13), (4, 11), (2, 11)):  # rose guard
        put(img, x, y, rose)
    put(img, 3, 12, (255, 179, 199))
    for i in range(4, 15):  # slim blade
        put(img, i, 15 - i, (240, 196, 210) if i % 2 else (220, 150, 172))
    put(img, 15, 0, (255, 230, 236))
    outline(img)
    return img


def softened_icon():
    img = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    plate, rose = (170, 170, 186), (232, 80, 122)
    for y in range(3, 15):  # a shield plate
        half = 6 if y < 10 else 6 - (y - 9)
        for x in range(9 - half, 9 + half):
            put(img, x, y, plate if (x + y) % 5 else (140, 140, 156))
    for x, y in ((8, 4), (9, 5), (8, 6), (9, 7), (10, 8), (9, 9), (8, 10), (9, 11)):  # the crack
        put(img, x, y, (40, 36, 48))
    for x, y in ((12, 11), (13, 11), (12, 12), (13, 12), (14, 12), (13, 13)):  # a petal
        put(img, x, y, rose)
    outline(img)
    return img


def main():
    tex = ASSETS / "textures/item"
    makers = {"sealed_flame_blade": flame_blade, "air_shatter_cannon": air_cannon, "ten_form_spear": ten_form_spear,
              "shifting_greatsword": greatsword, "conductors_baton": baton, "rose_sword": rose_sword}
    for name, make in makers.items():
        make().save(tex / f"{name}.png")
        model = {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{NS}:item/{name}"}}
        (ASSETS / f"models/item/{name}.json").write_text(json.dumps(model, indent=2) + "\n")
    softened_icon().save(ASSETS / "textures/mob_effect/softened.png")
    lang_path = ASSETS / "lang/en_us.json"
    lang = json.loads(lang_path.read_text())
    for name, (title, desc) in ARMS.items():
        lang[f"item.{NS}.{name}"] = title
        lang[f"item.{NS}.{name}.desc"] = desc
    lang[f"effect.{NS}.softened"] = "Softened"
    lang_path.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")
    print("wrote", len(makers), "arms, the Softened icon and lang")


if __name__ == "__main__":
    main()
