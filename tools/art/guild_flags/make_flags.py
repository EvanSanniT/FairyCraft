"""Puts the eight original guild crests on the Fiore Living flags, and our own names on its menu, in a copy of its jar.

    python make_flags.py <fioreliving jar> <new jar> [version] [flags-only]

Add flags-only to leave the menu names as they are.

The flag ids stay the same (fairy_tail_flag_3 and so on), so flags already placed in a world stay where they are.
The names, crests, cloth, recipes and the banner each flag falls back to change. Our own drawings (Brad, Dec 26 2026).
"""
import copy
import json
import re
import struct
import sys
import zipfile

# old id: (new name, cloth, edge, crest colours, crest drawn 13 wide and 12 high)
FLAGS = {
'fairy_tail':('Ember Fox','black','orange',dict(o='orange_wool',w='white_wool',b='brown_wool'),"""
oo.........oo
owo.......owo
owwo.....owwo
ooooooooooooo
ooooooooooooo
oobboooooobbo
wwooooooooww.
.wwwooooowww.
..wwwoooww...
...wwwbww....
....wwww.....
.....ww......"""),
'lamia_scale':('Iron Stag','gray','light_gray',dict(w='white_wool',l='light_gray_wool',y='yellow_wool'),"""
w..w.....w..w
w..w.....w..w
ww.ww...ww.ww
.wwww...wwww.
...ww...ww...
....wwwww....
..llwwwwwll..
...lwywywl...
....wwwww....
.....www.....
.....www.....
.....yyy....."""),
'blue_pegasus':('Breakwater','blue','cyan',dict(w='white_wool',c='light_blue_wool',a='cyan_wool'),"""
....wwwww....
..wwwcccww...
.wwcccccaww..
.wccaa..aaw..
wwcca....ww..
wcca....ww...
wcca.........
wccaa........
wwccaaa...www
.wwcccaaaaaww
..wwwcccccww.
....wwwwww..."""),
'sabertooth':('Dawntower','purple','yellow',dict(y='yellow_wool',g='orange_wool',w='white_wool',p='light_gray_wool',k='black_wool'),"""
......y......
..y.......y..
...y.yyy.y...
....yyyyy....
y..yyyyyyy..y
...w.www.w...
...wwwwwww...
....pwwww....
....pwkww....
....pwwww....
....pwkww....
...ppwwwww..."""),
'mermaid_heel':('Lantern Moth','brown','yellow',dict(c='white_wool',y='yellow_wool',o='orange_wool',k='black_wool'),"""
...k.....k...
....k...k....
ccc..k.k..ccc
ccccc.k.ccccc
ccyyccoccyycc
cyooycocyooyc
ccyyccoccyycc
.ccccocoCccc.
..cccc.cccc..
.ccyc.o.cycc.
.ccc..o..ccc.
..c.......c.."""),
'raven_tail':('Thornwheel','white','green',dict(p='pink_wool',r='red_wool',l='green_wool',y='yellow_wool'),"""
l...lllll...l
.lll.....lll.
.l.........l.
.l..rrppr..l.
l..rrprrpr..l
l..rprprpr..l
l..rprrppr..l
l...rppprr..l
.l...rrrr..l.
.l..ll.l.l.l.
.lll..ll.lll.
l...lllll...l"""),
'quatro_cerberus':('Oakhammer','red','white',dict(w='white_wool',s='spruce_planks',l='lime_wool',g='light_gray_wool'),"""
..wwwwwwwww..
..wwwwwwwwww.
..ggggggggg..
......ss.....
..ll..ss..ll.
.llll.ss.llll
.llll.ss.llll
..lll.ss.lll.
...ll.ss.ll..
....llsslll..
......ss.....
......ss....."""),
'cait_shelter':('Frost Owl','light_blue','white',dict(w='white_wool',g='light_gray_wool',k='black_wool',o='orange_wool'),"""
.ww.......ww.
.wwwwwwwwwww.
.wggwwwwwggw.
.gkkgwwwgkkg.
.gkkgwowgkkg.
.wggwoooggww.
.wwwwwowwwww.
.wgwwgwwgwww.
.wwwgwwgwwgw.
..wgwwgwwgw..
...wwwwwww...
....oo.oo....""")}
# Food, drink and fish Brad renamed: the first 11 on Dec 27 2026, the last 16 on Dec 29. Everything else keeps its name.
MENU = {"Happy\u2019s Harbor Platter": "Fishmonger\u2019s Harbor Platter", "Galuna Moonlit Sushi": "Moonfall Sushi",
        "Ice Make Sorbet": "Frostforge Sorbet", "Ice-Make Berry Parfait": "Frostforge Berry Parfait",
        "Celestial Champagne": "Starlight Champagne", "Celestial Cheesecake": "Starlight Cheesecake",
        "Celestial Fruit Tart": "Starlight Fruit Tart", "Dark Guild Stout": "Outlaw Stout",
        "Magnolia Koi": "Rosehaven Koi", "Iron Dragon Sturgeon": "Ironwyrm Sturgeon", "Master Angler of Fiore": "Master Angler of Brightmarch",
        "Magnolia Strawberry Cake": "Rosehaven Strawberry Cake", "Magnolia Meat Pie": "Rosehaven Meat Pie",
        "Magnolia Lager": "Rosehaven Lager", "Magnolia Coffee": "Rosehaven Coffee",
        "Magnolia Honey Roast": "Rosehaven Honey Roast", "Tenrou Honey Bread": "Elderleaf Honey Bread",
        "Tenrou Reserve": "Elderleaf Reserve", "Tenrou Forest Stew": "Elderleaf Forest Stew",
        "Tenrou Leafcarp": "Elderleaf Carp", "Tenrou Crownfish": "Elderleaf Crownfish",
        "Galuna Moonperch": "Moonfall Perch", "Sabertooth Ribs": "Dawntower Ribs",
        "Blue Pegasus Wine": "Breakwater Wine", "Blue Pegasus Truffle Pasta": "Breakwater Truffle Pasta",
        "Grand Magic Games Feast": "Rosehaven Cup Feast", "Lacrima Glassfin": "Crystal Glassfin"}


