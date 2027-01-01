#!/usr/bin/env python3
"""Stops item models from flickering.

When two boxes of a model have faces in exactly the same plane, the graphics card can't tell which is in front and the
two textures flicker through each other as the camera moves. This finds every such pair in a finished voxel model and
makes the smaller box a hair larger (LIFT model units a step, about a thousandth of a block), so that the detail always
lies on top of what it decorates.

`voxkit.export` runs it on every item model. The Java generators in tools/art/crates don't know it, so after one of them:

    python3 tools/art/settle.py            settles the folders in FOLDERS, in place
    python3 tools/art/settle.py --check    changes nothing, and fails if a model still has faces that flicker

Running it twice changes nothing.
"""
import json
import math
import sys
from pathlib import Path

import numpy as np

VOXEL = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/arcaneguilds/voxel"
#: What a player holds, wears, carries or opens. Spells and creatures are not items and stay as they are.
FOLDERS = ("held", "requip", "star_dress", "relic", "curse", "crate")
LIFT = .02
#: Planes nearer than this count as the same one.
SAME = .008
#: Overlaps smaller than this (square model units) can't be seen.
SPECK = .02


def turn(r):
    x, y, z = (math.radians(a) for a in r)
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    return (np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
            @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]]))


def faces(model):
    """Every face as (box, normal, corners), a box being its number in drawing order."""
    at, out, boxes = {}, [], []
    for b in model["bones"]:
        a, t = turn(b.get("r", (0, 0, 0))), np.array(b["o"], float)
        if "p" in b:
            pa, pt = at[b["p"]]
            a, t = pa @ a, pa @ t + pt
        at[b["n"]] = a, t
        for c in b.get("c", ()):
            lo = np.array(c[:3], float) - c[8]
            hi = np.array(c[:3], float) + c[3:6] + c[8]
            for axis in range(3):
                u, v = (i for i in range(3) if i != axis)
                if hi[u] - lo[u] < 1e-6 or hi[v] - lo[v] < 1e-6:
                    continue
                for sign, value in ((-1, lo[axis]), (1, hi[axis])):
                    n, pts = np.zeros(3), []
                    n[axis] = sign
                    for p, q in ((lo, lo), (hi, lo), (hi, hi), (lo, hi)):
                        corner = np.zeros(3)
                        corner[axis], corner[u], corner[v] = value, p[u], q[v]
                        pts.append(a @ corner + t)
                    out.append((len(boxes), a @ n, np.array(pts)))
            boxes.append(c)
    return boxes, out


def overlap(f, g):
    """How much of two faces in one plane lies on top of each other."""
    _, n, poly = f
    other = g[2]
    middle = other.mean(0)
    for i in range(4):
        p = other[i]
        out = np.cross(other[(i + 1) % 4] - p, n)
        out /= np.linalg.norm(out)
        if (middle - p) @ out > 0:
            out = -out
        cut = []
        for j in range(len(poly)):
            a, b = poly[j], poly[(j + 1) % len(poly)]
            da, db = (a - p) @ out, (b - p) @ out
            if da <= 0:
                cut.append(a)
            if (da < 0) != (db < 0) and abs(da - db) > 1e-12:
                cut.append(a + (b - a) * (da / (da - db)))
        poly = cut
        if len(poly) < 3:
            return 0
    return abs(sum(np.cross(poly[i] - poly[0], poly[i + 1] - poly[0]) @ n for i in range(1, len(poly) - 1))) / 2


def clashes(model):
    """Pairs of boxes (by number) with faces that flicker through each other."""
    boxes, fs = faces(model)
    found = set()
    if fs:
        normals = np.array([f[1] for f in fs])
        depth = np.array([f[1] @ f[2][0] for f in fs])
        for i, f in enumerate(fs):
            near = np.where((normals[i + 1:] @ f[1] > .99999) & (abs(depth[i + 1:] - depth[i]) < SAME))[0] + i + 1
            for k in near:
                pair = f[0], fs[k][0]
                if pair[0] != pair[1] and pair not in found and overlap(f, fs[k]) > SPECK:
                    found.add(pair)
    return boxes, found


def settle(model):
    """Lifts details off what they lie on, in place. Returns how many boxes moved; 0 means nothing flickered.

    Every box gets a level. A smaller box lies above the bigger ones it touches; boxes of one size, such as the pieces of a
    ring, only need a level their neighbours don't have, so a ring stays even all the way round.
    """
    boxes, found = clashes(model)
    rest = [c[8] for c in boxes]
    size = [round(c[3] * c[4] * c[5], 4) for c in boxes]
    touching, extra, level = {}, {}, {}
    for _ in range(40):
        if not found:
            return sum(1 for v in level.values() if v)
        for a, b in found:
            if b in touching.setdefault(a, set()):              # known, yet still in one plane: push the detail further
                top = max(a, b, key=lambda i: (-size[i], i))
                extra[top] = extra.get(top, 0) + 1
            touching[a].add(b)
            touching.setdefault(b, set()).add(a)
        level = {}
        for i in sorted(touching, key=lambda i: (-size[i], i)):
            under = [level[k] for k in touching[i] if size[k] > size[i]]
            beside = {level[k] for k in touching[i] if size[k] == size[i] and k in level}
            at = max(under, default=-1) + 1
            while at in beside:
                at += 1
            level[i] = at + extra.get(i, 0)
        for i, v in level.items():
            boxes[i][8] = round(rest[i] + v * LIFT, 3) if v else rest[i]
        found = clashes(model)[1]
    raise SystemExit("a model never settled")


def main():
    bad = 0
    for folder in FOLDERS:
        done = 0
        for path in sorted((VOXEL / folder).glob("*.json")):
            model = json.loads(path.read_text())
            if "--check" in sys.argv:
                if clashes(model)[1]:
                    print("flickers:", folder + "/" + path.stem)
                    bad += 1
            elif settle(model):
                path.write_text(json.dumps(model, separators=(",", ":")) + "\n")
                done += 1
        print(f"{folder}: {done} settled")
    sys.exit(1 if bad else 0)


if __name__ == "__main__":
    main()
