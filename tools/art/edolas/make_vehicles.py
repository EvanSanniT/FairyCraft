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
    "tire":    ((70, 64, 74), (44, 40, 48), (30, 26, 34)),
    "leather": ((190, 78, 70), (152, 52, 50), (108, 34, 36)),
    "royal":   ((92, 136, 214), (56, 96, 172), (36, 62, 122)),
    "glass":   ((214, 248, 240), (168, 228, 218), (120, 186, 180)),
    "canvas":  ((244, 236, 206), (222, 210, 172), (178, 164, 128)),
    "crystal": ((150, 248, 232), (86, 224, 208), (40, 150, 150)),
    "lamp":    ((255, 250, 210), (255, 236, 160), (220, 190, 110)),
}


def box(x, y, z, w, h, d, color):
    return (x, y, z, w, h, d, color)


def wheels(xs, y, zs, w, r):
    """Four wheels: pivots at (x, y, z) for each side and axle, the box centred on the pivot."""
    out = []
    for z, axle in zip(zs, ("front", "back")):
        for x, side in zip(xs, ("l", "r")):
            out.append((f"wheel_{axle}_{side}", (x, y, z), [box(-w / 2, -r, -r, w, 2 * r, 2 * r, "tire")]))
    return out


def part(name, boxes, pivot=(0, 0, 0)):
    px, py, pz = pivot
    return (name, pivot, [(x - px, y - py, z - pz, w, h, d, c) for (x, y, z, w, h, d, c) in boxes])