def rects(g):
    """The drawing as few boxes as possible."""
    g=[list(r.lower().ljust(13,'.')) for r in g.strip('\n').split('\n')];o=[]
    for y in range(12):
        for x in range(13):
            c=g[y][x]
            if c=='.':continue
            w=1
            while x+w<13 and g[y][x+w]==c:w+=1
            h=1
            while y+h<12 and all(g[y+h][x+i]==c for i in range(w)):h+=1
            for j in range(h):
                for i in range(w):g[y+j][x+i]='.'
            o.append((x,y,w,h,c))
    return o

FRAME = 9  # the cloth, edges, pole and gold corners come first in the mod's own models
CREST = "assets/fioreliving/models/block/fairy_tail_flag_%d.json"


def model(jar, size, cloth, edge, colours, art):
    """The mod's own frame with new cloth and a new crest."""
    j = json.loads(jar.read(CREST % size))
    boxes = j["elements"][:FRAME]
    new = {"#red_wool": "#cloth", "#orange_wool": "#edge", "#gold_block": "#gold", "#dark_oak_planks": "#rod"}
    for e in boxes:
        for f in e["faces"].values():
            f["texture"] = new[f["texture"]]
    a, b = boxes[0]["from"], boxes[0]["to"]
    u = min((b[0] - a[0]) / 15.4, (b[1] - a[1]) / 14.5)
    mid, top, z, deep = (a[0] + b[0]) / 2, b[1] - 1.25 * u, (a[2] + b[2]) / 2, (b[2] - a[2]) / 2 + .11
    for x, y, w, h, c in rects(art):
        boxes.append({"from": [round(mid + (x - 6.5) * u, 3), round(top - (y + h) * u, 3), round(z - deep, 3)],
                      "to": [round(mid + (x - 6.5 + w) * u, 3), round(top - y * u, 3), round(z + deep, 3)],
                      "faces": {f: {"texture": "#c_" + c, "uv": [0, 0, min(16, w), min(16, h)]}
                                for f in ("north", "south", "east", "west", "up", "down")}})
    for e in boxes:
        assert min(e["from"]) >= -16 and max(e["to"]) <= 32, "Minecraft only allows boxes from -16 to 32"
    block = "minecraft:block/"
    j["textures"] = {"particle": block + "spruce_planks", "cloth": block + cloth + "_wool", "edge": block + edge + "_wool",
                     "gold": block + "gold_block", "rod": block + "dark_oak_planks",
                     **{"c_" + c: block + t for c, t in colours.items()}}
    j["elements"] = boxes
    return json.dumps(j, separators=(",", ":"))


