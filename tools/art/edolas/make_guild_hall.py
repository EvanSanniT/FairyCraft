#!/usr/bin/env python3
"""Generate the placeholder Edolas guild hall structure template (plan step E2.2). Original build, made by code.

  data/arcaneguilds/structure/edolas/guild_hall.nbt   the template (33 x 24 x 33)
  data/arcaneguilds/edolas/guild_hall.json             where its hearth, spawn spot and return ring are
  textures/item/guild_sigil.png (+ model)              the Guild Sigil icon: an original rune, not a canon mark

To replace it with a hand-built hall: build it, save it with a structure block as
`arcaneguilds:edolas/guild_hall`, copy the .nbt over this one, and update guild_hall.json. The template's
bottom `ground_level` layers are foundation (sunk into the ground); everything above is placed as-is, air
included, so trees and terrain inside the footprint are cleared.

Run from the repository root:
    python3 tools/art/edolas/make_guild_hall.py
"""
import gzip
import json
import struct
from pathlib import Path

DATA = Path("common/src/main/resources/data/arcaneguilds")
SX, SY, SZ = 33, 24, 33
GROUND = 4                        # y of the hall floor's walking level; y 0..3 are foundation
X0, X1, Z0, Z1 = 4, 28, 6, 26      # outer walls
TOP = 11                           # top of the walls
DATA_VERSION = 3955                # Minecraft 1.21.1


# ---- minimal NBT writer (big-endian, gzip) ----
class Int(int): pass
class Byte(int): pass


def _name(n):
    b = n.encode()
    return struct.pack(">H", len(b)) + b


def _payload(v):
    if isinstance(v, Byte):
        return 1, struct.pack(">b", v)
    if isinstance(v, bool):
        return 1, struct.pack(">b", int(v))
    if isinstance(v, int):
        return 3, struct.pack(">i", v)
    if isinstance(v, str):
        return 8, _name(v)
    if isinstance(v, list):
        if not v:
            return 9, struct.pack(">bi", 0, 0)
        tid = _payload(v[0])[0]
        return 9, struct.pack(">bi", tid, len(v)) + b"".join(_payload(i)[1] for i in v)
    if isinstance(v, dict):
        body = b""
        for k, i in v.items():
            tid, p = _payload(i)
            body += struct.pack(">b", tid) + _name(k) + p
        return 10, body + b"\x00"
    raise TypeError(type(v))


def write_nbt(path, root):
    tid, body = _payload(root)
    path.parent.mkdir(parents=True, exist_ok=True)
    with gzip.open(path, "wb") as f:
        f.write(struct.pack(">b", tid) + _name("") + body)


# ---- the build ----
grid = {}
nbt = {}


def put(x, y, z, name, **props):
    grid[(x, y, z)] = (name, tuple(sorted((k, str(v).lower()) for k, v in props.items())))


def stairs(x, y, z, facing):
    put(x, y, z, "minecraft:dark_oak_stairs", facing=facing, half="bottom", shape="straight", waterlogged=False)


def pane(x, y, z, along_x):
    put(x, y, z, "minecraft:glass_pane", east=along_x, west=along_x, north=not along_x, south=not along_x,
        waterlogged=False)


def sign(x, y, z, facing, lines):
    put(x, y, z, "minecraft:dark_oak_wall_sign", facing=facing, waterlogged=False)
    msgs = [json.dumps({"text": t}) for t in (lines + ["", "", "", ""])[:4]]
    text = {"messages": msgs, "color": "white", "has_glowing_text": Byte(1)}
    nbt[(x, y, z)] = {"id": "minecraft:sign", "front_text": text,
                      "back_text": {"messages": [json.dumps({"text": ""})] * 4, "color": "black",
                                    "has_glowing_text": Byte(0)},
                      "is_waxed": Byte(1)}


