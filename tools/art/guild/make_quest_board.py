"""Draws the Guild Quest Board: a 5 by 3 block board of pinned requests, cut into one picture per block, its models and
its blockstate, plus the pictures its window uses. Run it from the repository's root: python3 tools/art/guild/make_quest_board.py"""
import json, os, random
from PIL import Image, ImageDraw

ROOT = "common/src/main/resources/assets/arcaneguilds/"
PX, WIDE, HIGH = 32, 5, 3                                   # pixels to a block, blocks to a board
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
    w, h = WIDE * PX, HIGH * PX
    r = random.Random(7)
    im = Image.new("RGB", (w, h), WOOD)
    im.paste(cork((w - 10, h - 23), 3), (5, 18))
    d = ImageDraw.Draw(im)
    for y in (0, 17, h - 5):                                                         # rails of the frame
        d.line((0, y, w, y), fill=WOOD_LIGHT if y else WOOD_DARK)
    for x in range(0, w, 4):
        d.point((x + r.randrange(4), r.choice((3, 6, 9, 12, 15, h - 3))), fill=WOOD_DARK)
    d.rectangle((0, 0, w - 1, h - 1), outline=WOOD_DARK)
    d.rectangle((4, 17, w - 5, h - 5), outline=WOOD_DARK)
    for x in (2, w - 4):                                                             # iron nails in the corners
        for y in (2, h - 4):
            d.rectangle((x, y, x + 1, y + 1), fill=(70, 66, 64))
    # the name plate, with letters of 3 by 5 at twice their size
    d.rectangle((49, 1, 110, 15), fill=(232, 190, 92), outline=WOOD_DARK)
    d.line((50, 2, 109, 2), fill=(250, 222, 142))
    font = {"Q": ("111", "101", "101", "101", "111"), "U": ("101", "101", "101", "101", "111"), "E": ("111", "100", "110", "100", "111"),
            "S": ("111", "100", "111", "001", "111"), "T": ("111", "010", "010", "010", "010")}
    x = 57
    for c in "QUESTS":
        for yy, row in enumerate(font[c]):
            for xx, on in enumerate(row):
                if on == "1":
                    d.rectangle((x + xx * 2, 3 + yy * 2, x + xx * 2 + 1, 4 + yy * 2), fill=INK)
        if c == "Q":
            d.rectangle((x + 3, 9, x + 4, 10), fill=INK)                             # its tail, so nobody reads a 9
            d.rectangle((x + 5, 13, x + 6, 13), fill=INK)
        x += 8
    # papers in uneven rows, some hanging over their neighbours; each is x, y, width, height and kind
    for note in ((8, 21, 20, 25, "poster"), (31, 20, 15, 19, "text"), (49, 22, 22, 16, "seal"), (74, 20, 19, 26, "poster"), (96, 21, 16, 17, "text"), (115, 20, 20, 25, "poster"),
                 (137, 22, 16, 18, "seal"), (30, 42, 18, 20, "seal"), (51, 41, 20, 26, "poster"), (9, 49, 18, 16, "text"), (75, 49, 16, 18, "text"), (95, 41, 18, 22, "seal"),
                 (116, 48, 17, 17, "text"), (135, 43, 18, 24, "poster"), (8, 68, 21, 21, "seal"), (32, 65, 16, 24, "poster"), (51, 70, 19, 18, "text"), (73, 70, 22, 19, "seal"),
                 (98, 66, 15, 23, "poster"), (116, 68, 17, 20, "text"), (136, 70, 16, 19, "text")):
        paper(d, r, *note)
    return im


def main():
    tex = ROOT + "textures/block/quest_board"
    os.makedirs(tex, exist_ok=True)
    os.makedirs(ROOT + "models/block/quest_board", exist_ok=True)
    im = board()
    for col in range(WIDE):
        for row in range(HIGH):                                                      # row 0 is the lowest
            top = (HIGH - 1 - row) * PX
            im.crop((col * PX, top, col * PX + PX, top + PX)).save(f"{tex}/c{col}_r{row}.png")
    back = Image.new("RGB", (PX, PX), WOOD)
    d = ImageDraw.Draw(back)
    for y in range(0, PX, 8):
        d.line((0, y, PX, y), fill=WOOD_DARK)
        d.line((0, y + 1, PX, y + 1), fill=WOOD_LIGHT)
    back.save(tex + "/wood.png")
    variants = {}
    turn = {"north": 0, "east": 90, "south": 180, "west": 270}
    for col in range(WIDE):
        for row in range(HIGH):
            face = {"texture": "#front", "uv": [0, 0, 16, 16]}
            wood = {"texture": "#wood"}
            # facing north the reader looks south, so the board's left is east
            elements = [{"from": [0, 0, 13], "to": [16, 16, 15.5],
                         "faces": {"north": face, "south": wood, "up": wood, "down": wood, "east": wood, "west": wood}}]
            if row == HIGH - 1:
                elements.append({"from": [0, 15, 11.5], "to": [16, 16, 13], "faces": {s: {"texture": "#front" if s == "north" else "#wood", "uv": [0, 0, 16, 1]} for s in ("north", "up", "down", "east", "west")}})
            elif row == 0:
                elements.append({"from": [0, 0, 12], "to": [16, 1.5, 13], "faces": {s: wood for s in ("north", "up", "down", "east", "west")}})
            if col in (0, WIDE - 1):
                x = (14.5, 16) if col == 0 else (0, 1.5)
                elements.append({"from": [x[0], 0, 12], "to": [x[1], 16, 13], "faces": {s: wood for s in ("north", "up", "down", "east", "west")}})
            json.dump({"parent": "minecraft:block/block", "textures": {"particle": "arcaneguilds:block/quest_board/wood", "wood": "arcaneguilds:block/quest_board/wood",
                                                                      "front": f"arcaneguilds:block/quest_board/c{col}_r{row}"}, "elements": elements},
                      open(f"{ROOT}models/block/quest_board/c{col}_r{row}.json", "w"), indent=1)
            for facing, y in turn.items():
                v = {"model": f"arcaneguilds:block/quest_board/c{col}_r{row}"}
                if y:
                    v["y"] = y
                variants[f"column={col},facing={facing},row={row}"] = v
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
