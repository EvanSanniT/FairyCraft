"""Generates every FairyCraft armour set's look (Evan, Dec 20 2026):

* 16x16 inventory icons per set and slot (textures/item/armour/<set>_<slot>.png), shared by the real piece and its
  cosmetic copy, picked by the item model overrides on predicate arcaneguilds:armour_set = index/64;
* a 3D worn model per family (extra raised cubes: crests, pauldrons, plates, collars, cuffs) and a 128x128 texture
  per set painted onto those cubes (textures/entity/armour/<set>.png);
* the Java tables (magic/client/ArmourModels.java) and the item models.

Run from the repo root: python3 tools/art/armour/make_set_armour.py
"""
import json, os, random, sys
sys.path.insert(0, os.path.dirname(__file__))
from sets import SETS
from PIL import Image

ROOT = os.getcwd()
ASSETS = os.path.join(ROOT, "common/src/main/resources/assets/arcaneguilds")
SLOTS = ["head", "chest", "legs", "feet"]
TEX = 128


def rgb(c):
    return ((c >> 16) & 255, (c >> 8) & 255, c & 255)


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def dark(c, t):
    return mix(c, (12, 10, 20), t)


def light(c, t):
    return mix(c, (255, 255, 250), t)


# ------------------------------------------------------------------ 3D cubes per family
# (part, slot, x, y, z, w, h, d, inflate, role). Arm and leg cubes are written for the right side; the left side
# reuses them mirrored. Body/head cubes are listed in full.
FAMILY = {
    "plate": [
        ("head", "head", -4, -8, -4, 8, 8, 8, .8, "helm"),
        ("head", "head", -1, -11, -3, 2, 3, 7, 0, "trim"),
        ("head", "head", -4, -6, -4, 8, 1, 8, 1.05, "trim"),
        ("body", "chest", -4, 0, -2, 8, 12, 4, .85, "base"),
        ("body", "chest", -3, 1, -3, 6, 6, 1, .4, "emblem"),
        ("body", "chest", -3, -1, -3, 6, 2, 6, .3, "trim"),
        ("arm", "chest", -4, -3, -3, 5, 4, 6, .35, "base"),
        ("arm", "chest", -4, 0, -3, 5, 1, 6, .45, "trim"),
        ("arm", "chest", -3, 4, -2, 4, 6, 4, .6, "base"),
        ("body", "legs", -4, 10, -2, 8, 2, 4, 1.15, "trim"),
        ("body", "legs", -3, 11, -3, 6, 3, 1, .5, "base"),
        ("leg", "legs", -2, 0, -2, 4, 8, 4, .55, "base"),
        ("leg", "legs", -1, 4, -3, 2, 2, 1, .4, "trim"),
        ("leg", "feet", -2, 7, -2, 4, 5, 4, .85, "base"),
        ("leg", "feet", -2, 10, -3, 4, 2, 1, .75, "trim"),
    ],
    "robe": [
        ("head", "head", -4, -8, -4, 8, 8, 8, .7, "hood"),
        ("head", "head", -3, -6, 3, 6, 6, 2, .4, "base"),
        ("body", "chest", -4, 0, -2, 8, 12, 4, .7, "base"),
        ("body", "chest", -4, -1, -3, 8, 2, 6, .25, "trim"),
        ("body", "chest", -4, 6, -2, 8, 2, 4, .95, "emblem"),
        ("arm", "chest", -3, -2, -2, 4, 7, 4, .65, "base"),
        ("arm", "chest", -4, 5, -3, 6, 5, 6, .2, "base"),
        ("leg", "legs", -2, 0, -2, 4, 12, 4, .75, "base"),
        ("leg", "legs", -2, 10, -2, 4, 2, 4, 1.0, "trim"),
        ("leg", "feet", -2, 10, -2, 4, 2, 4, .5, "base"),
        ("leg", "feet", -2, 11, -3, 4, 1, 1, .55, "trim"),
    ],
    "coat": [
        ("head", "head", -4, -10, -4, 8, 3, 8, .4, "base"),
        ("head", "head", -5, -8, -5, 10, 1, 10, .2, "trim"),
        ("head", "head", -4, -8, -4, 8, 1, 8, .55, "accent"),
        ("body", "chest", -4, 0, -2, 8, 12, 4, .65, "base"),
        ("body", "chest", -3, 0, -3, 2, 7, 1, .2, "trim"),
        ("body", "chest", 1, 0, -3, 2, 7, 1, .2, "trim"),
        ("body", "chest", -4, 12, 1, 8, 5, 1, .6, "base"),
        ("arm", "chest", -3, -2, -2, 4, 12, 4, .55, "base"),
        ("arm", "chest", -3, 7, -2, 4, 2, 4, .8, "trim"),
        ("arm", "chest", -4, -3, -3, 5, 1, 6, .3, "accent"),
        ("leg", "legs", -2, 0, -2, 4, 9, 4, .45, "base"),
        ("body", "legs", -4, 10, -2, 8, 2, 4, 1.05, "emblem"),
        ("leg", "feet", -2, 5, -2, 4, 7, 4, .8, "boot"),
        ("leg", "feet", -2, 5, -2, 4, 2, 4, 1.1, "trim"),
    ],
    "leather": [
        ("head", "head", -4, -8, -4, 8, 4, 8, .6, "base"),
        ("head", "head", -4, -4, -1, 1, 4, 3, .65, "fur"),
        ("head", "head", 3, -4, -1, 1, 4, 3, .65, "fur"),
        ("body", "chest", -4, 0, -2, 8, 12, 4, .55, "base"),
        ("body", "chest", -4, -1, -3, 8, 2, 6, .5, "fur"),
        ("body", "chest", -3, 0, -3, 1, 12, 1, .3, "trim"),
        ("body", "chest", 2, 0, -3, 1, 12, 1, .3, "trim"),
        ("arm", "chest", -4, -3, -3, 5, 3, 6, .3, "base"),
        ("arm", "chest", -3, 6, -2, 4, 4, 4, .7, "trim"),
        ("leg", "legs", -2, 0, -2, 4, 9, 4, .4, "base"),
        ("body", "legs", -4, 10, -2, 8, 2, 4, 1.05, "emblem"),
        ("leg", "legs", -2, 4, -3, 4, 3, 1, .3, "base"),
        ("leg", "feet", -2, 7, -2, 4, 5, 4, .75, "base"),
        ("leg", "feet", -2, 6, -2, 4, 2, 4, 1.15, "fur"),
    ],
}


