#!/usr/bin/env python3
"""The 24 by 24 Arsenal pictures of the Holder items: every card, gun, key, sword, doll and staff has its own,
and so has every magic item of the other schools (drawn from its model in tools/art/voxel/magic_items.py).

    python3 tools/art/item_icons.py [sheet.png]

Writes textures/gui/items/<item>.png. Keys show their spirit, cut from the same models the game uses (tools/art/voxel).
Requip armours keep their own pictures (tools/art/voxel/build.py).
"""
import pathlib
import sys

from PIL import Image, ImageDraw

ROOT = pathlib.Path(__file__).resolve().parents[2]
OUT = ROOT / "common/src/main/resources/assets/arcaneguilds/textures/gui/items"
INK = "#231a2e"

# ------------------------------------------------------------------ cards: one 9 by 9 sign each on a painted field
HEART, BOLT, FLAME = ["..#...#..", ".###.###.", "#########", "#########", ".#######.", "..#####..", "...###...", "....#....", "........."], \
    [".....##..", "....##...", "...##....", "..#####..", "....##...", "...##....", "..##.....", "..#......", "........."], \
    ["....#....", "....##...", "...###.#.", ".#.####..", ".#######.", ".###+###.", ".##+++##.", "..#+++#..", "...###..."]
CARDS = {
    "the_lovers": ("#d84a6b", "#ffd9e2", HEART),
    "lightning": ("#3a3f9a", "#ffe45e", BOLT),
    "wind": ("#3f9a7c", "#e2fff0", ["..####...", ".#....#..", "......#..", "#######..", ".........", "########.", "........#", "....#...#", ".....###."]),
    "ice": ("#4f9fd6", "#f2fcff", ["....#....", ".#..#..#.", "..#.#.#..", "...###...", "#########", "...###...", "..#.#.#..", ".#..#..#.", "....#...."]),
    "the_sun": ("#e88a1f", "#fff0a0", ["....#....", ".#.....#.", "...###...", "..#####..", "#.#####.#", "..#####..", "...###...", ".#.....#.", "....#...."]),
    "the_tower": ("#6b5a86", "#e9ddf5", ["#.#.#.#..", "#######..", ".#####...", ".##+##...", ".#####...", ".##+##...", ".#####...", ".#####...", "#######.."]),
    "fortune": ("#7a3fa0", "#ffd76a", ["..#####..", ".#..#..#.", "#.#.#.#.#", "#..###..#", "####+####", "#..###..#", "#.#.#.#.#", ".#..#..#.", "..#####.."]),
    "fountain": ("#2f78c4", "#d8f4ff", ["....#....", "..#.#.#..", ".#..#..#.", ".#.###.#.", "....#....", "#########", ".#######.", "...###...", "..#####.."]),
    "the_star": ("#27408f", "#fff3b0", ["....#....", "....#....", "...###...", "#########", ".#######.", "..#####..", "..##.##..", ".##...##.", ".#.....#."]),
    "the_moon": ("#2b2a5e", "#f4ecc8", ["...###...", "..###....", ".###.....", ".###...#.", ".###.....", ".###....#", "..###..#.", "...#####.", "........."]),
    "the_world": ("#1f7a5c", "#ffe08a", ["..#####..", ".##..#.#.", "###..##.#", "####.##.#", "#.##..###", "#..#.####", "#...#####", ".#..###..", "..#####.."]),
    "ember": ("#b23a24", "#ffc25a", ["....#....", ".........", "..#...#..", "....#....", "...###...", "..##+##..", "..#+++#..", "...###...", "........."]),
    "spark": ("#5a4bb8", "#fff27a", ["....#....", ".#..#..#.", "..#...#..", "....#....", "###.#.###", "....#....", "..#...#..", ".#..#..#.", "....#...."]),
    "breeze": ("#7cc79a", "#ffffff", [".........", ".....##..", "....#..#.", ".......#.", ".######..", ".........", "...####..", ".......#.", "......#.."]),
    "brook": ("#3aa0b8", "#e6fdff", [".........", ".##...##.", "#..#.#..#", "....#....", ".##...##.", "#..#.#..#", "....#....", ".##...##.", "#..#.#..#"]),
    "mist": ("#8a93a8", "#f4f7ff", [".........", "...###...", ".##...##.", "#.......#", "#########", ".........", ".#######.", ".........", "..#####.."]),
    "cinder": ("#4a3038", "#ff8a3a", ["....#....", ".#.###.#.", "..##+##..", ".##+++##.", "##+++++##", ".##+++##.", "..##+##..", ".#.###.#.", "....#...."]),
    "squall": ("#4b6a78", "#dff6f2", ["#########", ".........", ".#######.", ".........", "..#####..", ".........", "...###...", ".........", "....#...."]),
    "rain": ("#365a9c", "#bfe4ff", ["...###...", ".#######.", "#########", ".........", "#..#..#..", ".#..#..#.", ".........", "..#..#..#", "...#..#.."]),
    "flare": ("#d6552a", "#fff0a8", FLAME),
}


