#!/usr/bin/env python3
"""Generate the E2.4 vehicle models, their textures and the item icons (original art).

One table (MODELS) describes each vehicle as named parts made of boxes. From it this script writes:
  common/.../world/edolas/vehicle/client/VehicleModels.java   the model code (do not edit by hand)
  textures/entity/vehicle/<frame>.png                          a texture laid out to match
  textures/item/<item>.png and models/item/<item>.json         inventory icons
so the model and its texture can never drift apart. A modeller can replace any vehicle with a Blockbench
export later; until then these are low-poly placeholders in the style guide's look (cel shading, ink edges).

Coordinates are model units (1/16 block), y pointing down, the ground at y = 24 and the front toward -z.
Part names carry their role: wheel_* spin with distance, prop_* spin while the engine runs,
engine_* only show with an engine fitted, and *glow* parts light up while it has fuel.

Run from the repository root:
    python3 tools/art/edolas/make_vehicles.py
"""
import json
from pathlib import Path
from PIL import Image

RES = Path("common/src/main/resources/assets/arcaneguilds")
JAVA = Path("common/src/main/java/com/arcaneguilds/world/edolas/vehicle/client/VehicleModels.java")
INK = (22, 18, 31)

# Each colour: (light top, base side, shadow bottom).
PAL = {
    "wood":    ((176, 124, 80), (139, 94, 60), (98, 64, 42)),
    "wood_lt": ((206, 160, 108), (178, 132, 86), (130, 92, 58)),
    "brass":   ((242, 214, 134), (214, 176, 84), (158, 120, 50)),
    "iron":    ((150, 150, 160), (112, 112, 124), (78, 78, 90)),
    "dark":    ((70, 66, 78), (48, 45, 54), (30, 28, 36)),
    "tire":    ((70, 64, 74), (44, 40, 48), (30, 26, 34)),
    "leather": ((190, 78, 70), (152, 52, 50), (108, 34, 36)),
    "seat":    ((92, 74, 66), (70, 54, 50), (48, 36, 34)),
    "royal":   ((92, 136, 214), (56, 96, 172), (36, 62, 122)),
    "envelope": ((120, 160, 226), (84, 124, 196), (56, 86, 148)),
    "red":     ((236, 84, 64), (198, 44, 38), (136, 24, 28)),
    "cream":   ((250, 240, 212), (234, 220, 184), (190, 174, 140)),
    "teal":    ((96, 204, 190), (56, 168, 156), (34, 118, 112)),
    "ivory":   ((250, 248, 236), (230, 226, 210), (184, 178, 160)),
    "glass":   ((214, 248, 240), (168, 228, 218), (120, 186, 180)),
    "canvas":  ((244, 236, 206), (222, 210, 172), (178, 164, 128)),
    "crystal": ((150, 248, 232), (86, 224, 208), (40, 150, 150)),
    "lamp":    ((255, 250, 210), (255, 236, 160), (220, 190, 110)),
    "taillight": ((255, 120, 110), (230, 60, 56), (170, 30, 34)),
    "ember":   ((255, 214, 90), (255, 150, 50), (210, 80, 30)),
}
FLAME_OUT, FLAME_IN = (255, 146, 36), (255, 222, 84)


def box(x, y, z, w, h, d, color, *decals):
    """A cuboid in model units. Decals paint over its faces: flames, sigil, planks, panels, grille, stripe:<colour>,
    smooth (no ink edge on top or front)."""
    return (x, y, z, w, h, d, color, decals)


def wheel(name, x, y, z, w, r):
    return (name, (x, y, z), [box(-w / 2, -r, -r, w, 2 * r, 2 * r, "tire")])


def wheels(xs, zs_r, w):
    """Four wheels: per axle (z, radius), one each side; the pivot is the hub, resting on the ground (y 24)."""
    out = []
    for (z, r), axle in zip(zs_r, ("front", "back")):
        for x, side in zip(xs, ("l", "r")):
            out.append(wheel(f"wheel_{axle}_{side}", x, 24 - r, z, w, r))
    return out


