#!/usr/bin/env python3
"""A quick isometric preview of structure templates, so builds can be checked without starting the game.

Each block is drawn as a cube in the average colours of its vanilla (or mod) textures, top and sides shaded.
Needs the Minecraft client jar that the Gradle build already downloaded (found under ~/.gradle).

    python3 tools/art/spirit/build_preview.py spirit/gate_plaza [more ...] [--angle 0-3] [--scale 6]
        -> build/spirit-preview/<name>-<angle>.png
"""
import glob
import gzip
import io
import math
import os
import struct
import sys
import zipfile
from pathlib import Path

from PIL import Image, ImageDraw

DATA = Path("common/src/main/resources/data/arcaneguilds/structure")
MOD_TEX = Path("common/src/main/resources/assets/arcaneguilds/textures/block")
OUT = Path("build/spirit-preview")


# ---- NBT (just enough to read a structure) ----
def read_nbt(path):
    data = gzip.open(path).read()
    pos = [0]

    def take(n):
        b = data[pos[0]:pos[0] + n]
        pos[0] += n
        return b

    def string():
        n = struct.unpack(">H", take(2))[0]
        return take(n).decode("utf-8")

    def payload(t):
        if t == 1: return struct.unpack(">b", take(1))[0]
        if t == 2: return struct.unpack(">h", take(2))[0]
        if t == 3: return struct.unpack(">i", take(4))[0]
        if t == 4: return struct.unpack(">q", take(8))[0]
        if t == 5: return struct.unpack(">f", take(4))[0]
        if t == 6: return struct.unpack(">d", take(8))[0]
        if t == 7: return take(struct.unpack(">i", take(4))[0])
        if t == 8: return string()
        if t == 9:
            et = take(1)[0]
            n = struct.unpack(">i", take(4))[0]
            return [payload(et) for _ in range(n)]
        if t == 10:
            out = {}
            while True:
                tt = take(1)[0]
                if tt == 0:
                    return out
                name = string()
                out[name] = payload(tt)
        if t == 11: return list(struct.unpack(f">{struct.unpack('>i', take(4))[0]}i", take(4 * struct.unpack('>i', data[pos[0] - 4:pos[0]])[0])))
        if t == 12:
            n = struct.unpack(">i", take(4))[0]
            return list(struct.unpack(f">{n}q", take(8 * n)))
        raise ValueError(t)

    t = take(1)[0]
    string()
    return payload(t)


# ---- colours ----
_jar = None
_cache = {}


def jar():
    global _jar
    if _jar is None:
        cands = glob.glob(os.path.expanduser("~/.gradle/caches/fabric-loom/1.21.1/**/client-extra.jar"), recursive=True)
        _jar = zipfile.ZipFile(cands[0])
    return _jar


def tex(name):
    ns, path = name.split(":")
    if ns == "arcaneguilds":
        p = MOD_TEX / f"{path}.png"
        return Image.open(p).convert("RGBA") if p.exists() else None
    try:
        return Image.open(io.BytesIO(jar().read(f"assets/minecraft/textures/block/{path}.png"))).convert("RGBA")
    except KeyError:
        return None


