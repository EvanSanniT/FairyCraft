#!/usr/bin/env python3
"""Generate the placeholder Edolas guild hall structure template (plan step E2.2). Original build, made by code.

  data/arcaneguilds/structure/edolas/guild_hall.nbt   the template (33 x 32 x 33)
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
SX, SY, SZ = 33, 32, 33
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


def fence(x, y, z, name="minecraft:dark_oak_fence"):
    put(x, y, z, name, east=False, west=False, north=False, south=False, waterlogged=False)


def build():
    # ---- foundation, yard and floor ----
    for x in range(SX):
        for z in range(SZ):
            for y in range(GROUND - 1):
                put(x, y, z, "arcaneguilds:edolas_dirt")
            inside = X0 <= x <= X1 and Z0 <= z <= Z1
            path = (x in (X0 - 1, X1 + 1) and Z0 - 1 <= z <= Z1 + 1) or (z in (Z0 - 1, Z1 + 1) and X0 - 1 <= x <= X1 + 1) \
                or (14 <= x <= 18 and z < Z0)
            if inside:
                # A herringbone of dark oak and spruce.
                name = "minecraft:dark_oak_planks" if (x + z // 2) % 2 else "minecraft:spruce_planks"
            elif path:
                name = "minecraft:cobblestone" if (x * 7 + z * 3) % 5 == 0 else "minecraft:dirt_path"
            else:
                name = "arcaneguilds:edolas_grass_block"
            put(x, GROUND - 1, z, name, **({"snowy": False} if name.endswith("grass_block") else {}))
    # The plinth: a stone-brick skirt round the walls with stairs on its outer edge.
    for x in range(X0 - 1, X1 + 2):
        for z in range(Z0 - 1, Z1 + 2):
            if x in (X0 - 1, X1 + 1) or z in (Z0 - 1, Z1 + 1):
                if 14 <= x <= 18 and z == Z0 - 1:
                    continue
                facing = "south" if z == Z0 - 1 else "north" if z == Z1 + 1 else "east" if x == X0 - 1 else "west"
                put(x, GROUND, z, "minecraft:stone_brick_stairs", facing=facing, half="bottom", shape="straight", waterlogged=False)

    # ---- walls: timber frame with plaster panels, diagonal braces, flower boxes under the windows ----
    def wall(x, z, along_x, outward):
        i = (x - X0) if along_x else (z - Z0)
        post = i % 4 == 0
        corner = x in (X0, X1) and z in (Z0, Z1)
        ox, oz = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}[outward]
        for y in range(GROUND, TOP + 1):
            if post or corner:
                put(x, y, z, "minecraft:dark_oak_log", axis="y")
            elif y == TOP or y == GROUND + 5:
                put(x, y, z, "minecraft:stripped_dark_oak_log", axis="x" if along_x else "z")
            elif y in (GROUND, GROUND + 1):
                put(x, y, z, "minecraft:stone_bricks" if y == GROUND else "minecraft:mossy_stone_bricks" if (x + z) % 5 == 0 else "minecraft:stone_bricks")
            elif y in (GROUND + 2, GROUND + 3, GROUND + 4) and i % 4 == 2:
                pane(x, y, z, along_x)
            elif y in (GROUND + 6, GROUND + 7, GROUND + 8, GROUND + 9) and i % 4 in (1, 3):
                # Braces: a diagonal of stripped wood from the post up into the panel.
                k = (y - GROUND - 6)
                brace = (i % 4 == 1 and k in (0, 1)) or (i % 4 == 3 and k in (2, 3))
                put(x, y, z, "minecraft:stripped_spruce_log" if brace else "minecraft:white_terracotta", **({"axis": "y"} if brace else {}))
            elif y in (GROUND + 7, GROUND + 8) and i % 4 == 2:
                pane(x, y, z, along_x)
            else:
                put(x, y, z, "minecraft:white_terracotta")
        if not (post or corner) and i % 4 == 2:
            # Window box and shutters.
            put(x + ox, GROUND + 1, z + oz, "minecraft:spruce_trapdoor", facing=outward, half="top", open=False, powered=False, waterlogged=False)
            put(x + ox, GROUND + 2, z + oz, ("minecraft:potted_red_tulip", "minecraft:potted_blue_orchid", "minecraft:potted_allium")[(x + z) % 3])
            sx, sz = (1, 0) if along_x else (0, 1)
            for sgn in (-1, 1):
                for y in (GROUND + 3, GROUND + 4):
                    put(x + ox + sgn * sx, y, z + oz + sgn * sz, "minecraft:spruce_trapdoor", facing=outward, half="bottom", open=True, powered=False, waterlogged=False)
    for x in range(X0, X1 + 1):
        wall(x, Z0, True, "north")
        wall(x, Z1, True, "south")
    for z in range(Z0, Z1 + 1):
        wall(X0, z, False, "west")
        wall(X1, z, False, "east")
    # Buttresses at the corners.
    for x, z in ((X0, Z0), (X1, Z0), (X0, Z1), (X1, Z1)):
        for dx, dz in (((-1 if x == X0 else 1), 0), (0, (-1 if z == Z0 else 1))):
            for y in range(GROUND, GROUND + 4):
                put(x + dx, y, z + dz, "minecraft:stone_bricks")
            put(x + dx, GROUND + 4, z + dz, "minecraft:stone_brick_slab", type="bottom", waterlogged=False)

    # ---- the front: an arched door under a porch roof on posts, banners, lamps, a notice board, benches ----
    for x in range(15, 18):
        for y in range(GROUND, GROUND + 4):
            put(x, y, Z0, "minecraft:air")
    put(15, GROUND + 3, Z0, "minecraft:dark_oak_stairs", facing="east", half="top", shape="straight", waterlogged=False)
    put(17, GROUND + 3, Z0, "minecraft:dark_oak_stairs", facing="west", half="top", shape="straight", waterlogged=False)
    for x in (13, 19):
        for y in range(GROUND, GROUND + 4):
            put(x, y, Z0 - 3, "minecraft:dark_oak_log", axis="y")
        put(x, GROUND + 2, Z0 - 4, "minecraft:lantern", hanging=False, waterlogged=False) if False else None
    for x in range(12, 21):
        for k, z in enumerate((Z0 - 4, Z0 - 3, Z0 - 2, Z0 - 1)):
            put(x, GROUND + 4 + (k // 2), z, "minecraft:dark_oak_stairs" if k % 2 == 0 else "minecraft:dark_oak_slab",
                **({"facing": "south", "half": "bottom", "shape": "straight", "waterlogged": False} if k % 2 == 0 else {"type": "bottom", "waterlogged": False}))
    put(16, GROUND + 3, Z0 - 3, "minecraft:lantern", hanging=True, waterlogged=False)
    for x in (14, 18):
        put(x, GROUND + 3, Z0 - 1, "minecraft:blue_wall_banner", facing="north")
    for x in (11, 21):
        fence(x, GROUND, Z0 - 2)
        fence(x, GROUND + 1, Z0 - 2)
        put(x, GROUND + 2, Z0 - 2, "minecraft:lantern", hanging=False, waterlogged=False)
    sign(16, GROUND + 6, Z0 - 1, "north", ["", "Guild Hall", "", ""])
    # Benches and crates by the door.
    for x in (8, 9, 23, 24):
        put(x, GROUND, Z0 - 2, "minecraft:spruce_stairs", facing="south", half="bottom", shape="straight", waterlogged=False)
    put(7, GROUND, Z0 - 2, "minecraft:barrel", facing="up", open=False)
    put(25, GROUND, Z0 - 2, "minecraft:barrel", facing="up", open=False)
    put(25, GROUND + 1, Z0 - 2, "minecraft:potted_fern")
    # Flower beds along the sides.
    for z in range(Z0 + 1, Z1, 2):
        for x in (X0 - 2, X1 + 2):
            put(x, GROUND, z, ("minecraft:pink_tulip", "minecraft:cornflower", "minecraft:oxeye_daisy", "minecraft:allium")[(z // 2) % 4])

    # ---- the roof: gable along x, eaves on corbels, two dormers each side, a bell cupola, a chimney ----
    for k in range(11):
        y = TOP + 1 + k
        for x in range(X0 - 1, X1 + 2):
            stairs(x, y, Z0 - 1 + k, "south")
            stairs(x, y, Z1 + 1 - k, "north")
        for z in range(Z0 + k, Z1 - k + 1):
            if Z0 - 1 + k < z < Z1 + 1 - k:
                for x in (X0, X1):
                    gable = "minecraft:stripped_dark_oak_log" if (z - 16) % 4 == 0 else "minecraft:white_terracotta"
                    put(x, y, z, "minecraft:glass" if (k in (3, 4) and abs(z - 16) <= 1) else gable,
                        **({"axis": "y"} if gable.endswith("log") and not (k in (3, 4) and abs(z - 16) <= 1) else {}))
    # Barge boards on the gable ends.
    for k in range(11):
        for x in (X0 - 2, X1 + 2):
            put(x, TOP + 1 + k, Z0 - 1 + k, "minecraft:spruce_stairs", facing="south", half="bottom", shape="straight", waterlogged=False)
            put(x, TOP + 1 + k, Z1 + 1 - k, "minecraft:spruce_stairs", facing="north", half="bottom", shape="straight", waterlogged=False)
    for x in range(X0 - 2, X1 + 3):
        put(x, TOP + 11, 16, "minecraft:dark_oak_planks")
        put(x, TOP + 12, 16, "minecraft:dark_oak_slab", type="bottom", waterlogged=False)
    # Corbels under the eaves.
    for x in range(X0 - 1, X1 + 2, 2):
        put(x, TOP, Z0 - 1, "minecraft:dark_oak_stairs", facing="south", half="top", shape="straight", waterlogged=False)
        put(x, TOP, Z1 + 1, "minecraft:dark_oak_stairs", facing="north", half="top", shape="straight", waterlogged=False)
    # Dormers: a little gabled window box on each slope.
    for dx in (9, 23):
        for side, z0, step in (("north", Z0 + 2, 1), ("south", Z1 - 2, -1)):
            y0 = TOP + 1 + 3
            for y in range(y0, y0 + 3):
                for x in (dx - 1, dx + 1):
                    put(x, y, z0, "minecraft:white_terracotta")
            put(dx, y0, z0, "minecraft:glass_pane", east=True, west=True, north=False, south=False, waterlogged=False)
            put(dx, y0 + 1, z0, "minecraft:glass_pane", east=True, west=True, north=False, south=False, waterlogged=False)
            put(dx, y0 + 2, z0, "minecraft:white_terracotta")
            put(dx - 2, y0 + 2, z0, "minecraft:dark_oak_stairs", facing="east", half="bottom", shape="straight", waterlogged=False)
            put(dx - 1, y0 + 3, z0, "minecraft:dark_oak_stairs", facing="east", half="bottom", shape="straight", waterlogged=False)
            put(dx, y0 + 3, z0, "minecraft:dark_oak_slab", type="bottom", waterlogged=False)
            put(dx + 1, y0 + 3, z0, "minecraft:dark_oak_stairs", facing="west", half="bottom", shape="straight", waterlogged=False)
            put(dx + 2, y0 + 2, z0, "minecraft:dark_oak_stairs", facing="west", half="bottom", shape="straight", waterlogged=False)
            put(dx, y0 - 1, z0 - step, "minecraft:spruce_trapdoor", facing=side, half="top", open=False, powered=False, waterlogged=False)
    # The bell cupola on the ridge, with a weather vane.
    cx, cz, cy = 16, 16, TOP + 12
    for x in range(cx - 2, cx + 3):
        for z in range(cz - 2, cz + 3):
            put(x, cy, z, "minecraft:dark_oak_planks")
    for x, z in ((cx - 2, cz - 2), (cx + 2, cz - 2), (cx - 2, cz + 2), (cx + 2, cz + 2)):
        for y in (cy + 1, cy + 2, cy + 3):
            put(x, y, z, "minecraft:dark_oak_log", axis="y")
    put(cx, cy + 2, cz, "minecraft:bell", attachment="ceiling", facing="north", powered=False)
    put(cx, cy + 3, cz, "minecraft:dark_oak_fence", east=False, west=False, north=False, south=False, waterlogged=False)
    for k in range(3):
        for x in range(cx - 3 + k, cx + 4 - k):
            put(x, cy + 4 + k, cz - 3 + k, "minecraft:dark_oak_stairs", facing="south", half="bottom", shape="straight", waterlogged=False)
            put(x, cy + 4 + k, cz + 3 - k, "minecraft:dark_oak_stairs", facing="north", half="bottom", shape="straight", waterlogged=False)
        for z in range(cz - 2 + k, cz + 3 - k):
            put(cx - 3 + k, cy + 4 + k, z, "minecraft:dark_oak_stairs", facing="east", half="bottom", shape="straight", waterlogged=False)
            put(cx + 3 - k, cy + 4 + k, z, "minecraft:dark_oak_stairs", facing="west", half="bottom", shape="straight", waterlogged=False)
    put(cx, cy + 7, cz, "minecraft:dark_oak_planks")
    put(cx, cy + 8, cz, "minecraft:lightning_rod", facing="up", powered=False, waterlogged=False)
    # A stone chimney above the hearth (south slope), smoking.
    for y in range(TOP + 1, TOP + 12):
        for x in (15, 16, 17):
            put(x, y, Z1 - 1, "minecraft:stone_bricks" if (x + y) % 4 else "minecraft:mossy_stone_bricks")
    put(16, TOP + 12, Z1 - 1, "minecraft:campfire", facing="north", lit=True, signal_fire=False, waterlogged=False)
    put(15, TOP + 12, Z1 - 1, "minecraft:stone_brick_wall", up=True, north="none", south="none", east="none", west="none", waterlogged=False)
    put(17, TOP + 12, Z1 - 1, "minecraft:stone_brick_wall", up=True, north="none", south="none", east="none", west="none", waterlogged=False)

    # ---- inside: tie beams with chandeliers, a side gallery, the bar, tables, the hearth with its chimney ----
    for z in (10, 14, 18, 22):
        for x in range(X0 + 1, X1):
            put(x, TOP, z, "minecraft:stripped_dark_oak_log", axis="x")
    for x, z in ((10, 12), (22, 12), (10, 20), (22, 20)):
        put(x, TOP, z, "minecraft:dark_oak_planks")
        put(x, TOP - 1, z, "minecraft:chain", axis="y", waterlogged=False)
        put(x, TOP - 2, z, "minecraft:dark_oak_fence", east=True, west=True, north=True, south=True, waterlogged=False)
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            put(x + dx, TOP - 2, z + dz, "minecraft:dark_oak_fence", east=dx < 0, west=dx > 0, north=dz > 0, south=dz < 0, waterlogged=False)
            put(x + dx, TOP - 3, z + dz, "minecraft:lantern", hanging=True, waterlogged=False)
    # A gallery along the west wall at the beam line, reached by stairs, with a railing.
    for z in range(Z0 + 1, Z1):
        for x in (X0 + 1, X0 + 2):
            put(x, GROUND + 5, z, "minecraft:spruce_slab", type="top", waterlogged=False)
        fence(X0 + 3, GROUND + 6, z)
    for i in range(5):
        put(X0 + 1, GROUND + i, Z1 - 2 - i, "minecraft:spruce_stairs", facing="north", half="bottom", shape="straight", waterlogged=False)
        put(X0 + 2, GROUND + i, Z1 - 2 - i, "minecraft:spruce_stairs", facing="north", half="bottom", shape="straight", waterlogged=False)
        put(X0 + 3, GROUND + 6, Z1 - 2 - i, "minecraft:air") if i < 2 else None
    for z in range(Z0 + 2, Z0 + 9, 2):
        put(X0 + 1, GROUND + 6, z, "minecraft:bookshelf")
        put(X0 + 1, GROUND + 7, z, "minecraft:bookshelf")
    put(X0 + 2, GROUND + 6, Z0 + 10, "minecraft:lectern", facing="east", has_book=False, powered=False)
    # A runner from the door to the hearth.
    for z in range(Z0 + 1, 21):
        put(16, GROUND, z, "minecraft:red_carpet")
        put(15, GROUND, z, "minecraft:red_carpet") if z % 3 == 0 else None
        put(17, GROUND, z, "minecraft:red_carpet") if z % 3 == 0 else None
    # The hearth: a lodestone crowned with a lacrima crystal, campfires either side, in a stone fireplace.
    put(16, GROUND, 23, "minecraft:lodestone")
    put(16, GROUND + 1, 23, "minecraft:amethyst_cluster", facing="up", waterlogged=False)
    for x in (14, 18):
        put(x, GROUND, 23, "minecraft:campfire", facing="north", lit=True, signal_fire=False, waterlogged=False)
    for x in range(13, 20):
        for y in range(GROUND, TOP + 1):
            if x in (13, 19) or y >= GROUND + 4:
                put(x, y, 24, "minecraft:stone_bricks" if (x + y) % 3 else "minecraft:cracked_stone_bricks")
        put(x, GROUND + 4, 23, "minecraft:stone_brick_stairs", facing="south", half="top", shape="straight", waterlogged=False)
    put(16, GROUND + 5, 23, "minecraft:blue_wall_banner", facing="north")
    for x in (14, 18):
        put(x, GROUND + 5, 23, "minecraft:candle", candles=3, lit=True, waterlogged=False)
    # The bar: a counter with stools, kegs on their sides behind, bottles and a brewing stand.
    for x in list(range(7, 13)) + list(range(21, 26)):
        put(x, GROUND, 21, "minecraft:spruce_stairs", facing="south", half="bottom", shape="straight", waterlogged=False) if x % 2 == 0 else None
        put(x, GROUND, 22, "minecraft:barrel", facing="up", open=False)
        put(x, GROUND + 1, 22, "minecraft:spruce_slab", type="bottom", waterlogged=False)
        put(x, GROUND, 25, "minecraft:barrel", facing="north", open=False)
        put(x, GROUND + 1, 25, "minecraft:barrel", facing="north", open=False) if x % 3 else put(x, GROUND + 1, 25, "minecraft:bookshelf")
        put(x, GROUND + 2, 25, "minecraft:spruce_slab", type="bottom", waterlogged=False)
    put(9, GROUND + 2, 22, "minecraft:brewing_stand", has_bottle_0=True, has_bottle_1=False, has_bottle_2=True)
    # The Guild Tap: a station in the counter (see Stations.java), with a sign on the beam above.
    put(11, GROUND, 22, "arcaneguilds:edolas_station", kind="guild_tap")
    put(11, GROUND + 1, 22, "minecraft:air")
    put(11, GROUND + 2, 22, "minecraft:spruce_planks")
    sign(11, GROUND + 2, 21, "north", ["Guild Tap", "A free mug", "every day"])
    put(23, GROUND + 2, 22, "minecraft:white_candle", candles=2, lit=True, waterlogged=False)
    put(11, GROUND + 3, 25, "minecraft:flower_pot")
    # Tables (a fence and a pressure plate) with stair chairs and candles.
    for tx in (9, 23):
        for tz in (11, 16):
            fence(tx, GROUND, tz)
            put(tx, GROUND + 1, tz, "minecraft:spruce_pressure_plate", powered=False)
            put(tx - 1, GROUND, tz, "minecraft:spruce_stairs", facing="west", half="bottom", shape="straight", waterlogged=False)
            put(tx + 1, GROUND, tz, "minecraft:spruce_stairs", facing="east", half="bottom", shape="straight", waterlogged=False)
            put(tx, GROUND, tz - 1, "minecraft:spruce_stairs", facing="north", half="bottom", shape="straight", waterlogged=False)
    for tx, tz in ((12, 13), (20, 13), (12, 18), (20, 18)):
        put(tx, GROUND, tz, "minecraft:dark_oak_slab", type="top", waterlogged=False)
        put(tx, GROUND + 1, tz, "minecraft:candle", candles=1, lit=True, waterlogged=False)
    # The request board by the west wall, under the gallery.
    put(X0 + 1, GROUND, 13, "arcaneguilds:request_board")
    sign(X0 + 2, GROUND, 13, "east", ["", "Requests", "", ""])
    # The return ring on the east side: walk through it to go back to Earth Land. Lacrima lamps either side.
    for z in range(14, 19):
        for y in range(GROUND, GROUND + 5):
            if z in (14, 18) or y == GROUND + 4:
                put(25, y, z, "minecraft:crying_obsidian")
    for z in (13, 19):
        put(25, GROUND, z, "minecraft:polished_blackstone")
        put(25, GROUND + 1, z, "minecraft:sea_lantern")
    sign(24, GROUND + 4, 16, "west", ["", "Back to", "the main world", ""])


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