def part(name, boxes, pivot=(0, 0, 0)):
    px, py, pz = pivot
    return (name, pivot, [(x - px, y - py, z - pz, w, h, d, c, dec) for (x, y, z, w, h, d, c, dec) in boxes])


def mirror(b):
    """The same box on the other side (x flipped), for left/right pairs."""
    x, y, z, w, h, d, c, dec = b
    return box(-x - w, y, z, w, h, d, c, *dec)


# Designs (see docs/terraforming/edolas/VEHICLES.md for the research behind them):
#  - lacrima_cart: a one-seat open runabout, cream and teal, the lacrima caged in its nose.
#  - magic_four_wheel: the Edolas street racer. A low red wedge rising to a high tail, flames licking along its
#    flanks and our guild crest on the doors; the lacrima engine sits exposed behind the seats and feeds twin
#    exhausts (which burn mobs behind it at speed), and its wheels throw flames when it's flat out.
#  - river_skiff: an ivory runabout boat with a teal stripe, a raked windscreen and a stern lacrima jet.
#  - sky_skiff: a small Royal-Army-style airship: a planked gondola under a blue gasbag, with propeller pods on
#    outriggers and a stern propeller.
SIDE_L = box(-13, 9, -8, 2, 8, 28, "red", "flames", "sigil")
FENDER_F = box(-18, 12, -24, 5, 1, 12, "red")
FENDER_B = box(-18, 11, 9, 5, 1, 14, "red")
RUN_SIDE = box(-9, 12, -10, 2, 5, 22, "teal", "stripe:cream")
RUN_FENDER = box(-12, 13, -15, 4, 1, 8, "teal")
SKIFF_SIDE = box(-10, 15, -20, 2, 9, 40, "ivory", "stripe:teal")
GONDOLA_SIDE = box(-12, 12, -22, 2, 12, 44, "wood", "planks")
STRUT = box(-12, -21, -16, 1, 33, 1, "brass")
OUTRIGGER = box(-24, 16, -2, 12, 2, 2, "brass")
POD = box(-29, 13, -7, 6, 6, 10, "brass")