def avg(img):
    img = img.crop((0, 0, img.width, img.width))  # first frame of animated textures
    px = [p for p in img.getdata() if p[3] > 40]
    if not px:
        return None
    n = len(px)
    return tuple(sum(p[i] for p in px) // n for i in range(3)) + (min(255, sum(p[3] for p in px) // n),)


ALIASES = {"blue_wall_banner": "blue_wool", "soul_campfire": "soul_campfire_log_lit", "pointed_dripstone": "pointed_dripstone_down_tip", "skeleton_skull": "bone_block_side", "red_wall_banner": "red_wool", "crimson_hyphae": "crimson_stem", "soul_fire": "soul_fire_0", "water": "water_still", "lava": "lava_still", "fire": "fire_0", "smooth_quartz": "quartz_block_bottom",
           "smooth_sandstone": "sandstone_top", "smooth_red_sandstone": "red_sandstone_top", "smooth_stone": "smooth_stone",
           "quartz_block": "quartz_block_side", "chiseled_quartz_block": "chiseled_quartz_block", "dirt_path": "dirt_path_top",
           "farmland": "farmland_moist", "campfire": "campfire_log", "bookshelf": "bookshelf", "barrel": "barrel_side",
           "lectern": "lectern_sides", "sea_lantern": "sea_lantern", "wheat": "wheat_stage7", "carrots": "carrots_stage3",
           "potatoes": "potatoes_stage3", "beetroots": "beetroots_stage3", "cauldron": "cauldron_side", "anvil": "anvil",
           "crafting_table": "crafting_table_front", "furnace": "furnace_front", "chest": "oak_planks",
           "hay_block": "hay_block_side", "carved_pumpkin": "carved_pumpkin", "red_bed": "red_wool", "white_bed": "white_wool",
           "blue_bed": "blue_wool", "light_blue_bed": "light_blue_wool", "amethyst_cluster": "amethyst_cluster",
           "end_rod": "end_rod", "bell": "gold_block", "composter": "composter_side", "smoker": "smoker_front",
           "grindstone": "grindstone_side", "flower_pot": "flower_pot", "scaffolding": "scaffolding_side",
           "loom": "loom_side", "cartography_table": "cartography_table_side3", "fletching_table": "fletching_table_front",
           "brewing_stand": "brewing_stand", "beehive": "beehive_side", "lily_pad": "lily_pad", "dark_oak_leaves": "dark_oak_leaves",
           "cherry_leaves": "cherry_leaves", "azalea_leaves": "azalea_leaves", "flowering_azalea_leaves": "flowering_azalea_leaves",
           "moss_carpet": "moss_block", "pink_petals": "pink_petals", "decorated_pot": "terracotta", "copper_lantern": "lantern",
           "water_cauldron": "cauldron_side", "glowstone": "glowstone", "shroomlight": "shroomlight"}
SUFFIXES = ("", "_top", "_side", "_front", "_planks", "_0", "_stage3", "_stage7", "_lower", "_bottom", "_still")


def colour(name, face):
    key = (name, face)
    if key in _cache:
        return _cache[key]
    ns, path = name.split(":")
    if path == "edolas_station":
        c = (226, 186, 70, 255)
        _cache[key] = c
        return c
    base = ALIASES.get(path, path)
    tries = []
    if face == "top":
        tries += [base + "_top", base]
    else:
        tries += [base + "_side", base]
    for strip in ("_stairs", "_slab", "_wall", "_fence_gate", "_fence", "_pressure_plate", "_trapdoor", "_door", "_button",
                  "_pane", "_carpet", "_wall_banner", "_banner", "_wall_sign", "_sign", "potted_"):
        if strip in base:
            b2 = base.replace(strip, "")
            if b2 in ("quartz", "smooth_quartz"):
                b2 = "quartz_block"
            if b2.endswith("brick"):
                b2 += "s"
            tries += [b2 + "_side" if face != "top" else b2 + "_top", b2, b2 + "_planks", b2.replace("_wood", "_log")]
            if strip == "_carpet":
                tries.insert(0, b2.replace("_carpet", "") + "_wool" if not b2.endswith("_wool") else b2)
                tries.insert(0, b2 + "_wool")
    for s in SUFFIXES:
        tries.append(base + s)
    tries += [base.replace("_wood", "_log"), base.replace("stripped_", "stripped_") + "_log", base.replace("smooth_", "") + "_top",
              base.replace("smooth_", ""), base.replace("_block", ""), base + "_block"]
    c = None
    for t in tries:
        img = tex(f"{ns}:{t}")
        if img is not None:
            c = avg(img)
            if c:
                break
    if c is None:
        c = (255, 0, 255, 255)
        print("no colour for", name, file=sys.stderr)
    if (path == "grass_block" and face == "top") or ("leaves" in path and "cherry" not in path and "azalea" not in path) or path in ("short_grass", "tall_grass", "vine", "fern", "lily_pad"):
        g = (c[0] + c[1] + c[2]) // 3
        c = (int(g * 0.55), int(g * 0.9), int(g * 0.45), c[3])
    if path == "grass_block" and face != "top":
        c = (112, 92, 62, 255)
    if path == "water":
        c = (60, 90, 200, 170)
    _cache[key] = c
    return c


SMALL = ("lantern", "torch", "flower", "tulip", "orchid", "allium", "bluet", "daisy", "rose", "button", "pressure_plate",
         "carpet", "rail", "chain", "end_rod", "sapling", "short_grass", "fern", "candle", "banner", "sign", "pot", "lever")


def shape(name):
    p = name.split(":")[1]
    if any(s in p for s in SMALL):
        return "small"
    if p.endswith("_slab"):
        return "slab"
    if p.endswith("_fence") or p.endswith("_wall") or p.endswith("_pane") or "bars" in p:
        return "post"
    return "cube"


CUT = [None]  # --cut Y: leave out blocks above this template y (a cutaway to see inside)


def render(name, angle=0, scale=6):
    root = read_nbt(DATA / f"{name}.nbt")
    sx, sy, sz = root["size"]
    pal = root["palette"]
    blocks = {}
    for b in root["blocks"]:
        st = pal[b["state"]]
        if st["Name"] in ("minecraft:air", "minecraft:structure_void", "minecraft:cave_air"):
            continue
        x, y, z = b["pos"]
        if CUT[0] is not None and y > CUT[0]:
            continue
        props = st.get("Properties", {})
        if st["Name"].endswith("_slab") and props.get("type") == "double":
            st = {"Name": st["Name"].replace("_slab", "")}
        blocks[(x, y, z)] = st

    def rotp(x, z):
        for _ in range(angle):
            x, z = sz - 1 - z if False else -z, x
        return x, z

    # Isometric: screen x = (x - z) * w, screen y = (x + z) * w/2 - y * h.
    w = scale
    h = scale * 1.15
    pts = []
    for (x, y, z) in blocks:
        rx, rz = rotp(x, z)
        pts.append(((rx - rz) * w, (rx + rz) * w / 2 - y * h))
    minx = min(p[0] for p in pts) - 2 * w
    maxx = max(p[0] for p in pts) + 2 * w
    miny = min(p[1] for p in pts) - 2 * h
    maxy = max(p[1] for p in pts) + 2 * h
    W, H = int(maxx - minx) + 20, int(maxy - miny) + 20
    img = Image.new("RGBA", (W, H), (176, 210, 236, 255))
    d = ImageDraw.Draw(img, "RGBA")

    occ = set()
    for (x, y, z), st in blocks.items():
        if shape(st["Name"]) == "cube" and "glass" not in st["Name"] and "leaves" not in st["Name"]:
            occ.add((x, y, z))

    order = []
    for (x, y, z), st in blocks.items():
        rx, rz = rotp(x, z)
        order.append((rx + rz, y, rx, rz, x, z, st))
    order.sort(key=lambda o: (o[1], o[0]))

    # Which world neighbours sit in screen-front (+rx and +rz after rotation)?
    def world_dir(drx, drz):
        # inverse-rotate a screen-space direction
        dx, dz = drx, drz
        for _ in range(angle):
            dx, dz = dz, -dx
        return dx, dz

    fx = world_dir(1, 0)
    fz = world_dir(0, 1)
    for _, y, rx, rz, x, z, st in order:
        name = st["Name"]
        top_open = (x, y + 1, z) not in occ
        right_open = (x + fx[0], y, z + fx[1]) not in occ
        left_open = (x + fz[0], y, z + fz[1]) not in occ
        if not (top_open or right_open or left_open):
            continue
        cx = (rx - rz) * w - minx + 10
        cy = (rx + rz) * w / 2 - y * h - miny + 10
        shp = shape(name)
        top = colour(name, "top")
        side = colour(name, "side")
        hh = h if shp == "cube" else h * 0.5 if shp == "slab" else h
        k = 1.0 if shp in ("cube", "slab") else 0.35 if shp == "post" else 0.25
        ww = w * k
        oy = 0 if shp != "small" else h * 0.55
        # cube centred at (cx, cy); its top face is a diamond.
        T = [(cx, cy - ww / 2 - hh + h + oy - (h - hh)), (cx + ww, cy - hh + h + oy - (h - hh)),
             (cx, cy + ww / 2 - hh + h + oy - (h - hh)), (cx - ww, cy - hh + h + oy - (h - hh))]
        # shift so the block's bottom sits at the same place for every shape
        base = cy + h
        top_y = base - hh
        T = [(cx, top_y - ww / 2), (cx + ww, top_y), (cx, top_y + ww / 2), (cx - ww, top_y)]
        if shp == "small":
            hh2 = h * 0.6
            top_y = base - hh2
            T = [(cx, top_y - ww / 2), (cx + ww, top_y), (cx, top_y + ww / 2), (cx - ww, top_y)]
            hh = hh2
        L = [T[3], T[2], (T[2][0], T[2][1] + hh), (T[3][0], T[3][1] + hh)]
        R = [T[2], T[1], (T[1][0], T[1][1] + hh), (T[2][0], T[2][1] + hh)]

        def shade(c, f):
            return (int(c[0] * f), int(c[1] * f), int(c[2] * f), c[3])

        if left_open or shp != "cube":
            d.polygon(L, fill=shade(side, 0.72))
        if right_open or shp != "cube":
            d.polygon(R, fill=shade(side, 0.86))
        if top_open or shp != "cube":
            d.polygon(T, fill=shade(top, 1.0))
    return img


def main():
    args = sys.argv[1:]
    angle, scale, names = 0, 6, []
    i = 0
    while i < len(args):
        if args[i] == "--angle":
            angle = int(args[i + 1]); i += 2
        elif args[i] == "--cut":
            CUT[0] = int(args[i + 1]); i += 2
        elif args[i] == "--scale":
            scale = int(args[i + 1]); i += 2
        else:
            names.append(args[i]); i += 1
    OUT.mkdir(parents=True, exist_ok=True)
    for n in names:
        img = render(n, angle, scale)
        out = OUT / f"{n.replace('/', '_')}-{angle}{'' if CUT[0] is None else '-cut' + str(CUT[0])}.png"
        img.save(out)
        print("wrote", out, img.size)


if __name__ == "__main__":
    main()
