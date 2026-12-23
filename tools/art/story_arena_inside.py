#!/usr/bin/env python3
"""
Renders eye-level INSIDE views of every story arena directly from its .nbt blocks (simple fast raycaster
using vanilla-inspired block colours + directional face shading + glowing emissive lighting) and composes
numbered contact sheets in docs/magic/media/story-show/arenas_sheet_*.png.
"""
from __future__ import annotations
import gzip
import json
import math
import struct
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
ARENA_DIR = ROOT / "common/src/main/resources/data/arcaneguilds/quest_arenas"
STRUCT_DIR = ROOT / "common/src/main/resources/data/arcaneguilds/structure/story"
OUT_DIR = ROOT / "docs/magic/media/story-show"

BLOCK_COLORS = {
    "snow_block": (238, 246, 255), "powder_snow": (244, 250, 255), "packed_ice": (132, 180, 240),
    "blue_ice": (108, 162, 248), "ice": (150, 198, 252), "stone": (128, 130, 132),
    "deepslate": (70, 72, 78), "deepslate_bricks": (62, 64, 72), "deepslate_tiles": (54, 56, 66),
    "polished_deepslate": (76, 78, 86), "cobbled_deepslate": (68, 70, 76), "stone_bricks": (126, 128, 126),
    "mossy_stone_bricks": (108, 126, 98), "cracked_stone_bricks": (112, 114, 112), "cobblestone": (118, 118, 118),
    "mossy_cobblestone": (98, 122, 88), "polished_andesite": (146, 148, 148), "andesite": (136, 138, 136),
    "polished_diorite": (198, 198, 200), "calcite": (222, 224, 218), "quartz_block": (234, 230, 222),
    "quartz_bricks": (226, 222, 214), "smooth_sandstone": (222, 204, 152), "sandstone": (214, 194, 140),
    "sand": (218, 204, 156), "bricks": (156, 96, 80), "terracotta": (154, 98, 74),
    "orange_terracotta": (196, 108, 48), "brown_terracotta": (98, 66, 46), "red_terracotta": (148, 62, 52),
    "purple_terracotta": (118, 74, 102), "cyan_terracotta": (86, 104, 108), "black_terracotta": (46, 38, 36),
    "oak_planks": (162, 130, 78), "spruce_planks": (112, 82, 48), "dark_oak_planks": (68, 48, 28),
    "birch_planks": (196, 180, 126), "jungle_planks": (162, 118, 82), "stripped_spruce_wood": (106, 80, 50),
    "oak_log": (108, 84, 52), "spruce_log": (74, 54, 34), "dark_oak_log": (60, 44, 26),
    "jungle_log": (86, 68, 36), "birch_log": (216, 212, 204), "oak_leaves": (74, 128, 48),
    "spruce_leaves": (52, 96, 60), "dark_oak_leaves": (56, 102, 40), "jungle_leaves": (66, 138, 44),
    "azalea_leaves": (92, 138, 62), "flowering_azalea_leaves": (122, 148, 92), "moss_block": (88, 126, 46),
    "grass_block": (98, 148, 64), "podzol": (112, 84, 52), "coarse_dirt": (124, 92, 66),
    "gravel": (132, 128, 126), "water": (56, 124, 214), "iron_block": (208, 212, 218),
    "iron_bars": (138, 144, 152), "copper_block": (188, 112, 82), "gold_block": (236, 198, 64),
    "obsidian": (38, 26, 56), "blackstone": (48, 42, 50), "polished_blackstone": (56, 50, 58),
    "polished_blackstone_bricks": (52, 46, 54), "basalt": (82, 82, 88), "smooth_basalt": (72, 72, 80),
    "black_concrete": (22, 24, 30), "white_concrete": (220, 224, 226), "purple_concrete": (114, 48, 168),
    "magenta_concrete": (192, 68, 186), "cyan_concrete": (38, 148, 168), "blue_concrete": (48, 68, 168),
    "light_blue_concrete": (64, 156, 212), "orange_concrete": (232, 116, 32),
    "red_wool": (176, 46, 44), "orange_wool": (228, 124, 38), "yellow_wool": (238, 208, 62),
    "purple_wool": (128, 56, 180), "blue_wool": (58, 76, 178), "light_blue_wool": (104, 178, 228),
    "cyan_wool": (36, 148, 156), "green_wool": (84, 134, 46), "white_wool": (236, 236, 236),
    "black_wool": (34, 34, 38), "pink_wool": (236, 144, 174), "magenta_wool": (188, 76, 184),
    "bookshelf": (132, 92, 56), "barrel": (122, 88, 52), "oak_fence": (150, 118, 70),
    "birch_fence": (188, 170, 118), "spruce_fence": (108, 78, 46), "stone_brick_wall": (124, 126, 126),
    "glowstone": (255, 228, 122), "sea_lantern": (174, 238, 236), "shroomlight": (252, 182, 92),
    "yellow_stained_glass": (244, 218, 96), "cyan_stained_glass": (86, 204, 218),
    "light_blue_stained_glass": (128, 198, 240), "blue_stained_glass": (72, 108, 218),
    "purple_stained_glass": (156, 78, 218), "magenta_stained_glass": (212, 98, 218),
    "orange_stained_glass": (236, 142, 62), "red_stained_glass": (212, 68, 68),
    "white_stained_glass": (228, 236, 244), "glass": (190, 224, 240),
}
EMISSIVE = {"glowstone", "sea_lantern", "shroomlight", "yellow_stained_glass", "cyan_stained_glass",
            "magenta_stained_glass", "purple_stained_glass", "orange_concrete", "magenta_concrete"}