def pack(cubes):
    """Shelf-packs each cube's box UV (2(w+d) x (d+h)) into the 128x128 texture; returns texOffs per cube."""
    order = sorted(range(len(cubes)), key=lambda i: -(cubes[i][7] + cubes[i][6]))
    out = [None] * len(cubes)
    x = y = row = 0
    for i in order:
        c = cubes[i]
        w, h, d = c[5], c[6], c[7]
        bw, bh = 2 * (w + d), d + h
        if x + bw > TEX:
            x, y, row = 0, y + row + 1, 0
        out[i] = (x, y)
        x += bw + 1
        row = max(row, bh)
    assert y + row <= TEX, "atlas overflow"
    return out


OFFS = {f: pack(c) for f, c in FAMILY.items()}


# ------------------------------------------------------------------ painting
def role_colour(s, role):
    slug, fam, mat, base, trim, acc, fur = s
    return {"base": base, "helm": base, "hood": base, "emblem": base, "trim": trim, "accent": acc, "fur": fur,
            "boot": int("%02x%02x%02x" % dark(rgb(fur), .45), 16)}[role]


def surface(px, x, y, mat, c, rnd):
    """The weave of a material, kept faint: the shape and its outline are what should read, not single pixels."""
    if mat == "scale":
        return light(c, .08) if (y % 3 == 0) else (dark(c, .1) if (x + (y // 3)) % 2 == 0 and y % 3 == 2 else c)
    if mat == "crystal":
        return light(c, .16) if (x + y) % 5 == 0 else (dark(c, .05) if (x - y) % 7 == 0 else c)
    if mat == "cloth":
        return dark(c, .05) if x % 3 == 1 else c
    if mat == "leather":
        return dark(c, .1) if (x + y) % 4 == 0 and rnd.random() < .5 else c
    return c  # plate: smooth, the highlight band does the work


def paint_face(img, fx, fy, fw, fh, colour, mat, role, face, rnd, emblem):
    base = rgb(colour)
    for yy in range(fh):
        for xx in range(fw):
            c = surface(img, xx, yy, mat if role in ("base", "helm", "hood", "emblem") else "plate", base, rnd)
            if role == "fur":
                c = light(base, rnd.random() * .12) if rnd.random() < .7 else dark(base, .1)
            if face == "top":
                c = light(c, .15)
            elif face in ("left", "right", "back"):
                c = dark(c, .14)
            if yy == 0 and face not in ("top", "bottom"):
                c = light(c, .3 if mat in ("plate", "crystal", "scale") else .12)
            if xx in (0, fw - 1) or yy in (0, fh - 1):
                c = dark(c, .45)
            img.putpixel((fx + xx, fy + yy), c + (255,))
    if face == "front" and role == "emblem":
        e = rgb(emblem)
        cx, cy = fx + fw // 2, fy + fh // 2
        for dx, dy in ((0, 0), (-1, 0), (0, -1), (-1, -1), (0, 1), (-1, 1), (1, 0), (-2, 0)):
            if fx < cx + dx < fx + fw - 1 and fy < cy + dy < fy + fh - 1:
                img.putpixel((cx + dx, cy + dy), (light(e, .15) if dy < 0 else e) + (255,))
    if face == "front" and role == "helm":       # a T opening so the face shows
        for xx in range(1, 7):
            img.putpixel((fx + xx, fy + 3), (0, 0, 0, 0))
        for yy in range(4, 8):
            for xx in (3, 4):
                img.putpixel((fx + xx, fy + yy), (0, 0, 0, 0))
    if face == "front" and role == "hood":       # an open hood
        for yy in range(2, 8):
            for xx in range(1, 7):
                img.putpixel((fx + xx, fy + yy), (0, 0, 0, 0))


def paint_set(s):
    slug, fam, mat = s[0], s[1], s[2]
    img = Image.new("RGBA", (TEX, TEX), (0, 0, 0, 0))
    rnd = random.Random(slug)
    for c, (u, v) in zip(FAMILY[fam], OFFS[fam]):
        w, h, d, role = c[5], c[6], c[7], c[9]
        col = role_colour(s, role)
        paint_face(img, u + d, v, w, d, col, mat, role, "top", rnd, s[5])
        paint_face(img, u + d + w, v, w, d, col, mat, role, "bottom", rnd, s[5])
        paint_face(img, u, v + d, d, h, col, mat, role, "right", rnd, s[5])
        paint_face(img, u + d, v + d, w, h, col, mat, role, "front", rnd, s[5])
        paint_face(img, u + d + w, v + d, d, h, col, mat, role, "left", rnd, s[5])
        paint_face(img, u + 2 * d + w, v + d, w, h, col, mat, role, "back", rnd, s[5])
    return img


# ------------------------------------------------------------------ 16x16 icons
ICON = {
    "plate": {
        "head": ["", "......OOOO", "....OOHBBBOO", "...OHBBBBBBSO", "...OBBBEEBBBO", "..OHBBBEEBBBSO", "..OBBBBBBBBBSO",
                 "..OTTTTTTTTTTO", "..OBOOOOOOOOBO", "..OBO......OBO", "..OSO......OSO", "..OOO......OOO"],
        "chest": ["", ".OOOO......OOOO", "OHBBTOOOOOOTBBSO", "OBBBTBBHHBBTBBBO", "OBBSOBBBBBBOSBBO", ".OOOOBBEEBBOOOO",
                  "....OBBEEBBO", "....OBBBBBSO", "....OTTTTTTO", "....OBBBBBSO", "....OHBBBBSO", "....OBBBBBSO",
                  "....OOOOOOOO"],
        "legs": ["", "...OOOOOOOOOO", "...OTTTTTTTTO", "...OHBBBBBBSO", "...OBBBEEBBSO", "...OBBBOOBBSO",
                 "...OHBSOOHBSO", "...OBBSOOBBSO", "...OTTTOOTTTO", "...OHBSOOHBSO", "...OBBSOOBBSO", "...OBBSOOBBSO",
                 "...OOOOOOOOOO"],
        "feet": ["", "", "", "..OOOO....OOOO", "..OHBO....OHBO", "..OBSO....OBSO", "..OBSO....OBSO", "..OTTO....OTTO",
                 "..OBSO....OBSO", ".OHBBO....OHBBO", ".OBBBO....OBBBO", ".OOOOO....OOOOO"],
    },
    "robe": {
        "head": ["", ".....OOOOOO", "....OHBBBBSO", "...OHBBBBBBSO", "..OHBBOOOOBBSO", "..OBBO....OBSO",
                 "..OBBO.EE.OBSO", "..OBBO....OBSO", "..OTBBO..OBBTO", "..OTTBBOOBBTTO", "...OOOOOOOOOO"],
        "chest": ["", "..OOOOO..OOOOO", ".OHBBBTOOTBBBSO", ".OBBBBBTTBBBBSO", "OHBBOBBBBBBOBBSO", "OBBBOBBEEBBOBBSO",
                  "OTTTOTTTTTTOTTTO", "OOOOOBBBBBSOOOOO", "....OHBBBBSO", "....OBBBBBSO", "...OHBBBBBBSO",
                  "...OTTTTTTTTO", "...OOOOOOOOOO"],
        "legs": ["", "...OOOOOOOOOO", "...OTTTTTTTTO", "...OHBBBBBBSO", "...OBBBBBBBSO", "..OHBBBEBBBBSO",
                 "..OBBBBBBBBBSO", "..OBBBBSBBBBSO", ".OHBBBBSBBBBBSO", ".OBBBBBSBBBBBSO", ".OTTTTTTTTTTTTO",
                 ".OOOOOOOOOOOOOO"],
        "feet": ["", "", "", "", "", "", "", "..OOOO....OOOO", ".OHBBO....OHBBO", "OBBBSO....OBBBSO", "OTTTTO....OTTTTO",
                 "OOOOOO....OOOOOO"],
    },
    "coat": {
        "head": ["", "", ".....OOOOOO", "....OHBBBBSO", "...OHBBBBBBSO", "...OBBBBBBBSO", "...OEEEEEEEEO",
                 "..OOTTTTTTTTOO", ".OTTTTTTTTTTTTO", "..OOOOOOOOOOOO"],
        "chest": ["", "..OOOO....OOOO", ".OHBBTO..OTBBSO", "OHBBBBTOOTBBBBSO", "OBBOOBBTTBBOOBSO", "OBBOOBTEETBOOBSO",
                  "OSSOOBTEETBOOSSO", "OTTOOBTEETBOOTTO", "OOOOOBBTTBBOOOOO", "....OBBBBBSO", "....OHBOOBSO",
                  "....OBBOOBSO", "....OOOOOOOO"],
        "legs": ["", "...OOOOOOOOOO", "...OTTTETTTTO", "...OHBBBBBBSO", "...OBBBOOBBSO", "...OHBSOOHBSO",
                 "...OBBSOOBBSO", "...OBBSOOBBSO", "...OHBSOOHBSO", "...OBBSOOBBSO", "...OSSSOOSSSO", "...OOOOOOOOOO"],
        "feet": ["", "", "..OOOO....OOOO", "..OTTO....OTTO", "..ODDO....ODDO", "..ODDO....ODDO", "..ODDO....ODDO",
                 "..ODDO....ODDO", ".ODDDO....ODDDO", ".ODDDO....ODDDO", ".OOOOO....OOOOO"],
    },
    "leather": {
        "head": ["", "", ".....OOOOOO", "....OHBBBBSO", "...OHBBBBBBSO", "...OBBBBBBBBO", "...OTTTTTTTTO",
                 "...OFO....OFO", "...OFO....OFO", "...OFO....OFO", "...OOO....OOO"],
        "chest": ["", "..OOOO....OOOO", ".OFFFFOOOOFFFFO", "OHBBBFFFFFFBBBSO", "OBBBTBBBBBBTBBSO", "OBBOTBBEEBBTOBSO",
                  "OOOOTBBEEBBTOOOO", "....TBBBBBBT", "....TBBBBBBT", "....OTTTTTTO", "....OBBBBBSO", "....OOOOOOOO"],
        "legs": ["", "...OOOOOOOOOO", "...OTTTETTTTO", "...OHBBBBBBSO", "...OBBBOOBBSO", "...OSSSOOSSSO",
                 "...OBBBOOBBBO", "...OHBSOOHBSO", "...OBBSOOBBSO", "...OBBSOOBBSO", "...OOOOOOOOOO"],
        "feet": ["", "", "", "", "..OOOO....OOOO", ".OFFFFO..OFFFFO", "..OBSO....OBSO", "..OBSO....OBSO",
                 ".OHBBO....OHBBO", ".OBBBO....OBBBO", ".OOOOO....OOOOO"],
    },
}


def icon(s, slot):
    slug, fam, mat, base, trim, acc, fur = s
    b, t, e, f = rgb(base), rgb(trim), rgb(acc), rgb(fur)
    boot = dark(f, .45)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    rows = ICON[fam][slot]
    top = (16 - len(rows)) // 2 + 1
    for y, row in enumerate(rows):
        for x, ch in enumerate(row[:16]):
            if ch == ".":
                continue
            c = {"O": dark(b, .7), "B": b, "S": dark(b, .25), "H": light(b, .35), "T": t, "E": e, "F": f,
                 "D": boot}[ch]
            if ch == "B":
                c = surface(None, x, y, mat, b, random.Random(x * 31 + y))
            img.putpixel((x, min(15, y + top)), c + (255,))
    return img


def main():
    tex_dir = os.path.join(ASSETS, "textures/entity/armour")
    icon_dir = os.path.join(ASSETS, "textures/item/armour")
    model_dir = os.path.join(ASSETS, "models/item/armour")
    for d in (tex_dir, icon_dir, model_dir):
        os.makedirs(d, exist_ok=True)
    for s in SETS:
        paint_set(s).save(os.path.join(tex_dir, s[0] + ".png"))
        for slot in SLOTS:
            icon(s, slot).save(os.path.join(icon_dir, "%s_%s.png" % (s[0], slot)))
            with open(os.path.join(model_dir, "%s_%s.json" % (s[0], slot)), "w") as fh:
                json.dump({"parent": "minecraft:item/generated",
                           "textures": {"layer0": "arcaneguilds:item/armour/%s_%s" % (s[0], slot)}}, fh, indent=2)
                fh.write("\n")
    for kind in ("fairy_armour",):
        for slot in SLOTS:
            overrides = [{"predicate": {"arcaneguilds:armour_set": (i + 1) / 64},
                          "model": "arcaneguilds:item/armour/%s_%s" % (s[0], slot)} for i, s in enumerate(SETS)]
            model = {"parent": "minecraft:item/generated",
                     "textures": {"layer0": "arcaneguilds:item/fairy_armour_%s" % slot}, "overrides": overrides}
            with open(os.path.join(ASSETS, "models/item/%s_%s.json" % (kind, slot)), "w") as fh:
                json.dump(model, fh, indent=2)
                fh.write("\n")
    write_java()


def write_java():
    fams = list(FAMILY)
    out = ["package com.arcaneguilds.magic.client;", "",
           "// GENERATED by tools/art/armour/make_set_armour.py. Do not edit by hand.", "",
           "/** Armour set looks (Evan, Dec 20): each set's family (3D shape) and the cubes of each family. */",
           "final class ArmourModels {", "    private ArmourModels() {}", "",
           "    /** Set ids in icon order (predicate arcaneguilds:armour_set = (index + 1) / 64). */",
           "    static final String[] SETS = {"]
    out += ['            "arcaneguilds:%s",' % s[0] for s in SETS]
    out += ["    };", "", "    /** Family index per set (same order as SETS). */", "    static final int[] FAMILY_OF = {"]
    out += ["            " + ", ".join(str(fams.index(s[1])) for s in SETS)]
    out += ["    };", "", "    static final String[] FAMILIES = {" + ", ".join('"%s"' % f for f in fams) + "};", "",
            "    /** Per family: part (0 head, 1 body, 2 arm, 3 leg), slot (0-3), x, y, z, w, h, d, u, v, inflate*100. */",
            "    static final int[][][] CUBES = {"]
    parts = {"head": 0, "body": 1, "arm": 2, "leg": 3}
    for f in fams:
        out.append("            {")
        for c, (u, v) in zip(FAMILY[f], OFFS[f]):
            vals = [parts[c[0]], SLOTS.index(c[1]), c[2], c[3], c[4], c[5], c[6], c[7], u, v, int(round(c[8] * 100))]
            out.append("                    {" + ", ".join(str(x) for x in vals) + "},")
        out.append("            },")
    out += ["    };", "}", ""]
    path = os.path.join(ROOT, "common/src/main/java/com/arcaneguilds/magic/client/ArmourModels.java")
    with open(path, "w") as fh:
        fh.write("\n".join(out))


if __name__ == "__main__":
    main()