MODELS = {
    "lacrima_cart": [
        part("body_floor", [box(-8, 16, -16, 16, 3, 30, "cream")]),
        part("body_nose", [box(-6, 13, -21, 12, 5, 6, "teal", "grille"), box(-4, 15, -24, 8, 3, 3, "teal")]),
        part("body_sides", [RUN_SIDE, mirror(RUN_SIDE)]),
        part("body_fenders", [RUN_FENDER, mirror(RUN_FENDER)]),
        part("body_seat", [box(-5, 12, 0, 10, 2, 8, "leather"), box(-5, 4, 8, 10, 8, 2, "leather")]),
        part("body_rollbar", [box(-7, -3, 10, 1, 15, 1, "brass"), box(6, -3, 10, 1, 15, 1, "brass"),
                              box(-7, -4, 10, 14, 1, 1, "brass")]),
        part("body_steering", [box(-1, 9, -7, 2, 7, 1, "iron"), box(-3, 6, -7, 6, 3, 1, "dark")]),
        part("body_tail", [box(-7, 13, 14, 14, 4, 2, "cream")]),
        part("glow_tail", [box(-6, 14, 16, 3, 1, 1, "taillight"), box(3, 14, 16, 3, 1, 1, "taillight")]),
        part("engine_cage", [box(-5, 12, -17, 10, 1, 8, "brass"), box(-5, 7, -17, 1, 5, 1, "brass"),
                             box(4, 7, -17, 1, 5, 1, "brass"), box(-5, 7, -10, 1, 5, 1, "brass"),
                             box(4, 7, -10, 1, 5, 1, "brass"), box(-5, 6, -17, 10, 1, 8, "brass")]),
        part("engine_glow", [box(-3, 8, -16, 6, 4, 6, "crystal")]),
        *wheels((-10, 10), ((-12, 4), (9, 5)), 3),
    ],
    "magic_four_wheel": [
        part("body_floor", [box(-12, 16, -26, 24, 3, 52, "dark")]),
        # The wedge: thin steps, one unit higher every few, so it reads as a slope from the nose up to the windshield.
        part("body_nose", [box(-7, 17, -37, 14, 2, 3, "red", "smooth"), box(-9, 16, -34, 18, 3, 4, "red", "flames", "smooth"),
                           box(-11, 15, -30, 22, 4, 4, "red", "flames", "smooth"), box(-12, 14, -26, 24, 5, 4, "red", "flames", "smooth"),
                           box(-12, 13, -22, 24, 6, 4, "red", "flames", "smooth")]),
        part("body_hood", [box(-12, 12, -18, 24, 7, 5, "red", "flames", "smooth"), box(-12, 11, -13, 24, 8, 4, "red", "flames", "smooth")]),
        part("body_sides", [SIDE_L, mirror(SIDE_L)]),
        part("body_fenders", [FENDER_F, mirror(FENDER_F), FENDER_B, mirror(FENDER_B)]),
        part("body_deck", [box(-12, 6, 20, 24, 11, 10, "red", "flames", "sigil")]),
        part("body_spoiler", [box(-14, 1, 26, 28, 1, 5, "dark"), box(-10, 2, 28, 1, 4, 1, "dark"),
                              box(9, 2, 28, 1, 4, 1, "dark")]),
        part("body_windshield", [box(-11, 5, -9, 22, 6, 1, "glass")]),
        part("body_pillars", [box(-12, 5, -9, 1, 6, 1, "dark"), box(11, 5, -9, 1, 6, 1, "dark")]),
        part("body_seat_front", [box(-6, 12, -6, 12, 2, 8, "seat"), box(-6, 4, 2, 12, 8, 2, "seat")]),
        part("body_seat_back", [box(-6, 12, 9, 12, 2, 8, "seat"), box(-6, 5, 17, 12, 7, 2, "seat")]),
        part("glow_lamp", [box(-12, 14, -27, 3, 2, 1, "lamp"), box(9, 14, -27, 3, 2, 1, "lamp")]),
        part("glow_tail", [box(-11, 9, 30, 4, 2, 1, "taillight"), box(7, 9, 30, 4, 2, 1, "taillight")]),
        part("engine_block", [box(-6, 3, 21, 12, 3, 7, "brass"), box(-9, 12, 30, 3, 3, 5, "iron"),
                              box(6, 12, 30, 3, 3, 5, "iron")]),
        part("engine_glow", [box(-3, 0, 22, 6, 3, 5, "crystal"), box(-9, 12, 35, 3, 3, 1, "ember"),
                             box(6, 12, 35, 3, 3, 1, "ember")]),
        *wheels((-15, 15), ((-18, 4.5), (16, 5.5)), 3),
        part("body_hubcaps", [box(-17, 18, -19, 1, 2, 2, "red"), box(16, 18, -19, 1, 2, 2, "red"),
                              box(-17, 17, 15, 1, 2, 2, "red"), box(16, 17, 15, 1, 2, 2, "red")]),
    ],
    "river_skiff": [
        part("body_hull", [box(-8, 21, -20, 16, 3, 40, "teal")]),
        part("body_sides", [SKIFF_SIDE, mirror(SKIFF_SIDE)]),
        part("body_bow", [box(-8, 15, -24, 16, 8, 4, "ivory", "stripe:teal"), box(-6, 16, -28, 12, 6, 4, "ivory"),
                          box(-3, 17, -31, 6, 4, 3, "ivory"), box(-8, 14, -24, 16, 1, 6, "wood_lt", "planks")]),
        part("body_stern", [box(-8, 15, 20, 16, 8, 2, "ivory", "stripe:teal")]),
        part("body_rail", [box(-10, 14, -20, 2, 1, 40, "brass"), box(8, 14, -20, 2, 1, 40, "brass")]),
        part("body_windscreen", [box(-7, 9, -9, 14, 5, 1, "glass"), box(-8, 9, -9, 1, 6, 1, "brass"),
                                 box(7, 9, -9, 1, 6, 1, "brass")]),
        part("body_bench_front", [box(-8, 17, -4, 16, 2, 6, "wood_lt", "planks")]),
        part("body_bench_back", [box(-8, 17, 10, 16, 2, 6, "wood_lt", "planks")]),
        part("body_pennant", [box(0, 1, 18, 1, 13, 1, "brass"), box(1, 1, 18, 6, 4, 1, "red")]),
        part("engine_pod", [box(-4, 13, 22, 8, 7, 6, "brass")]),
        part("engine_glow", [box(-2, 11, 23, 4, 2, 4, "crystal")]),
        part("prop_main", [box(-5, 18, 28, 10, 2, 1, "iron")], pivot=(0, 19, 28)),
    ],
    "sky_skiff": [
        part("body_hull", [box(-10, 19, -22, 20, 5, 44, "wood", "planks"), box(-3, 23, -18, 6, 1, 36, "brass")]),
        part("body_sides", [GONDOLA_SIDE, mirror(GONDOLA_SIDE)]),
        part("body_rail", [box(-12, 11, -22, 2, 1, 44, "brass"), box(10, 11, -22, 2, 1, 44, "brass")]),
        part("body_bow", [box(-10, 12, -26, 20, 9, 4, "wood", "planks"), box(-7, 13, -29, 14, 6, 3, "wood")]),
        part("body_stern", [box(-10, 12, 22, 20, 8, 3, "wood", "planks")]),
        part("body_bench_front", [box(-10, 15, -4, 20, 2, 6, "wood_lt")]),
        part("body_bench_back", [box(-10, 15, 10, 20, 2, 6, "wood_lt")]),
        part("body_struts", [STRUT, mirror(STRUT), box(-12, -21, 15, 1, 33, 1, "brass"),
                             box(11, -21, 15, 1, 33, 1, "brass")]),
        # The gasbag: layered so its silhouette is rounded, tapering to a nose and a tail.
        part("body_envelope", [box(-12, -36, -30, 24, 12, 60, "envelope", "panels", "sigil"),
                               box(-10, -40, -28, 20, 4, 56, "envelope", "panels"),
                               box(-7, -42, -24, 14, 2, 48, "envelope"),
                               box(-10, -24, -28, 20, 2, 56, "envelope"),
                               box(-6, -22, -20, 12, 1, 40, "envelope"),
                               box(-10, -35, -34, 20, 10, 4, "envelope"), box(-6, -33, -37, 12, 6, 3, "envelope"),
                               box(-10, -35, 30, 20, 10, 3, "envelope"), box(-6, -33, 33, 12, 6, 3, "envelope"),
                               box(-12.5, -37, -16, 25, 14, 1, "brass"), box(-12.5, -37, 15, 25, 14, 1, "brass")]),
        part("body_fins", [box(-1, -50, 26, 2, 10, 10, "royal"), box(-20, -31, 28, 8, 2, 8, "royal"),
                           box(12, -31, 28, 8, 2, 8, "royal")]),
        part("body_outriggers", [OUTRIGGER, mirror(OUTRIGGER), POD, mirror(POD)]),
        part("glow_pods", [box(-28, 11, -4, 4, 2, 4, "crystal"), box(24, 11, -4, 4, 2, 4, "crystal")]),
        part("glow_bow", [box(-2, 11, -31, 4, 4, 2, "lamp")]),
        part("engine_block", [box(-4, 9, 25, 8, 6, 5, "brass")]),
        part("engine_glow", [box(-2, 7, 26, 4, 2, 3, "crystal")]),
        part("prop_l", [box(-31, 15, -8, 10, 2, 1, "iron")], pivot=(-26, 16, -8)),
        part("prop_r", [box(21, 15, -8, 10, 2, 1, "iron")], pivot=(26, 16, -8)),
        part("prop_main", [box(-5, 11, 30, 10, 2, 1, "iron")], pivot=(0, 12, 30)),
    ],
}