MODELS = {
    "lacrima_cart": [
        part("body_base", [box(-10, 14, -14, 20, 6, 28, "wood")]),
        part("body_back", [box(-8, 5, 8, 16, 9, 3, "wood_lt")]),
        part("body_cushion", [box(-7, 12, 0, 14, 2, 8, "leather")]),
        part("body_bumper", [box(-10, 16, -16, 20, 2, 2, "brass")]),
        part("body_tiller", [box(-1, 6, -4, 2, 8, 2, "iron"), box(-4, 5, -5, 8, 1, 2, "iron")]),
        part("engine_block", [box(-6, 9, -14, 12, 5, 8, "brass")]),
        part("engine_glow", [box(-2, 7, -12, 4, 2, 4, "crystal")]),
        *wheels((-11, 11), 20, (-9, 9), 2, 4),
    ],
    "magic_four_wheel": [
        part("body_chassis", [box(-14, 14, -26, 28, 6, 52, "royal")]),
        part("body_hood", [box(-12, 10, -26, 24, 4, 17, "royal")]),
        part("body_tail", [box(-12, 10, 21, 24, 4, 5, "royal")]),
        part("body_windshield", [box(-12, 3, -9, 24, 7, 1, "glass")]),
        part("body_pillars", [box(-13, 3, -9, 1, 11, 1, "brass"), box(12, 3, -9, 1, 11, 1, "brass")]),
        part("body_seat_front", [box(-11, 12, -2, 22, 2, 8, "leather"), box(-11, 5, 6, 22, 9, 3, "leather")]),
        part("body_seat_back", [box(-11, 12, 10, 22, 2, 8, "leather"), box(-11, 5, 18, 22, 9, 3, "leather")]),
        part("body_trim", [box(-14, 13, -27, 28, 1, 1, "brass")]),
        part("glow_lamp_l", [box(-12, 11, -27, 3, 2, 1, "lamp")]),
        part("glow_lamp_r", [box(9, 11, -27, 3, 2, 1, "lamp")]),
        part("engine_block", [box(-6, 7, -23, 12, 3, 10, "brass")]),
        part("engine_glow", [box(-3, 5, -20, 6, 2, 4, "crystal")]),
        *wheels((-15, 15), 19, (-16, 16), 4, 5),
    ],
    "river_skiff": [
        part("body_hull", [box(-9, 20, -20, 18, 4, 40, "wood")]),
        part("body_side_l", [box(-11, 15, -20, 2, 9, 40, "wood")]),
        part("body_side_r", [box(9, 15, -20, 2, 9, 40, "wood")]),
        part("body_bow", [box(-9, 15, -23, 18, 7, 3, "wood"), box(-6, 16, -25, 12, 5, 2, "wood")]),
        part("body_stern", [box(-9, 15, 20, 18, 7, 2, "wood")]),
        part("body_rail", [box(-11, 14, -20, 2, 1, 40, "brass"), box(9, 14, -20, 2, 1, 40, "brass")]),
        part("body_bench_front", [box(-9, 17, -4, 18, 2, 6, "wood_lt")]),
        part("body_bench_back", [box(-9, 17, 10, 18, 2, 6, "wood_lt")]),
        part("engine_pod", [box(-4, 12, 22, 8, 8, 6, "brass")]),
        part("engine_glow", [box(-2, 10, 23, 4, 2, 4, "crystal")]),
        part("prop_main", [box(-5, 18, 28, 10, 2, 1, "iron")], pivot=(0, 19, 28)),
    ],
    "sky_skiff": [
        part("body_hull", [box(-11, 18, -24, 22, 6, 48, "wood")]),
        part("body_side_l", [box(-13, 12, -24, 2, 12, 48, "wood")]),
        part("body_side_r", [box(11, 12, -24, 2, 12, 48, "wood")]),
        part("body_bow", [box(-11, 12, -28, 22, 7, 4, "wood")]),
        part("body_stern", [box(-11, 12, 24, 22, 7, 3, "wood")]),
        part("body_rail", [box(-13, 11, -24, 2, 1, 48, "brass"), box(11, 11, -24, 2, 1, 48, "brass")]),
        part("body_bench_front", [box(-11, 15, -4, 22, 2, 6, "wood_lt")]),
        part("body_bench_back", [box(-11, 15, 10, 22, 2, 6, "wood_lt")]),
        part("body_wing_l", [box(-37, 15, -6, 24, 2, 16, "canvas")]),
        part("body_wing_r", [box(13, 15, -6, 24, 2, 16, "canvas")]),
        part("body_mast", [box(-1, -6, -2, 2, 18, 2, "brass")]),
        part("body_fin", [box(-1, 0, 22, 2, 12, 8, "canvas")]),
        part("glow_crystal", [box(-3, -12, -4, 6, 6, 6, "crystal")]),
        part("body_pod_l", [box(-28, 17, -8, 6, 5, 8, "brass")]),
        part("body_pod_r", [box(22, 17, -8, 6, 5, 8, "brass")]),
        part("engine_glow", [box(-3, 9, 25, 6, 3, 3, "crystal")]),
        part("prop_l", [box(-30, 18, -9, 10, 2, 1, "iron")], pivot=(-25, 19, -9)),
        part("prop_r", [box(20, 18, -9, 10, 2, 1, "iron")], pivot=(25, 19, -9)),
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


def paint(img, u, v, b, name):
    w, h, d = (max(1, round(t)) for t in b[3:6])
    light, base, dark = PAL[b[6]]
    wheel = name.startswith("wheel")
    face(img, u + d, v, w, d, light)                                # top
    face(img, u + d + w, v, w, d, dark)                             # bottom
    face(img, u, v + d, d, h, base, hub=wheel)                      # one side
    face(img, u + d, v + d, w, h, base)                             # front
    face(img, u + d + w, v + d, d, h, base, hub=wheel)              # other side
    face(img, u + 2 * d + w, v + d, w, h, base)                     # back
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
                f"{fmt(w)}, {fmt(h)}, {fmt(d)})" for i, (x, y, z, w, h, d, _) in enumerate(bs))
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
    rect(img, 3, 7, 12, 9, PAL["wood"][1]); rect(img, 3, 7, 12, 7, PAL["wood"][0])
    rect(img, 10, 4, 11, 6, PAL["wood_lt"][1]); rect(img, 4, 5, 6, 6, PAL["brass"][1])
    img.putpixel((5, 4), PAL["crystal"][1] + (255,))
    wheel_icon(img, 4, 11); wheel_icon(img, 11, 11)
    return outline(img)


def four_wheel_icon():
    img = icon()
    rect(img, 1, 8, 14, 10, PAL["royal"][1]); rect(img, 1, 8, 14, 8, PAL["royal"][0])
    rect(img, 2, 6, 6, 7, PAL["royal"][1]); rect(img, 7, 4, 7, 7, PAL["glass"][1])
    rect(img, 9, 5, 13, 7, PAL["leather"][1]); img.putpixel((1, 9), PAL["lamp"][1] + (255,))
    wheel_icon(img, 4, 12); wheel_icon(img, 11, 12)
    return outline(img)


def river_icon():
    img = icon()
    for x in range(1, 15):
        top = 8 if 2 < x < 13 else 9
        rect(img, x, top, x, 11 - (x < 3 or x > 12), PAL["wood"][1])
    rect(img, 3, 8, 12, 8, PAL["brass"][1]); rect(img, 12, 5, 14, 7, PAL["brass"][1])
    img.putpixel((13, 4), PAL["crystal"][1] + (255,))
    return outline(img)


def sky_icon():
    img = icon()
    rect(img, 3, 9, 12, 11, PAL["wood"][1]); rect(img, 3, 9, 12, 9, PAL["brass"][1])
    rect(img, 0, 8, 15, 8, PAL["canvas"][1]); rect(img, 7, 3, 7, 8, PAL["brass"][1])
    rect(img, 6, 1, 8, 2, PAL["crystal"][1]); img.putpixel((6, 1), PAL["crystal"][0] + (255,))
    rect(img, 13, 5, 13, 8, PAL["canvas"][1])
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