def build():
    # Foundation, yard and floor.
    for x in range(SX):
        for z in range(SZ):
            for y in range(GROUND - 1):
                put(x, y, z, "arcaneguilds:edolas_dirt")
            inside = X0 <= x <= X1 and Z0 <= z <= Z1
            path = (x in (X0 - 1, X1 + 1) and Z0 - 1 <= z <= Z1 + 1) or (z in (Z0 - 1, Z1 + 1) and X0 - 1 <= x <= X1 + 1) \
                or (15 <= x <= 17 and z < Z0)
            put(x, GROUND - 1, z, "minecraft:dark_oak_planks" if inside else
                "minecraft:dirt_path" if path else "arcaneguilds:edolas_grass_block", **({} if inside or path else {"snowy": False}))

    # Walls: dark oak posts every 4 blocks, a stone-brick footing, spruce panels, a stripped-log top beam.
    def wall(x, z, along_x):
        post = (x - X0) % 4 == 0 if along_x else (z - Z0) % 4 == 0
        corner = x in (X0, X1) and z in (Z0, Z1)
        for y in range(GROUND, TOP + 1):
            if post or corner:
                put(x, y, z, "minecraft:dark_oak_log", axis="y")
            elif y == TOP:
                put(x, y, z, "minecraft:stripped_dark_oak_log", axis="x" if along_x else "z")
            elif y == GROUND:
                put(x, y, z, "minecraft:stone_bricks")
            elif y in (GROUND + 3, GROUND + 4):
                pane(x, y, z, along_x)
            else:
                put(x, y, z, "minecraft:spruce_planks")

    for x in range(X0, X1 + 1):
        wall(x, Z0, True)
        wall(x, Z1, True)
    for z in range(Z0, Z1 + 1):
        wall(X0, z, False)
        wall(X1, z, False)

    # The front door: a 3-wide opening under the middle post, with lanterns on posts outside.
    for x in range(15, 18):
        for y in range(GROUND, GROUND + 4):
            put(x, y, Z0, "minecraft:air")
    for x in (13, 19):
        put(x, GROUND, Z0 - 2, "minecraft:dark_oak_fence", east=False, west=False, north=False, south=False,
            waterlogged=False)
        put(x, GROUND + 1, Z0 - 2, "minecraft:lantern", hanging=False, waterlogged=False)
    sign(16, GROUND + 5, Z0 - 1, "north", ["", "Guild Hall", "", ""])

    # Gable roof, ridge along x, with a one-block overhang.
    for k in range(11):
        y = TOP + 1 + k
        for x in range(X0 - 1, X1 + 2):
            stairs(x, y, Z0 - 1 + k, "south")
            stairs(x, y, Z1 + 1 - k, "north")
        for z in range(Z0 + k, Z1 - k + 1):        # gable end walls
            if Z0 - 1 + k < z < Z1 + 1 - k:
                for x in (X0, X1):
                    put(x, y, z, "minecraft:glass" if (k == 3 and z == 16) else "minecraft:spruce_planks")
    for x in range(X0 - 1, X1 + 2):
        put(x, TOP + 11, 16, "minecraft:dark_oak_planks")
        put(x, TOP + 12, 16, "minecraft:dark_oak_slab", type="bottom", waterlogged=False)

    # Tie beams with hanging lanterns.
    for z in (10, 14, 18, 22):
        for x in range(X0 + 1, X1):
            put(x, TOP, z, "minecraft:stripped_dark_oak_log", axis="x")
        for x in (8, 16, 24):
            put(x, TOP - 1, z, "minecraft:lantern", hanging=True, waterlogged=False)

    # A red runner from the door to the hearth.
    for z in range(Z0 + 1, 21):
        put(16, GROUND, z, "minecraft:red_carpet")

    # The hearth: a lodestone crowned with a lacrima crystal, campfires either side.
    put(16, GROUND, 23, "minecraft:lodestone")
    put(16, GROUND + 1, 23, "minecraft:amethyst_cluster", facing="up", waterlogged=False)
    for x in (14, 18):
        put(x, GROUND, 23, "minecraft:campfire", facing="north", lit=True, signal_fire=False, waterlogged=False)

    # The bar: barrels as a counter, bookshelves behind.
    for x in list(range(7, 13)) + list(range(21, 26)):
        put(x, GROUND, 22, "minecraft:barrel", facing="up", open=False)
        put(x, GROUND, 25, "minecraft:bookshelf")
        put(x, GROUND + 1, 25, "minecraft:bookshelf")

    # Tables (a fence and a pressure plate) with stair chairs.
    for tx in (9, 23):
        for tz in (11, 16):
            put(tx, GROUND, tz, "minecraft:dark_oak_fence", east=False, west=False, north=False, south=False,
                waterlogged=False)
            put(tx, GROUND + 1, tz, "minecraft:spruce_pressure_plate", powered=False)
            put(tx - 1, GROUND, tz, "minecraft:spruce_stairs", facing="west", half="bottom", shape="straight",
                waterlogged=False)
            put(tx + 1, GROUND, tz, "minecraft:spruce_stairs", facing="east", half="bottom", shape="straight",
                waterlogged=False)

    # The request board by the west wall.
    put(X0 + 1, GROUND, 13, "arcaneguilds:request_board")
    sign(X0 + 2, GROUND, 13, "east", ["", "Requests", "", ""])

    # The return ring on the east side: walk through it to go back to Earth Land.
    for z in range(14, 19):
        for y in range(GROUND, GROUND + 5):
            if z in (14, 18) or y == GROUND + 4:
                put(25, y, z, "minecraft:crying_obsidian")
    sign(24, GROUND + 4, 16, "west", ["", "Back to", "Earth Land", ""])