def rgb(c):
    return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


def mix(c, d, t):
    return tuple(round(a + (b - a) * t) for a, b in zip(rgb(c), rgb(d)))


def outlined(img):
    """A one pixel ink edge around everything drawn, as on the other menu pictures."""
    out = img.copy()
    for y in range(24):
        for x in range(24):
            if img.getpixel((x, y))[3]:
                continue
            if any(0 <= x + i < 24 and 0 <= y + j < 24 and img.getpixel((x + i, y + j))[3] for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                out.putpixel((x, y), rgb(INK))
    return out


def new():
    img = Image.new("RGBA", (24, 24))
    return img, ImageDraw.Draw(img)


def card(field, sign, rows):
    img, d = new()
    d.rectangle((4, 1, 19, 22), fill="#f3e6c4")
    d.rectangle((5, 2, 18, 21), fill=field)
    for y in range(12, 22):
        d.line((5, y, 18, y), fill=mix(field, INK, (y - 11) / 24))
    for x, y in ((5, 2), (18, 2), (5, 21), (18, 21)):
        img.putpixel((x, y), rgb("#f3e6c4"))
    for x, y in ((7, 4), (16, 4), (7, 19), (16, 19)):
        img.putpixel((x, y), rgb(sign))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                img.putpixel((x + 8, y + 8), rgb(sign) if c == "#" else mix(sign, field, .55))
    return outlined(img)


# ------------------------------------------------------------------ guns: metal, stock, glow; what makes each one itself
GUNS = {
    "iron_pistol": ("pistol", "#8d95a3", "#6b4226", "#c9d2de", "flint"),
    "brass_revolver": ("revolver", "#c79a3c", "#5a3420", "#ffe29a", ""),
    "buckshot_pistol": ("pistol", "#5f6672", "#7a4a28", "#d9c08a", "bell"),
    "alzack_revolvers": ("twin", "#a9b2c2", "#3f2a22", "#e8eef8", "revolver"),
    "spark_revolver": ("revolver", "#6b74c8", "#2d2a55", "#ffe45e", "bolt"),
    "cinder_pistol": ("pistol", "#4a3a3c", "#7c2f1e", "#ff8a3a", "embers"),
    "frost_repeater": ("pistol", "#8fd0ea", "#2f5a86", "#f2fcff", "ice"),
    "twin_hunter": ("twin", "#6f7a5a", "#5a3b20", "#d6c27a", ""),
    "twin_vipers": ("twin", "#4d9a54", "#2c2340", "#b7f05a", "revolver"),
    "thunderclap": ("revolver", "#3b4270", "#231c38", "#ffd83a", "bigbolt"),
    "scout_carbine": ("short", "#7c8590", "#8a5a30", "#c9d2de", ""),
    "oak_musket": ("long", "#6a6e76", "#9a6a34", "#d8b070", "bands"),
    "gale_rifle": ("long", "#7fc4a4", "#e6efe8", "#dffff0", "wings"),
    "hunter_rifle": ("long", "#565c52", "#6d4524", "#9ad0ff", "scope"),
    "bisca_rifle": ("long", "#59606e", "#3f7a4e", "#ff9ab8", "scope"),
    "ember_carbine": ("short", "#6a4038", "#8f2f1c", "#ffb03a", "embers"),
    "storm_musket": ("long", "#4a5590", "#2b2f52", "#ffe45e", "bolt"),
    "starfall_rifle": ("long", "#38407e", "#1f2350", "#fff3b0", "star"),
    "glacier_lance": ("long", "#a6e2f4", "#3f7fb4", "#ffffff", "lance"),
    "royal_fiore": ("long", "#e8c35a", "#8c2438", "#fff4c8", "crown"),
}


def hand_gun(d, x, y, metal, stock, light, drum, bell=False):
    dark = mix(metal, INK, .4)
    d.rectangle((x + 4, y + 2, x + 15, y + 4), fill=metal)
    d.line((x + 4, y + 2, x + 15, y + 2), fill=mix(metal, "#ffffff", .45))
    if bell:
        d.rectangle((x + 14, y, x + 16, y + 6), fill=metal)
        d.line((x + 16, y, x + 16, y + 6), fill=light)
    d.rectangle((x + 2, y + 2, x + 6, y + 6), fill=dark)
    if drum:
        d.rectangle((x + 5, y + 3, x + 9, y + 7), fill=light)
        d.line((x + 7, y + 3, x + 7, y + 7), fill=dark)
    d.polygon([(x + 1, y + 6), (x + 5, y + 6), (x + 4, y + 13), (x, y + 13)], fill=stock)
    d.line((x + 6, y + 8, x + 8, y + 8), fill=dark)


def gun(kind, metal, stock, light, mark):
    img, d = new()
    if kind == "twin":
        hand_gun(d, 1, 2, mix_hex(metal, INK, .25), mix_hex(stock, INK, .25), light, mark == "revolver")
        hand_gun(d, 5, 8, metal, stock, light, mark == "revolver")
    elif kind in ("pistol", "revolver"):
        hand_gun(d, 3, 6, metal, stock, light, kind == "revolver", mark == "bell")
    else:                                               # a rifle, laid from the lower left to the upper right
        end = 21 if kind == "long" else 18
        for i in range(6, end):
            for w in (0, 1):
                img.putpixel((i + w, 22 - i), rgb(metal) if w else mix(metal, "#ffffff", .4))
        for i in range(0, 8):                           # stock
            w = 4 if i < 4 else 2
            d.line((1 + i, 21 - i - 1, 1 + i + w // 2, 21 - i + w // 2), fill=stock)
            d.line((1 + i, 21 - i, 1 + i + w // 2, 21 - i + w // 2 + 1 if i < 4 else 22 - i), fill=mix(stock, INK, .15))
        for i in range(8, 13):
            img.putpixel((i + 2, 23 - i), rgb(stock))
        d.line((9, 17, 11, 19), fill=mix(metal, INK, .4))
    m = mark
    if m == "flint":
        d.rectangle((6, 5, 8, 7), fill=light)
    if m in ("bolt", "bigbolt"):
        at = [(17, 13), (15, 16), (18, 16), (16, 20)] if kind != "revolver" or m == "bolt" else [(18, 11), (14, 16), (18, 16), (14, 22)]
        d.line(at, fill=light, width=1)
        if m == "bigbolt":
            d.line([(x + 1, y) for x, y in at], fill=light)
            d.line([(16, 1), (18, 3), (17, 5)], fill=light)
    if m == "embers":
        for x, y in ((19, 5), (21, 8), (17, 3), (20, 11)) if kind == "pistol" else ((20, 8), (22, 5), (17, 2), (14, 3)):
            img.putpixel((x, y), rgb(light))
            img.putpixel((x, y + 1), mix(light, "#c8301a", .6))
    if m == "ice":
        d.line((9, 12, 9, 13), fill=light)
        for x, h in ((11, 2), (14, 3), (17, 2)):
            d.line((x, 11, x, 11 + h), fill=light)
    if m == "bands":
        for i in (11, 15, 19):
            d.line((i, 22 - i, i + 1, 23 - i), fill=light)
    if m == "wings":
        for k in range(3):
            d.line((6 + k * 2, 9 - k, 2 + k * 3, 6 - k * 2), fill=light)
    if m == "scope":
        d.line((8, 11, 13, 6), fill=INK, width=2)
        d.point([(14, 5), (7, 12)], fill=light)
    if m == "star":
        for x, y in ((5, 5), (17, 14)):
            d.line((x - 2, y, x + 2, y), fill=light)
            d.line((x, y - 2, x, y + 2), fill=light)
    if m == "lance":
        d.polygon([(17, 4), (23, 0), (20, 7)], fill=light)
        d.polygon([(12, 7), (13, 2), (15, 6)], fill=mix(metal, "#ffffff", .5))
    if m == "crown":
        d.polygon([(3, 9), (3, 3), (5, 6), (7, 2), (9, 6), (11, 3), (11, 9)], fill=metal)
        d.point([(5, 8), (7, 8), (9, 8)], fill=stock)
    return outlined(img)


def mix_hex(c, d, t):
    return "#%02x%02x%02x" % mix(c, d, t)[:3]


# ------------------------------------------------------------------ swords, dolls and staves
def blade(steel, guard, grip, extra, thick=2):
    img, d = new()
    for i in range(7, 22):
        for w in range(thick):
            if i + w < 23:
                img.putpixel((i + w, 23 - i), mix(steel, "#ffffff", .5) if w == 0 else rgb(steel) if w == 1 else mix(steel, INK, .3))
    d.line((5, 14, 9, 18), fill=guard, width=2)
    d.line((2, 21, 6, 17), fill=grip, width=2)
    extra(img, d)
    return outlined(img)


def sword_icons():
    def weights(img, d):
        for x, y in ((11, 13), (15, 9)):
            d.rectangle((x, y, x + 3, y + 3), fill="#7d8088")
            d.line((x, y, x + 3, y), fill="#b4b8c0")

    def magnet(img, d):
        d.arc((2, 1, 11, 10), 90, 360, fill="#c23a3a", width=2)
        d.rectangle((6, 9, 7, 10), fill="#e8eef8")
        d.rectangle((10, 5, 11, 6), fill="#e8eef8")

    def seals(img, d):
        for i in (10, 14, 18):
            d.line((i - 1, 22 - i, i + 3, 26 - i - 1), fill="#f4ecd2")
            d.point((i + 1, 24 - i), fill="#c23a5a")

    def crescent(img, d):
        d.arc((1, 0, 16, 15), 170, 290, fill="#b98af0", width=2)
        d.point([(19, 14), (21, 11), (16, 18)], fill="#e2ccff")

    sheath, d = new()
    for i in range(3, 21):
        for w in range(3):
            sheath.putpixel((i + w, 22 - i + w // 2), rgb(["#7a6c8e", "#54486a", "#3a3150"][w]))
    for i in (7, 13, 18):
        d.line((i, 21 - i, i + 3, 24 - i), fill="#a9a4a0")
        d.rectangle((i + 2, 24 - i, i + 4, 26 - i), fill="#8a8680")
    d.line((3, 9, 9, 15), fill="#d8b04a")
    return {
        "weighted_practice_blade": blade("#b98a54", "#6b4226", "#4a2f1e", weights),
        "stone_weighted_scabbard": outlined(sheath),
        "lodestone_sword": blade("#6f7888", "#3a4150", "#2a2433", magnet, 3),
        "sealed_gravity_blade": blade("#8f7fd0", "#d8b04a", "#2f2550", seals, 3),
        "archenemy": blade("#d6d0ea", "#e0b84e", "#8c2438", crescent, 3),
    }


def totem(d, x, y, body, face, horns):
    d.rectangle((x, y, x + 6, y + 9), fill=body)
    d.line((x, y, x, y + 9), fill=mix(body, "#ffffff", .35))
    d.line((x, y + 4, x + 6, y + 4), fill=mix(body, INK, .4))
    d.point([(x + 2, y + 2), (x + 4, y + 2)], fill=face)
    d.line((x + 2, y + 7, x + 4, y + 7), fill=face)
    if horns:
        d.point([(x, y - 1), (x + 6, y - 1)], fill=horns)


def doll_icons():
    wood, soul = "#a8743c", "#6ff0a0"
    out = {}
    img, d = new()
    d.rectangle((8, 3, 15, 21), fill=wood)
    d.line((8, 3, 8, 21), fill="#d8a868")
    d.rectangle((6, 1, 17, 4), fill="#7a4e26")
    for y in (10, 15):
        d.line((8, y, 15, y + 1), fill="#d23f4e")
    d.point([(10, 7), (13, 7)], fill=soul)
    d.line((10, 19, 13, 19), fill="#4a2c16")
    d.line((16, 11, 20, 17), fill="#d23f4e")
    out["threaded_wood_totem"] = outlined(img)
    img, d = new()
    for x, y, c in ((2, 3, "#5ad08a"), (12, 9, "#b06ae0")):
        d.rectangle((x, y, x + 8, y + 2), fill=wood)
        d.rectangle((x, y + 9, x + 8, y + 11), fill=wood)
        d.rectangle((x + 1, y + 3, x + 7, y + 8), fill=c)
        for k in (4, 6, 8):
            d.line((x + 1, y + k, x + 7, y + k), fill=mix(c, INK, .3))
    d.line([(10, 10), (12, 5), (18, 3), (21, 6)], fill="#5ad08a")
    out["carved_soul_spools"] = outlined(img)
    img, d = new()
    d.ellipse((3, 3, 20, 20), outline=soul)
    d.rectangle((8, 7, 15, 13), fill="#efe6d2")
    d.polygon([(8, 14), (15, 14), (13, 18), (10, 18)], fill="#efe6d2")
    d.rectangle((9, 9, 10, 11), fill="#7a2fa0")
    d.rectangle((13, 9, 14, 11), fill="#7a2fa0")
    for x, y in ((1, 9), (19, 9), (10, 0)):
        d.rectangle((x, y, x + 3, y + 4), fill=wood)
        d.point((x + 1, y + 1), fill=soul)
    out["masked_orbit_totems"] = outlined(img)
    img, d = new()
    d.ellipse((4, 7, 19, 22), outline="#d8b04a", width=3)
    d.ellipse((6, 9, 17, 20), outline="#8a6a24")
    totem(d, 8, 1, "#7a4fb0", soul, "#e8d8ff")
    out["soul_totem_ring"] = outlined(img)
    img, d = new()
    for x, y, c, f in ((1, 3, "#c8503c", "#ffe08a"), (16, 3, "#3f78c8", "#d8f4ff"), (2, 13, "#5a9a4a", "#eaffc0"), (15, 13, "#c89a3a", "#4a2c16"),
                       (8, 7, "#7a4fb0", soul)):
        totem(d, x, y, c, f, mix(c, "#ffffff", .5))
    out["soul_dolls"] = outlined(img)
    return out


def staff(d, x0, y0, x1, y1, wood):
    d.line((x0, y0, x1, y1), fill=wood, width=2)
    d.line((x0, y0, x1, y1), fill=mix(wood, "#ffffff", .3))


def gem(d, x, y, c, r=2):
    d.polygon([(x - r, y), (x, y - r), (x + r, y), (x, y + r)], fill=c)
    d.point((x - 1 if r > 1 else x, y - 1 if r > 1 else y), fill="#ffffff")


def staff_icons():
    out = {}
    img, d = new()
    staff(d, 3, 21, 16, 8, "#7fa05a")
    for x, y in ((7, 15), (11, 11)):
        d.line((x, y, x - 3, y - 2), fill="#b8d88a")
    gem(d, 18, 5, "#5ac8e8", 3)
    out["lacrima_reed_staff"] = outlined(img)
    img, d = new()
    staff(d, 3, 21, 13, 11, "#8a5a30")
    d.line([(13, 11), (13, 4), (15, 2)], fill="#8a5a30", width=2)
    d.line([(13, 11), (20, 10), (21, 8)], fill="#8a5a30", width=2)
    gem(d, 18, 5, "#f0a03a", 3)
    out["lacrima_fork_staff"] = outlined(img)
    img, d = new()
    staff(d, 3, 21, 14, 10, "#5a4a80")
    d.arc((10, 1, 22, 13), 200, 80, fill="#c89af0", width=2)
    gem(d, 16, 7, "#e86ad8", 2)
    for x, y in ((3, 6), (7, 3), (20, 17)):
        d.point([(x, y), (x + 1, y), (x, y + 1)], fill="#c89af0")
    out["illusion_lacrima_staff"] = outlined(img)
    img, d = new()
    for k, c in enumerate(("#5ac8e8", "#f0c84a", "#e86a6a")):
        d.ellipse((5 + k, 1 + k * 3, 21 - k, 7 + k * 3), outline=c)
    staff(d, 6, 22, 12, 3, "#6a4a2c")
    staff(d, 18, 22, 14, 3, "#3f4a6a")
    out["layered_circle_staves"] = outlined(img)
    img, d = new()
    for x, top, c, w in ((2, 7, "#e85a4a", "#5a3a22"), (21, 7, "#5ad08a", "#5a3a22"), (6, 4, "#f0c84a", "#3f4a6a"), (17, 4, "#b06ae0", "#3f4a6a"),
                         (12, 2, "#5ac8e8", "#8a6a24")):
        staff(d, 12 + (x - 12) // 3, 22, x, top, w)
        gem(d, x, top, c, 2)
    d.rectangle((9, 15, 14, 16), fill="#2f6ab0")
    out["five_magic_staves"] = outlined(img)
    return out


# ------------------------------------------------------------------ keys: the spirit behind the gate, and the metal of its key
GOLD = "leo aries aquarius gemini capricorn taurus cancer virgo libra scorpio sagittarius pisces ophiuchus".split()


def keys():
    sys.path.insert(0, str(ROOT / "tools/art/voxel"))
    import build
    import numpy as np
    out = {}
    for model in build.all_spirits():
        name = model.name.removeprefix("spirit_").removeprefix("key_")
        size = dict(yaw=24, w=240, h=264, px=6)
        shot, empty = build.render([model], **size), build.render([model], **{**size, "px": .001})
        alpha = np.where((shot == empty).all(axis=2), 0, 255).astype("uint8")
        img = Image.fromarray(np.dstack([shot, alpha]))
        img = img.crop(img.getbbox())
        if img.height > img.width * 1.25:              # a tall spirit shows its head and shoulders
            img = img.crop((0, 0, img.width, round(max(img.width, img.height * .55))))
            img = img.crop(img.getbbox())
        img.thumbnail((22, 22), Image.LANCZOS)
        img.putalpha(img.getchannel("A").point(lambda a: 255 if a > 110 else 0))
        base = Image.new("RGBA", (24, 24))
        base.paste(img, ((22 - img.width) // 2 + 1, 22 - img.height), img)
        base = outlined(base)
        key, d = new()
        metal = "#f2c640" if name in GOLD else "#c4cedd"
        d.rectangle((17, 13, 21, 16), outline=metal)
        d.line((19, 17, 19, 22), fill=metal)
        d.line((20, 20, 21, 20), fill=metal)
        d.line((20, 22, 21, 22), fill=metal)
        base.alpha_composite(outlined(key))
        out["key_" + {"plue": "canis_minor"}.get(name, name)] = base
    return out


# ------------------------------------------------------------------ the other schools' magic items, cut from their models
def magic_items():
    sys.path.insert(0, str(ROOT / "tools/art/voxel"))
    import magic_items as items
    import numpy as np
    from voxkit import render
    out = {}
    for make in items.ALL:
        model = make()
        hold = model.flags[0]

        def limb(b):
            return limb(model.bones[b.parent]) if b.parent else b.name
        filled = {limb(b) for b in model.bones.values() if b.boxes}
        for b in model.bones.values():                 # of a pair, one is enough
            if limb(b) == "left_arm" and "right_arm" in filled or limb(b) == "left_leg":
                b.boxes = []
        yaw = -48 if hold == "worn" and "right_arm" in filled and "body" not in filled or "right_leg" in filled else 24
        pose = {"blade": {"sw": (-72, 0, 42)}, "staff": {"aim_r": (0, 0, 40)}, "rifle": {"aim_r": (0, 50, 0)}}.get(hold, {})
        shot = render([model], yaw=yaw, w=800, h=1000, px=11, floor=26, bg=(1, 2, 3), poses={0: pose})
        alpha = np.where((shot == (1, 2, 3)).all(axis=2), 0, 255).astype("uint8")
        img = Image.fromarray(np.dstack([shot, alpha]))
        img = img.crop(img.getbbox())
        if hold == "staff":                            # the head of a staff says which one it is
            img = img.crop((round(img.width * .36), 0, img.width, round(img.height * .64)))
            img = img.crop(img.getbbox())
        img.thumbnail((22, 22), Image.LANCZOS)
        img.putalpha(img.getchannel("A").point(lambda a: 255 if a > 100 else 0))
        base, _ = new()
        base.paste(img, ((24 - img.width) // 2, (24 - img.height) // 2), img)
        out[model.name] = outlined(base)
    return out


def main():
    icons = {"card_" + k: card(*v) for k, v in CARDS.items()}
    icons |= {"gun_" + k: gun(*v) for k, v in GUNS.items()}
    icons |= {"gear_gravity_sword_" + k: v for k, v in sword_icons().items()}
    icons |= {"gear_seith_magic_" + k: v for k, v in doll_icons().items()}
    icons |= {"gear_edolas_staves_" + k: v for k, v in staff_icons().items()}
    icons |= keys()
    icons |= magic_items()
    OUT.mkdir(parents=True, exist_ok=True)
    for name, img in icons.items():
        img.save(OUT / (name + ".png"))
    if len(sys.argv) > 1:
        sheet = Image.new("RGBA", (15 * 80, (len(icons) + 14) // 15 * 80), "#f4e4c2")
        for i, img in enumerate(icons.values()):
            big = img.resize((72, 72), Image.NEAREST)
            sheet.paste(big, (i % 15 * 80 + 4, i // 15 * 80 + 4), big)
        sheet.save(sys.argv[1])
    print(len(icons), "pictures")


if __name__ == "__main__":
    main()
