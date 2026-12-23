#!/usr/bin/env python3
"""Reads the surface of a saved map: for every block column within 1,350 of the middle, the top block's height (water counts) and the
height of the ground or sea bed. make_mainland.py draws on it. The map is the GitHub draft release fiore-hub-v15.

    python3 tools/art/quest_world/read_map.py <world folder>/region surface.npz
"""
import glob
import struct
import sys
import zlib
from multiprocessing import Pool

import numpy as np

HALF, NONE = 1350, -64
WATER = {f"minecraft:{n}" for n in "water seagrass tall_seagrass kelp kelp_plant bubble_column".split()}
AIR = {f"minecraft:{n}" for n in "air cave_air void_air".split()}
NUMBER = {1: ">b", 2: ">h", 3: ">i", 4: ">q", 5: ">f", 6: ">d"}
ARRAY = {7: (">i1", 1), 11: (">i4", 4), 12: (">u8", 8)}


def nbt(b):
    p = 3 + struct.unpack_from(">H", b, 1)[0]

    def text():
        nonlocal p
        n = struct.unpack_from(">H", b, p)[0]
        p += 2 + n
        return b[p - n:p].decode("utf8", "replace")

    def value(t):
        nonlocal p
        if t in NUMBER:
            v = struct.unpack_from(NUMBER[t], b, p)[0]
            p += struct.calcsize(NUMBER[t])
            return v
        if t == 8: return text()
        if t in ARRAY:
            n, (kind, size) = struct.unpack_from(">i", b, p)[0], ARRAY[t]
            p += 4 + n * size
            return np.frombuffer(b, kind, n, p - n * size)
        if t == 9:
            t, n = b[p], struct.unpack_from(">i", b, p + 1)[0]
            p += 5
            return [value(t) for _ in range(n)]
        out = {}
        while b[p]:
            t = b[p]
            p += 1
            k = text()
            out[k] = value(t)
        p += 1
        return out
    return value(10)


def unpack(a, bits):
    each = 64 // bits
    return ((a.astype(np.uint64)[:, None] >> (np.arange(each, dtype=np.uint64) * np.uint64(bits))) & np.uint64((1 << bits) - 1)).reshape(-1)[:4096].astype(int)


def region(path):
    h, out = open(path, "rb").read(), []
    rx, rz = map(int, path.split("/")[-1].split(".")[1:3])
    for i in range(1024):
        at, x, z = int.from_bytes(h[i * 4:i * 4 + 3], "big") * 4096, rx * 32 + (i & 31), rz * 32 + (i >> 5)
        if not at or max(abs(x), abs(z)) > HALF // 16 + 1: continue
        t = nbt(zlib.decompress(h[at + 5:at + 4 + struct.unpack_from(">i", h, at)[0]]))
        if t.get("Status") != "minecraft:full": continue
        top, bed = np.full(256, NONE), np.full(256, NONE)
        for s in sorted(t["sections"], key=lambda s: -s["Y"]):
            if s["Y"] < 1 or (bed > NONE).all(): break
            if "block_states" not in s: continue
            kind = np.array([0 if p["Name"] in AIR else 1 if p["Name"] in WATER else 2 for p in s["block_states"]["palette"]])
            if not kind.any(): continue
            k = kind[unpack(s["block_states"]["data"], max(4, (len(kind) - 1).bit_length()))] if len(kind) > 1 else np.full(4096, kind[0])
            k = k.reshape(16, 256)
            for out_, least in ((top, 1), (bed, 2)):
                hit = (k >= least).any(0) & (out_ == NONE)
                out_[hit] = s["Y"] * 16 + 15 - np.argmax(k[::-1] >= least, 0)[hit]
        out.append((x, z, top.reshape(16, 16), bed.reshape(16, 16)))
    return out


if __name__ == "__main__":
    top = np.full((HALF * 2, HALF * 2), NONE, np.int16)
    bed = top.copy()
    with Pool() as pool:
        for chunks in pool.imap_unordered(region, glob.glob(sys.argv[1] + "/r.*.mca")):
            for cx, cz, t, b in chunks:
                for z in range(16):
                    for x in range(16):
                        px, pz = cx * 16 + x + HALF, cz * 16 + z + HALF
                        if 0 <= px < HALF * 2 and 0 <= pz < HALF * 2: top[pz, px], bed[pz, px] = t[z, x], b[z, x]
    np.savez_compressed(sys.argv[2], top=top, bed=bed)
