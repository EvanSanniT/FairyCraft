#!/usr/bin/env python3
"""The 16 by 16 icons of the six boss materials and the crystal texture of upgraded armour.

    python3 tools/art/boss_materials.py [sheet.png]
"""
import pathlib
import sys

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/arcaneguilds/textures"
INK = "#1f1626"

ICONS = {
    "beast_hide": ({"#": INK, "d": "#6b4327", "m": "#96633a", "l": "#c08a55", "w": "#eadfc9", "s": "#bfae93"}, """
................
..##........##..
.#lm#......#ml#.
.#mmm######mmm#.
..#mmmllllmmm#..
...#mlwwwwlm#...
...#lwwwwwwl#...
..#mlwwsswwlm#..
..#mlwsswwwlm#..
..#mlwwwwwwlm#..
...#lwwwsswl#...
..#dmlwwwwlmd#..
.#dmmmllllmmmd#.
.#mm###mm###mm#.
..##...#d#..##..
........#.......
"""),
    "beast_heart": ({"#": INK, "d": "#7d1530", "m": "#c22a3f", "l": "#f0565a", "h": "#ffc2b0", "b": "#3d1230", "g": "#ffb648"}, """
.......##.......
......#bb#.##...
..###.#db##bb#..
.#mmm##dd#bd#...
#mlllm#mmmmd##..
#lhhlmmmlllmmd#.
#lhllmmlllllmd#.
#mllmmglllllmd#.
#mlmmgggllllmd#.
.#mmmmgglllmmd#.
.#dmmmgmllmmd#..
..#dmmmmmmmd#...
...#dmmmmmd#....
....#ddmmd#.....
.....##dd#......
.......##.......
"""),
    "spell_thread": ({"#": INK, "d": "#2c4aa8", "m": "#4f80e0", "l": "#93c4ff", "w": "#eaf7ff", "b": "#8a5a33", "c": "#c89058"}, """
................
...##########...
..#cccccccccc#..
...#bbbbbbbb#...
....#lwlmmd#....
....#mlwlmm#....
....#dmlwlm#....
....#mdmlwl####.
....#lmdmlw#wll#
....#wlmdml##.#l
....#lwlmdm#..#w
....#mlwlmd#.#l#
...#bbbbbbbb##..
..#cccccccccc#..
...##########...
................
"""),
    "spell_core": ({"#": INK, "d": "#35208a", "m": "#6b45d6", "l": "#a98bff", "w": "#f4eeff", "g": "#ffd76a"}, """
.......##.......
......#gg#......
....##gmmg##....
..##gdmmmmdg##..
.#gddmlllmmddg#.
.#gdmllwllmmdg#.
#gdmmlwwwllmmdg#
#gmmllwwwwllmmg#
#gmmllwwwllmmmg#
#gdmmllwllmmmdg#
.#gdmmlllmmmdg#.
.#gddmmmmmmddg#.
..##gdmmmmdg##..
....##gmmg##....
......#gg#......
.......##.......
"""),
    "magic_steel": ({"#": INK, "d": "#4d5a78", "m": "#7f90b4", "l": "#b9c8e4", "w": "#f3f8ff", "g": "#6fe0ff"}, """
................
................
.......#####....
.....##wwwll##..
...##wwlllllmm#.
..#wwlllgllmmd#.
.#wllllggglmmd#.
.#lwlllgglmmdd#.
.#mlwlllgmmddd#.
.#mmlwllmmddd#..
.#dmmlwmmdd##...
..#ddmmldd#.....
...##dmd##......
.....###........
................
................
"""),
    "steel_core": ({"#": INK, "d": "#3c465e", "m": "#66738f", "l": "#a9b8d6", "g": "#ff9d3c", "y": "#ffe28a", "w": "#fffbe6"}, """
......####......
...##.#ll#.##...
..#ll##mm##ll#..
..#lmmmmmmmml#..
...#mmddddmm#...
.##mmdggggdmm##.
#lmmdgyyyygdmml#
#lmmdgywwygdmml#
#mmmdgywwygdmmd#
#dmmdgyyyygdmmd#
.##mmdggggdmm##.
...#mmddddmm#...
..#dmmmmmmmmd#..
..#dd##mm##dd#..
...##.#dd#.##...
......####......
"""),
}


def icon(colors, art):
    img = Image.new("RGBA", (16, 16))
    rows = art.strip("\n").split("\n")
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                img.putpixel((x, y), tuple(int(colors[c][i:i + 2], 16) for i in (1, 3, 5)) + (255,))
    return img


def crystal():
    """Grey facets; the game tints them in the colour of the piece's power."""
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            v = 205 + (28 if (x + y) % 5 == 0 else 0) - (38 if (x - y) % 4 == 0 else 0) + (20 if x % 4 == 0 else 0)
            v = max(150, min(255, v))
            img.putpixel((x, y), (v, v, v, 255))
    return img


if __name__ == "__main__":
    sheet = Image.new("RGBA", (6 * 140, 140), "#8b8b8b")
    for i, (name, (colors, art)) in enumerate(ICONS.items()):
        img = icon(colors, art)
        img.save(ROOT / f"item/{name}.png")
        big = img.resize((128, 128), Image.NEAREST)
        sheet.paste(big, (i * 140 + 6, 6), big)
    crystal().save(ROOT / "entity/armour/upgrade_crystal.png")
    if len(sys.argv) > 1:
        sheet.save(sys.argv[1])