def swap_text(data, swaps):
    """Swaps whole text constants in a class file. Each has its own length, so nothing else moves."""
    out, i, seen = bytearray(data[:10]), 10, set()
    count = struct.unpack(">H", data[8:10])[0]
    size = {3: 4, 4: 4, 5: 8, 6: 8, 7: 2, 8: 2, 9: 4, 10: 4, 11: 4, 12: 4, 15: 3, 16: 2, 17: 4, 18: 4, 19: 2, 20: 2}
    n = 1
    while n < count:
        tag = data[i]
        if tag == 1:
            length = struct.unpack(">H", data[i + 1:i + 3])[0]
            text = data[i + 3:i + 3 + length]
            if text in swaps:
                seen.add(text)
                text = swaps[text]
            out += b"\x01" + struct.pack(">H", len(text)) + text
            i += 3 + length
        else:
            out += data[i:i + 1 + size[tag]]
            i += 1 + size[tag]
            n += tag in (5, 6)
        n += 1
    assert seen == set(swaps), f"not found: {set(swaps) - seen}"
    return bytes(out + data[i:])


# The banner each guild used before, from Piece.setPlacedBy.
OLD_CLOTH = {"fairy_tail": "red", "lamia_scale": "green", "blue_pegasus": "light_blue", "sabertooth": "yellow",
             "mermaid_heel": "cyan", "raven_tail": "purple", "quatro_cerberus": "orange", "cait_shelter": "white"}


def main(source, target, version="1.2.1-flagtest", only=None):
    assert only in (None, "flags-only"), only
    with zipfile.ZipFile(source) as jar, zipfile.ZipFile(target, "w", zipfile.ZIP_DEFLATED) as new:
        for info in jar.infolist():
            path, data = info.filename, jar.read(info)
            flag = re.search(r"/(\w+)_flag_([35])\.json$", path)
            if flag and "/models/block/" in path:
                _, cloth, edge, colours, art = FLAGS[flag[1]]
                data = model(jar, int(flag[2]), cloth, edge, colours, art)
            elif flag and "/recipe/" in path:
                was = f"minecraft:{OLD_CLOTH[flag[1]]}_banner"
                text = data.decode()
                assert text.count(was) == 1, path
                data = text.replace(was, f"minecraft:{FLAGS[flag[1]][1]}_banner")
            elif path == "assets/fioreliving/lang/en_us.json":
                lang = json.loads(data)
                for guild, art in FLAGS.items():
                    for n in "35":
                        lang[f"block.fioreliving.{guild}_flag_{n}"] = f"{art[0]} Flag {n}\u00d7{n}"
                for old, name in ({} if only else MENU).items():
                    assert any(old in text for text in lang.values()), old
                    lang = {key: text.replace(old, name) for key, text in lang.items()}
                data = json.dumps(lang, ensure_ascii=False, separators=(",", ":"))
            elif path == "dev/fioreliving/Piece.class":
                data = swap_text(data, {f"{OLD_CLOTH[g]}_BANNER".upper().encode(): f"{a[1]}_BANNER".upper().encode()
                                        for g, a in FLAGS.items()})
            elif path == "META-INF/neoforge.mods.toml":
                data, n = re.subn(rb'(?m)^version="[^"]*"', b'version="' + version.encode() + b'"', data)
                assert n == 1
            new.writestr(copy.copy(info), data)


if __name__ == "__main__":
    main(*sys.argv[1:])