def uv_size(b):
    w, h, d = (max(1, round(v)) for v in b[3:6])
    return 2 * d + 2 * w, d + h


def pack(model):
    """Shelf-pack every box's UV area; returns {(part, index): (u, v)} and the texture size."""
    boxes = [(name, i, b) for name, _, bs in model for i, b in enumerate(bs)]
    boxes.sort(key=lambda t: -uv_size(t[2])[1])
    for width in (64, 128, 256, 512):
        x = y = row = 0
        spots, ok = {}, True
        for name, i, b in boxes:
            bw, bh = uv_size(b)
            if bw > width:
                ok = False
                break
            if x + bw > width:
                x, y, row = 0, y + row, 0
            spots[(name, i)] = (x, y)
            x, row = x + bw, max(row, bh)
        height = y + row
        if ok and height <= width:
            size = 16
            while size < height:
                size *= 2
            return spots, width, size
    raise SystemExit("model too big to pack")


def face(img, x0, y0, w, h, colour, ink=True, hub=False):
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            edge = ink and w >= 3 and h >= 3 and (x in (x0, x0 + w - 1) or y in (y0, y0 + h - 1))
            img.putpixel((x, y), INK if edge else colour)
    if hub and w >= 6 and h >= 6:
        cx, cy = x0 + w / 2 - .5, y0 + h / 2 - .5
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                if (x - cx) ** 2 + (y - cy) ** 2 <= (min(w, h) / 5) ** 2 + .3:
                    img.putpixel((x, y), PAL["brass"][1])