def read_nbt_blocks(path: Path):
    data = gzip.decompress(path.read_bytes())
    pos = [0]

    def u8(): v = data[pos[0]]; pos[0] += 1; return v
    def i16(): v = struct.unpack_from(">h", data, pos[0])[0]; pos[0] += 2; return v
    def i32(): v = struct.unpack_from(">i", data, pos[0])[0]; pos[0] += 4; return v
    def i64(): v = struct.unpack_from(">q", data, pos[0])[0]; pos[0] += 8; return v
    def f32(): v = struct.unpack_from(">f", data, pos[0])[0]; pos[0] += 4; return v
    def f64(): v = struct.unpack_from(">d", data, pos[0])[0]; pos[0] += 8; return v
    def sstr(): n = struct.unpack_from(">H", data, pos[0])[0]; pos[0] += 2; s = data[pos[0]:pos[0]+n].decode("utf-8"); pos[0] += n; return s

    def read_payload(t):
        if t == 1: return struct.unpack_from(">b", data, pos[0])[0];
        if t == 2: return i16()
        if t == 3: return i32()
        if t == 4: return i64()
        if t == 5: return f32()
        if t == 6: return f64()
        if t == 7: n = i32(); pos[0] += n; return None
        if t == 8: return sstr()
        if t == 9:
            et = u8(); ln = i32()
            return [read_payload_fixed(et) for _ in range(ln)]
        if t == 10:
            d = {}
            while True:
                nt = u8()
                if nt == 0: break
                name = sstr()
                d[name] = read_payload_fixed(nt)
            return d
        if t == 11: n = i32(); pos[0] += 4 * n; return None
        if t == 12: n = i32(); pos[0] += 8 * n; return None
        return None

    def read_payload_fixed(t):
        if t == 1:
            v = struct.unpack_from(">b", data, pos[0])[0]; pos[0] += 1; return v
        return read_payload(t)

    assert u8() == 10
    _ = sstr()
    root = read_payload(10)
    palette = [p["Name"].split(":", 1)[-1] for p in root["palette"]]
    grid = {}
    for b in root["blocks"]:
        name = palette[b["state"]]
        if name != "air":
            x, y, z = b["pos"]
            grid[(x, y, z)] = name
    return root["size"], grid