def sigil_icon():
    from PIL import Image
    ink, rim, rim_d, face, face_d, rune = (22, 18, 31, 255), (214, 176, 84, 255), (158, 120, 50, 255), \
        (56, 96, 172, 255), (36, 62, 122, 255), (150, 248, 232, 255)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** .5
            if d <= 7.2:
                img.putpixel((x, y), ink)
            if d <= 6.3:
                img.putpixel((x, y), rim if x + y < 15 else rim_d)
            if d <= 4.9:
                img.putpixel((x, y), face if x + y < 15 else face_d)
    # The rune: an arrowhead over a crossbar, a hall that always points somewhere.
    for x, y in ((7, 4), (8, 4), (6, 5), (9, 5), (5, 6), (10, 6), (7, 6), (8, 6), (7, 7), (8, 7), (7, 8), (8, 8),
                 (5, 9), (6, 9), (9, 9), (10, 9), (7, 10), (8, 10), (7, 11), (8, 11)):
        img.putpixel((x, y), rune)
    assets = Path("common/src/main/resources/assets/arcaneguilds")
    img.save(assets / "textures/item/guild_sigil.png")
    (assets / "models/item/guild_sigil.json").write_text(json.dumps(
        {"parent": "minecraft:item/generated", "textures": {"layer0": "arcaneguilds:item/guild_sigil"}}, indent=2) + "\n")
    print("wrote guild_sigil icon")


def main():
    sigil_icon()
    build()
    palette, index, blocks = [], {}, []
    for y in range(SY):
        for z in range(SZ):
            for x in range(SX):
                state = grid.get((x, y, z), ("minecraft:air", ()))
                if state not in index:
                    index[state] = len(palette)
                    entry = {"Name": state[0]}
                    if state[1]:
                        entry["Properties"] = {k: v for k, v in state[1]}
                    palette.append(entry)
                b = {"pos": [Int(x), Int(y), Int(z)], "state": Int(index[state])}
                if (x, y, z) in nbt:
                    b["nbt"] = nbt[(x, y, z)]
                blocks.append(b)
    root = {"DataVersion": Int(DATA_VERSION), "size": [Int(SX), Int(SY), Int(SZ)], "palette": palette,
            "blocks": blocks, "entities": []}
    out = DATA / "structure/edolas/guild_hall.nbt"
    write_nbt(out, root)
    print("wrote", out, f"({len(palette)} block states)")
    meta = {
        "_comment": "Positions are inside the template (x, y, z from its corner). Update these with the template.",
        "template": "arcaneguilds:edolas/guild_hall",
        "ground_level": GROUND,
        "spawn": [16, GROUND, 20],
        "hearth": [16, GROUND, 23],
        "ring": {"min": [25, GROUND, 15], "max": [26, GROUND + 4, 18]},
    }
    path = DATA / "edolas/guild_hall.json"
    path.write_text(json.dumps(meta, indent=2) + "\n")
    print("wrote", path)


if __name__ == "__main__":
    main()