def inside(x0, y0, w, h):
    """The pixels of a face inside its ink edge."""
    return [(x, y) for y in range(y0 + 1, y0 + h - 1) for x in range(x0 + 1, x0 + w - 1)]


def flames(img, x0, y0, w, h):
    """Tongues of flame rising from the bottom edge: orange outside, yellow at the heart."""
    import math
    for x in range(x0 + 1, x0 + w - 1):
        i = x - x0
        tongue = (h - 2) * (0.35 + 0.45 * abs(math.sin(i * 0.75 + 0.6)) * (0.7 + 0.3 * math.sin(i * 0.31)))
        for k in range(int(round(tongue))):
            y = y0 + h - 2 - k
            img.putpixel((x, y), FLAME_IN if k < tongue * 0.45 else FLAME_OUT)


def sigil(img, x0, y0, w, h):
    """Our guild crest (original): a lacrima diamond with brass wings, centred on the face."""
    if w < 11 or h < 6:
        return
    cx, cy = x0 + w // 2, y0 + h // 2
    for dy in range(-2, 3):
        for dx in range(-2, 3):
            if abs(dx) + abs(dy) <= 2:
                img.putpixel((cx + dx, cy + dy), INK if abs(dx) + abs(dy) == 2 else PAL["crystal"][1])
    img.putpixel((cx, cy - 1), PAL["crystal"][0])
    for side in (-1, 1):
        for k, dy in ((3, 0), (4, -1), (5, -1), (4, 0)):
            img.putpixel((cx + side * k, cy + dy), PAL["brass"][0])


