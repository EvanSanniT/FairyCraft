"""Draws the Guild Quest Board: a 3 by 2 block board of pinned requests, cut into one picture per block, its models and
its blockstate, plus the pictures its window uses. Run it from the repository's root: python3 tools/art/guild/make_quest_board.py"""
import json, os, random
from PIL import Image, ImageDraw

ROOT = "common/src/main/resources/assets/arcaneguilds/"
PX = 32                                                     # pixels to a block
INK, WOOD, WOOD_LIGHT, WOOD_DARK = (42, 29, 21), (122, 78, 44), (158, 106, 62), (84, 52, 30)
CORK = [(190, 143, 92), (182, 134, 84), (199, 152, 100), (173, 126, 78)]
PAPER = [(244, 230, 198), (236, 218, 180), (250, 240, 216), (229, 208, 166)]
PINS = [(200, 50, 50), (58, 114, 216), (232, 184, 56), (60, 160, 90)]


def cork(size, seed):
    r = random.Random(seed)
    im = Image.new("RGB", size)
    for x in range(size[0]):
        for y in range(size[1]):
            im.putpixel((x, y), r.choice(CORK))
    return im


def paper(d, r, x, y, w, h, kind):
    base = r.choice(PAPER)
    d.rectangle((x + 1, y + 1, x + w, y + h), fill=(132, 92, 54))                    # its shadow on the cork
    d.rectangle((x, y, x + w - 1, y + h - 1), fill=base, outline=(150, 118, 78))
    if kind == "poster":                                                             # a picture of what to hunt
        d.rectangle((x + 2, y + 4, x + w - 3, y + h // 2 + 1), fill=(196, 164, 116))
        cx, cy = x + w // 2, y + h // 4 + 2
        d.ellipse((cx - 2, cy - 2, cx + 2, cy + 2), fill=INK)
        d.point([(cx - 1, cy), (cx + 1, cy)], fill=(200, 50, 50))
        for i, yy in enumerate(range(y + h // 2 + 3, y + h - 2, 2)):
            d.line((x + 2, yy, x + w - 3 - (i % 2) * 2, yy), fill=(120, 92, 64))
    else:
        d.line((x + 2, y + 3, x + w - 3, y + 3), fill=INK)                           # the title, then its lines
        for i, yy in enumerate(range(y + 5, y + h - 3, 2)):
            d.line((x + 2, yy, x + w - 3 - r.randrange(0, 4), yy), fill=(140, 110, 78))
        if kind == "seal":
            d.rectangle((x + w - 4, y + h - 4, x + w - 3, y + h - 3), fill=(190, 40, 40))
    d.rectangle((x + w // 2, y, x + w // 2 + 1, y + 1), fill=r.choice(PINS))


def board():
    w, h = 3 * PX, 2 * PX
    r = random.Random(7)
    im = Image.new("RGB", (w, h), WOOD)
    im.paste(cork((w - 8, h - 14), 3), (4, 10))
    d = ImageDraw.Draw(im)
    for y in (0, 9, h - 4):                                                          # rails of the frame
        d.line((0, y, w, y), fill=WOOD_LIGHT if y else WOOD_DARK)
    for x in range(0, w, 5):
        d.point((x + r.randrange(4), r.choice((3, 5, 7, h - 2))), fill=WOOD_DARK)
    d.rectangle((0, 0, w - 1, h - 1), outline=WOOD_DARK)
    d.rectangle((3, 9, w - 4, h - 4), outline=WOOD_DARK)
    # the name plate, with letters of 3 by 5
    d.rectangle((30, 1, 65, 8), fill=(232, 190, 92), outline=WOOD_DARK)
    font = {"Q": ("111", "101", "101", "111", "001"), "U": ("101", "101", "101", "101", "111"), "E": ("111", "100", "110", "100", "111"),
            "S": ("111", "100", "111", "001", "111"), "T": ("111", "010", "010", "010", "010")}
    x = 35
    for c in "QUESTS":
        for yy, row in enumerate(font[c]):
            for xx, on in enumerate(row):
                if on == "1":
                    d.point((x + xx, 2 + yy), fill=INK)
        x += 4
    for x, y, pw, ph, kind in ((6, 12, 15, 19, "poster"), (23, 13, 12, 14, "text"), (37, 12, 14, 12, "seal"), (54, 13, 15, 20, "poster"), (71, 12, 19, 13, "text"),
                               (7, 34, 19, 14, "seal"), (24, 30, 11, 16, "text"), (37, 27, 15, 20, "poster"), (54, 36, 13, 17, "text"), (69, 28, 11, 13, "seal"),
                               (81, 27, 10, 17, "text"), (8, 50, 16, 9, "text"), (27, 48, 13, 11, "text"), (43, 49, 10, 10, "seal"), (70, 44, 14, 15, "poster")):
        paper(d, r, x, y, pw, ph, kind)
    return im


def main():
    tex = ROOT + "textures/block/quest_board"
    os.makedirs(tex, exist_ok=True)
    os.makedirs(ROOT + "models/block/quest_board", exist_ok=True)
    im = board()
    names = ("left", "middle", "right")
    for col, name in enumerate(names):
        for row, half in enumerate(("upper", "lower")):
            im.crop((col * PX, row * PX, col * PX + PX, row * PX + PX)).save(f"{tex}/{half}_{name}.png")
    back = Image.new("RGB", (PX, PX), WOOD)
    d = ImageDraw.Draw(back)
    for y in range(0, PX, 8):
        d.line((0, y, PX, y), fill=WOOD_DARK)
        d.line((0, y + 1, PX, y + 1), fill=WOOD_LIGHT)
    back.save(tex + "/wood.png")
    variants = {}
    turn = {"north": 0, "east": 90, "south": 180, "west": 270}
    for col, name in enumerate(names):
        for half in ("upper", "lower"):
            face = {"texture": "#front", "uv": [0, 0, 16, 16]}
            wood = {"texture": "#wood"}
            # facing north the reader looks south, so the board's left is east
            elements = [{"from": [0, 0, 13], "to": [16, 16, 15.5],
                         "faces": {"north": face, "south": wood, "up": wood, "down": wood, "east": wood, "west": wood}}]
            if half == "upper":
                elements.append({"from": [0, 14, 11.5], "to": [16, 16, 13], "faces": {s: {"texture": "#front" if s == "north" else "#wood", "uv": [0, 0, 16, 2]} for s in ("north", "up", "down", "east", "west")}})
            else:
                elements.append({"from": [0, 0, 12], "to": [16, 1.5, 13], "faces": {s: wood for s in ("north", "up", "down", "east", "west")}})
            if name != "middle":
                x = (14.5, 16) if name == "left" else (0, 1.5)
                elements.append({"from": [x[0], 0, 12], "to": [x[1], 16, 13], "faces": {s: wood for s in ("north", "up", "down", "east", "west")}})
            json.dump({"parent": "minecraft:block/block", "textures": {"particle": "arcaneguilds:block/quest_board/wood", "wood": "arcaneguilds:block/quest_board/wood",
                                                                      "front": f"arcaneguilds:block/quest_board/{half}_{name}"}, "elements": elements},
                      open(f"{ROOT}models/block/quest_board/{half}_{name}.json", "w"), indent=1)
            for facing, y in turn.items():
                v = {"model": f"arcaneguilds:block/quest_board/{half}_{name}"}
                if y:
                    v["y"] = y
                variants[f"column={col},facing={facing},half={half}"] = v
    json.dump({"variants": variants}, open(ROOT + "blockstates/quest_board.json", "w"), indent=1)
    icon = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(icon)
    d.rectangle((0, 2, 15, 13), fill=WOOD + (255,), outline=WOOD_DARK + (255,))
    d.rectangle((2, 4, 13, 11), fill=CORK[0] + (255,))
    for (x, y, w, h), pin in zip(((2, 4, 3, 4), (6, 5, 3, 5), (10, 4, 3, 3), (3, 9, 2, 2), (10, 8, 3, 3)), PINS + PINS):
        d.rectangle((x, y, x + w - 1, y + h - 1), fill=PAPER[0] + (255,))
        d.point((x + w // 2, y), fill=pin + (255,))
    os.makedirs(ROOT + "textures/item", exist_ok=True)
    icon.save(ROOT + "textures/item/quest_board.png")
    json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "arcaneguilds:item/quest_board"}}, open(ROOT + "models/item/quest_board.json", "w"), indent=1)
    os.makedirs(ROOT + "textures/gui/quest_board", exist_ok=True)
    cork((64, 64), 5).save(ROOT + "textures/gui/quest_board/cork.png")
    if os.environ.get("PREVIEW"):
        im.resize((im.width * 8, im.height * 8), Image.NEAREST).save(os.environ["PREVIEW"])


main()