def render_inside(arena_id: str, w: int = 240, h: int = 135) -> Image.Image:
    meta = json.loads((ARENA_DIR / f"{arena_id}.json").read_text(encoding="utf-8"))
    size, grid = read_nbt_blocks(STRUCT_DIR / f"{arena_id}.nbt")
    tod = meta.get("time_of_day", 6000)
    sky = (26, 30, 58) if tod >= 13000 else (142, 192, 238)

    ps = meta["player_spawn"]
    bs = meta["boss_spawn"]
    cx, cy, cz = ps[0] + 0.5, ps[1] + 2.6, ps[2] + 0.5
    tx, ty, tz = bs[0] + 0.5, bs[1] + 5.5, bs[2] + 0.5
    fx, fy, fz = tx - cx, ty - cy, tz - cz
    fl = math.sqrt(fx * fx + fy * fy + fz * fz)
    fx, fy, fz = fx / fl, fy / fl, fz / fl
    # Right vector = cross(fwd, world_up=(0,1,0)) = (-fz, 0, fx)
    rx, ry, rz = -fz, 0.0, fx
    rl = math.hypot(rx, rz) or 1.0
    rx, rz = rx / rl, rz / rl
    # Up vector = cross(right, fwd)
    ux, uy, uz = ry * fz - rz * fy, rz * fx - rx * fz, rx * fy - ry * fx

    img = Image.new("RGB", (w, h), sky)
    px = img.load()
    sx, sy, sz = size
    step = 0.55
    max_d = 68.0
    fov_x, fov_y = 0.92, 0.92 * (h / w)

    for py in range(h):
        ny = (0.5 - py / h) * 2.0 * fov_y
        for pxi in range(w):
            nx = (pxi / w - 0.5) * 2.0 * fov_x
            dx = fx + rx * nx + ux * ny
            dy = fy + ry * nx + uy * ny
            dz = fz + rz * nx + uz * ny
            dl = math.sqrt(dx * dx + dy * dy + dz * dz)
            dx, dy, dz = dx / dl, dy / dl, dz / dl

            hit = None
            t = 1.0
            last = (int(cx), int(cy), int(cz))
            while t < max_d:
                ix = int(cx + dx * t)
                iy = int(cy + dy * t)
                iz = int(cz + dz * t)
                if ix < 0 or iy < 0 or iz < 0 or ix >= sx or iy >= sy or iz >= sz:
                    break
                blk = grid.get((ix, iy, iz))
                if blk is not None:
                    hit = (blk, ix - last[0], iy - last[1], iz - last[2], t)
                    break
                last = (ix, iy, iz)
                t += step
            if hit is not None:
                blk, nx_, ny_, nz_, dist = hit
                base = BLOCK_COLORS.get(blk, (160, 120, 180))
                if blk in EMISSIVE:
                    shade = 1.08
                elif ny_ != 0:
                    shade = 0.96 if ny_ < 0 else 0.72
                elif nx_ != 0:
                    shade = 0.80
                else:
                    shade = 0.90
                fog = min(0.35, dist / 95.0)
                r = int(min(255, base[0] * shade * (1 - fog) + sky[0] * fog))
                g = int(min(255, base[1] * shade * (1 - fog) + sky[1] * fog))
                b = int(min(255, base[2] * shade * (1 - fog) + sky[2] * fog))
                px[pxi, py] = (r, g, b)
    return img


def main():
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    ids = sorted(p.stem for p in ARENA_DIR.glob("*.json"))
    per_sheet = 15  # 3 cols x 5 rows = 15 per sheet -> 3 numbered sheets for all 45!
    cols, rows = 3, 5
    tw, th = 240, 135
    pad, label_h = 8, 18
    for si in range(0, len(ids), per_sheet):
        chunk = ids[si:si + per_sheet]
        sheet_num = si // per_sheet + 1
        sw = cols * (tw + pad) + pad
        sh = rows * (th + label_h + pad) + pad + 26
        sheet = Image.new("RGB", (sw, sh), (24, 22, 28))
        draw = ImageDraw.Draw(sheet)
        draw.text((pad, 6), f"Story Arenas Inside Views — Sheet {sheet_num} ({si + 1}-{si + len(chunk)} of {len(ids)})", fill=(242, 224, 178))
        for idx, aid in enumerate(chunk):
            r, c = divmod(idx, cols)
            x0 = pad + c * (tw + pad)
            y0 = 26 + pad + r * (th + label_h + pad)
            tile = render_inside(aid, tw, th)
            sheet.paste(tile, (x0, y0))
            meta = json.loads((ARENA_DIR / f"{aid}.json").read_text(encoding="utf-8"))
            draw.text((x0 + 2, y0 + th + 3), f"{si + idx + 1}. {aid} ({meta['title']})", fill=(224, 224, 232))
        out = OUT_DIR / f"arenas_sheet_{sheet_num}.png"
        sheet.save(out)
        print(f"wrote {out} ({sw}x{sh})")


if __name__ == "__main__":
    main()