def decorate(img, decal, x0, y0, w, h, kind, colour):
    if w < 3 or h < 3:
        return
    if decal == "flames" and kind == "side":
        flames(img, x0, y0, w, h)
    elif decal == "sigil" and kind in ("side", "top"):
        sigil(img, x0, y0, w, h)
    elif decal == "planks" and kind != "bottom":
        for x, y in inside(x0, y0, w, h):
            if (y - y0) % 3 == 0 or (x - x0 + 5 * ((y - y0) // 3)) % 9 == 0:
                img.putpixel((x, y), PAL[colour][2])
    elif decal == "panels":
        for x, y in inside(x0, y0, w, h):
            if (x - x0) % 6 == 0:
                img.putpixel((x, y), PAL[colour][2])
            elif (x - x0) % 6 == 1:
                img.putpixel((x, y), PAL[colour][0])
    elif decal == "grille" and kind == "front":
        for x, y in inside(x0, y0, w, h):
            if (x - x0) % 2 == 0 and y0 + 1 < y < y0 + h - 2:
                img.putpixel((x, y), INK)
    elif decal.startswith("stripe:") and kind in ("side", "front", "back"):
        band = PAL[decal.split(":")[1]][1]
        mid = y0 + h // 3
        for x in range(x0 + 1, x0 + w - 1):
            for y in (mid, mid + 1):
                if y < y0 + h - 1:
                    img.putpixel((x, y), band)


def paint(img, u, v, b, name):
    w, h, d = (max(1, round(t)) for t in b[3:6])
    light, base, dark = PAL[b[6]]
    wheel = name.startswith("wheel")
    faces = [((u + d, v, w, d), light, "top"), ((u + d + w, v, w, d), dark, "bottom"),
             ((u, v + d, d, h), base, "side"), ((u + d, v + d, w, h), base, "front"),
             ((u + d + w, v + d, d, h), base, "side"), ((u + 2 * d + w, v + d, w, h), base, "back")]
    for rect_, colour, kind in faces:  # "smooth": no ink on top or front, so stacked steps read as one slope
        smooth = "smooth" in b[7] and kind in ("top", "front")
        face(img, *rect_, light if smooth else colour, ink=not smooth, hub=wheel and kind == "side")
    for decal in b[7]:
        for rect_, _, kind in faces:
            decorate(img, decal, *rect_, kind, b[6])
    if "crystal" == b[6] and w >= 3:
        img.putpixel((u + d + 1, v + 1 if d > 2 else v), (230, 255, 248))


def fmt(v):
    return f"{float(v):g}F"


def java(models):
    out = ["package com.arcaneguilds.world.edolas.vehicle.client;", "",
           "import com.arcaneguilds.world.edolas.vehicle.VehicleFrame;",
           "import net.minecraft.client.model.geom.PartPose;",
           "import net.minecraft.client.model.geom.builders.CubeListBuilder;",
           "import net.minecraft.client.model.geom.builders.LayerDefinition;",
           "import net.minecraft.client.model.geom.builders.MeshDefinition;",
           "import net.minecraft.client.model.geom.builders.PartDefinition;", "",
           "/** GENERATED by tools/art/edolas/make_vehicles.py from its MODELS table. Edit the table, not this file. */",
           "public final class VehicleModels {", "    private VehicleModels() {}", ""]
    out += ["    public static LayerDefinition of(VehicleFrame frame) {", "        return switch (frame) {"]
    for frame, (method, _) in models.items():
        out.append(f"            case {frame} -> {method}();")
    out += ["        };", "    }", "", "    public static String[] parts(VehicleFrame frame) {",
            "        return switch (frame) {"]
    for frame, (_, model) in models.items():
        names = ", ".join(f'"{n}"' for n, _, _ in model)
        out.append(f"            case {frame} -> new String[] {{{names}}};")
    out += ["        };", "    }"]
    for frame, (method, model) in models.items():
        spots, tw, th = pack(model)
        out += ["", f"    static LayerDefinition {method}() {{", "        MeshDefinition mesh = new MeshDefinition();",
                "        PartDefinition root = mesh.getRoot();"]
        for name, (px, py, pz), bs in model:
            cubes = "".join(
                f".texOffs({spots[(name, i)][0]}, {spots[(name, i)][1]}).addBox({fmt(x)}, {fmt(y)}, {fmt(z)}, "
                f"{fmt(w)}, {fmt(h)}, {fmt(d)})" for i, (x, y, z, w, h, d, *_) in enumerate(bs))
            out.append(f'        root.addOrReplaceChild("{name}", CubeListBuilder.create(){cubes}, '
                       f"PartPose.offset({fmt(px)}, {fmt(py)}, {fmt(pz)}));")
        out += [f"        return LayerDefinition.create(mesh, {tw}, {th});", "    }"]
    out.append("}")
    return "\n".join(out) + "\n"


# ---- item icons (16x16) ----

def icon():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def rect(img, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if 0 <= x < 16 and 0 <= y < 16:
                img.putpixel((x, y), c + (255,) if len(c) == 3 else c)


def outline(img):
    solid = {(x, y) for y in range(16) for x in range(16) if img.getpixel((x, y))[3]}
    for x, y in list(solid):
        for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if 0 <= nx < 16 and 0 <= ny < 16 and (nx, ny) not in solid:
                img.putpixel((nx, ny), INK + (255,))
    return img


def wheel_icon(img, cx, cy):
    rect(img, cx - 1, cy - 1, cx + 1, cy + 1, PAL["tire"][1])
    img.putpixel((cx, cy), PAL["brass"][1] + (255,))


def cart_icon():
    img = icon()
    rect(img, 2, 8, 13, 9, PAL["cream"][1]); rect(img, 2, 8, 13, 8, PAL["cream"][0])
    rect(img, 1, 7, 4, 9, PAL["teal"][1]); rect(img, 4, 7, 8, 7, PAL["teal"][1])
    rect(img, 9, 5, 10, 7, PAL["leather"][1]); rect(img, 11, 2, 11, 7, PAL["brass"][1]); rect(img, 9, 2, 11, 2, PAL["brass"][1])
    img.putpixel((2, 6), PAL["crystal"][1] + (255,)); img.putpixel((3, 6), PAL["crystal"][0] + (255,))
    wheel_icon(img, 4, 11); wheel_icon(img, 11, 11)
    return outline(img)


def four_wheel_icon():
    img = icon()
    for x in range(1, 15):  # the wedge: low nose, high tail
        top = 9 - (x - 1) * 4 // 13
        rect(img, x, top, x, 10, PAL["red"][1])
    rect(img, 6, 9, 9, 10, FLAME_OUT); rect(img, 7, 10, 8, 10, FLAME_IN); rect(img, 3, 10, 4, 10, FLAME_OUT)
    rect(img, 5, 6, 5, 7, PAL["glass"][1]); rect(img, 12, 4, 14, 4, PAL["dark"][1])
    img.putpixel((1, 9), PAL["lamp"][1] + (255,)); img.putpixel((11, 5), PAL["crystal"][1] + (255,))
    wheel_icon(img, 3, 12); wheel_icon(img, 12, 12)
    return outline(img)


def river_icon():
    img = icon()
    for x in range(1, 15):
        top = 8 if 2 < x < 13 else 9
        rect(img, x, top, x, 11 - (x < 3 or x > 12), PAL["ivory"][1])
    rect(img, 2, 10, 13, 10, PAL["teal"][1]); rect(img, 3, 8, 12, 8, PAL["brass"][1])
    rect(img, 5, 6, 5, 7, PAL["glass"][1]); rect(img, 12, 6, 14, 7, PAL["brass"][1])
    rect(img, 9, 3, 9, 7, PAL["brass"][1]); rect(img, 10, 3, 11, 4, PAL["red"][1])
    img.putpixel((13, 5), PAL["crystal"][1] + (255,))
    return outline(img)


def sky_icon():
    img = icon()
    rect(img, 2, 2, 13, 6, PAL["envelope"][1]); rect(img, 3, 1, 12, 1, PAL["envelope"][0])
    rect(img, 1, 3, 1, 5, PAL["envelope"][1]); rect(img, 14, 1, 14, 6, PAL["royal"][1])
    rect(img, 4, 7, 4, 9, PAL["brass"][1]); rect(img, 11, 7, 11, 9, PAL["brass"][1])
    rect(img, 3, 10, 12, 12, PAL["wood"][1]); rect(img, 3, 10, 12, 10, PAL["brass"][1])
    img.putpixel((7, 4), PAL["crystal"][1] + (255,)); img.putpixel((8, 4), PAL["crystal"][1] + (255,))
    img.putpixel((2, 11), PAL["lamp"][1] + (255,))
    return outline(img)


def engine_icon(level):
    img = icon()
    rect(img, 3, 5, 12, 12, PAL["brass"][1]); rect(img, 3, 5, 12, 5, PAL["brass"][0])
    rect(img, 3, 12, 12, 12, PAL["brass"][2]); rect(img, 6, 2, 9, 4, PAL["crystal"][1])
    img.putpixel((6, 2), PAL["crystal"][0] + (255,))
    for i in range(level):
        rect(img, 5 + 2 * i, 8, 5 + 2 * i, 10, INK)
    return outline(img)


def blueprint_icon(level):
    img = icon()
    rect(img, 2, 2, 13, 13, (52, 98, 170)); rect(img, 2, 2, 13, 2, (80, 130, 204))
    for x, y in ((5, 6), (6, 6), (7, 6), (8, 6), (9, 6), (10, 6), (5, 7), (10, 7), (5, 8), (10, 8), (5, 9), (6, 9),
                 (7, 9), (8, 9), (9, 9), (10, 9), (7, 4), (8, 4), (7, 5), (8, 5)):
        img.putpixel((x, y), (220, 236, 255, 255))
    for i in range(level):
        img.putpixel((5 + 2 * i, 11), (255, 232, 140, 255))
    return outline(img)


ICONS = {"lacrima_cart": cart_icon, "magic_four_wheel": four_wheel_icon, "river_skiff": river_icon,
         "sky_skiff": sky_icon,
         **{f"{t}_engine": (lambda n=n: engine_icon(n)) for n, t in ((1, "spark"), (2, "flame"), (3, "sky"))},
         **{f"{t}_engine_blueprint": (lambda n=n: blueprint_icon(n)) for n, t in ((1, "spark"), (2, "flame"), (3, "sky"))}}

FRAMES = {"CART": "lacrima_cart", "FOUR_WHEEL": "magic_four_wheel", "RIVER_SKIFF": "river_skiff",
          "SKY_SKIFF": "sky_skiff"}

if __name__ == "__main__":
    methods = {}
    for frame, name in FRAMES.items():
        model = MODELS[name]
        spots, tw, th = pack(model)
        img = Image.new("RGBA", (tw, th), (0, 0, 0, 0))
        for pname, _, bs in model:
            for i, b in enumerate(bs):
                paint(img, *spots[(pname, i)], b, pname)
        out = RES / f"textures/entity/vehicle/{name}.png"
        out.parent.mkdir(parents=True, exist_ok=True)
        img.save(out)
        print("wrote", out, f"{tw}x{th}")
        methods[frame] = ("".join(p.title() if i else p for i, p in enumerate(name.split("_"))), model)
    JAVA.parent.mkdir(parents=True, exist_ok=True)
    JAVA.write_text(java(methods))
    print("wrote", JAVA)
    for item, make in ICONS.items():
        out = RES / f"textures/item/{item}.png"
        make().save(out)
        (RES / f"models/item/{item}.json").write_text(json.dumps(
            {"parent": "minecraft:item/generated", "textures": {"layer0": f"arcaneguilds:item/{item}"}}, indent=2) + "\n")
    print("wrote", len(ICONS), "item icons")
