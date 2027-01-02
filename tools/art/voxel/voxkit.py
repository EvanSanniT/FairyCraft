"""Small voxel model kit shared by the Celestial spirits, the Star Dresses and the Requip armours.

A model is a tree of bones holding boxes, in Minecraft's own model space: 16 units to a block, +y down, the front is
-z, a standing figure's feet are at y 24. Every box is painted at two texels per unit, so sizes go in half units.
`export` writes the geometry as JSON (read by VoxelModel.java) and the texture as PNG. All art is made here by code.
"""

from __future__ import annotations

import colorsys
import json
import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import settle

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / "common/src/main/resources/assets/arcaneguilds"
D = 2  # texels per model unit


def rgb(h) -> tuple[int, int, int]:
    if isinstance(h, tuple):
        return h[:3]
    h = h.lstrip("#")
    return int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16)


def shift(c, light: float) -> tuple[int, int, int]:
    """Lighter towards warm, darker towards violet: cel shading rather than plain grey."""
    r, g, b = (v / 255 for v in rgb(c))
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    if light >= 1:
        k = min(1, (light - 1) * 1.6)
        v2 = min(1, v * light + .03 * k)
        s2 = s * (1 - .35 * k)
        r, g, b = colorsys.hsv_to_rgb(h, s2, v2)
    else:
        k = 1 - light
        r, g, b = colorsys.hsv_to_rgb(h, min(1, s * (1 + .25 * k)), v * light)
        r, g, b = r * (1 - .10 * k), g * (1 - .16 * k), b * (1 - .10 * k) + .05 * k * light
    return tuple(int(max(0, min(1, x)) * 255) for x in (r, g, b))


class Mat:
    """A material: base colour, a pattern, and optional trims along a box's side edges."""

    def __init__(self, base, pattern="cloth", trim=None, top=None, accent=None, trim_px=1):
        self.base, self.pattern = rgb(base), pattern
        self.trim = rgb(trim) if trim else None       # bottom edge of the side faces
        self.top = rgb(top) if top else None          # top edge of the side faces
        self.accent = rgb(accent) if accent else None
        self.trim_px = trim_px

    def pixel(self, face, x, y, w, h, rnd):
        side = face not in ("top", "bottom")
        t = y / max(1, h - 1)
        light = 1.06 - .20 * t if side else (1.10 if face == "top" else .72)
        p = self.pattern
        n = rnd.random()
        if p == "cloth":
            light += (n - .5) * .05
            if side and (x * 3 + (y // 5)) % 7 == 0:
                light -= .07
        elif p == "hair":
            k = (x * 7 + (y // 4) * 3) % 5
            light += (-.09 if k == 0 else .07 if k == 2 else 0) + (n - .5) * .03
            if side and 2 <= y <= 3 and h > 8:
                light += .12
        elif p == "fur":
            light += (n - .5) * .07 - (.07 if (x * 2 + (y // 3) * 3) % 7 == 0 and y % 3 != 2 else 0)
        elif p == "wool":                                 # small curls, each lit from above
            r = y // 3
            kx, ky = (x + (r % 2) * 2) % 4, y % 3
            light = 1.06 - .07 * t + (.05 if ky == 0 and kx in (1, 2) else -.08 if ky == 2 and kx in (1, 2) else -.05 if kx == 3 else 0)
        elif p == "bandage":
            light = 1.04 - .08 * t - (.16 if y % 3 == 2 else 0)
        elif p == "metal":
            band = abs((x + y * .5) / max(4, w) % 1 - .3)
            light += .26 if band < .08 else 0
            if x in (0, w - 1) or y in (0, h - 1):
                light -= .30
            elif x == 1 or y == 1:
                light += .14
        elif p == "gold":
            light += .22 if (x + y) % 6 == 0 else 0
            if x in (0, w - 1) or y in (0, h - 1):
                light -= .20
        elif p == "scale":
            row = y // 2
            k = (x + (row % 2) * 2) % 4
            light += .07 if k == 1 and y % 2 == 0 else (-.12 if k == 3 or y % 2 == 1 and k in (0, 2) else 0)
        elif p == "wood":
            light += (-.14 if x % 4 == 3 else 0) + (n - .5) * .08
        elif p == "skin":
            light = 1.02 - .08 * t if side else (1.03 if face == "top" else .84)
        elif p == "feather":
            k = (x + (y // 3 % 2) * 2) % 4                 # overlapping rounded tips
            light += -.12 if (y % 3 == 2 and k in (1, 2)) or (y % 3 == 1 and k == 3) else (.06 if y % 3 == 0 and k == 1 else 0)
        elif p == "stone":
            light += (n - .5) * .16 - (.10 if (x + y * 3) % 11 == 0 else 0)
        elif p == "ice":                                  # clear ice: bright rims, two slanting gleams, a deep heart
            k = (x + y) % max(9, int((w + h) * .55))
            light = 1.10 - .22 * t + (.26 if k in (0, 1) else .14 if k == 3 else 0) + (n - .5) * .03
            if x in (0, w - 1) or y in (0, h - 1):
                light += .20
            elif w > 8 and h > 8 and .3 < x / w < .7 and .3 < y / h < .75:
                light -= .13
        elif p == "rock":                                 # layered rock: bands, cracks and grit
            band = (y + int(2 * math.sin(x * .55))) // 4
            light = 1.06 - .16 * t + (.07 if band % 2 else -.05) + (n - .5) * .12
            if (y + int(2 * math.sin(x * .55))) % 4 == 0:
                light -= .13
            if (x * 5 + y * 3) % 23 == 0:
                light -= .16
        elif p == "water":                                # running water: bright crests over a deep body
            c = math.sin(x * .8 + y * .45) + math.sin(y * .9 - x * .3)
            light = 1.04 - .12 * t + (.30 if c > 1.35 else .12 if c > .7 else -.12 if c < -1.1 else 0)
        elif p == "bolt":                                 # charged skin: veins of light
            c = (x * 3 + int(3 * math.sin(y * .7)) + y) % 11
            light = .92 + (.45 if c == 0 else .2 if c in (1, 10) else 0) + (n - .5) * .05
        elif p == "gust":                                 # wound air: long pale streaks
            c = (y * 2 + int(2 * math.sin(x * .5))) % 9
            light = .96 + (.24 if c in (0, 1) else -.12 if c == 5 else 0)
        elif p == "leather":
            light += (n - .5) * .10
            if x in (0, w - 1):
                light -= .12
        elif p == "glow":
            light = 1.0 + (.12 if (x + y) % 3 == 0 else 0)
        elif p == "gem":
            light += .3 if x + y < (w + h) * .35 else (-.2 if x + y > (w + h) * .7 else 0)
        c = self.base
        if side and self.trim and y >= h - self.trim_px:
            c, light = self.trim, 1.0 - (.12 if y == h - 1 else 0)
        elif side and self.top and y < self.trim_px:
            c, light = self.top, 1.08
        return (*shift(c, max(.3, light)), 255)


class Box:
    def __init__(self, x, y, z, w, h, d, mat, grow=0.0, decals=(), fn=None, mirror=False, key=None):
        self.o, self.s, self.mat, self.grow = (x, y, z), (w, h, d), mat, grow
        self.decals, self.fn, self.mirror, self.key = decals, fn, mirror, key
        self.uv = (0, 0)


class Bone:
    def __init__(self, name, parent, pivot, rot):
        self.name, self.parent, self.pivot, self.rot, self.boxes = name, parent, pivot, rot, []


class Model:
    def __init__(self, name):
        self.name, self.bones, self.n = name, {}, 0
        self.glow = set()        # bones drawn at full brightness
        self.scale, self.hover = 1.0, 0.0

    def bone(self, name, pivot=(0, 0, 0), rot=(0, 0, 0), parent=None, glow=False):
        """rot in degrees about x, y, z, applied like a ModelPart (z, then y, then x)."""
        b = Bone(name, parent, pivot, rot)
        self.bones[name] = b
        if glow:
            self.glow.add(name)
        return b

    def box(self, bone, x, y, z, w, h, d, mat, grow=0.0, decals=(), fn=None, rot=None, pivot=None, key=None, glow=False):
        """A box on a bone. With `rot` it gets a bone of its own (pivot in the parent's space, box relative to it)."""
        if rot is not None or glow:
            self.n += 1
            name = f"{bone}_{self.n}"
            self.bone(name, pivot or (0, 0, 0), rot or (0, 0, 0), bone, glow)
            bone = name
        b = Box(x, y, z, w, h, d, mat, grow, decals, fn, key=key)
        self.bones[bone].boxes.append(b)
        return b

    # ------------------------------------------------------------ texture

    def _regions(self, b):
        w, h, d = (int(round(v * D)) for v in b.s)
        u, v = (int(round(k * D)) for k in b.uv)
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
                "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

    def _cut(self, b):
        return any((self.img[y:y + h, x:x + w, 3] == 0).any() for x, y, w, h in self._regions(b).values() if w and h)

    def pack(self, calm=False):
        """Lays out and paints the texture. `calm` takes most of the grain out, so an item's surfaces look smooth and flat."""
        boxes, seen = [], {}
        for bone in self.bones.values():
            for b in bone.boxes:
                if b.key is not None and b.key in seen:
                    continue
                if b.key is not None:
                    seen[b.key] = b
                boxes.append(b)
        boxes.sort(key=lambda b: -(b.s[1] + b.s[2]))
        for size in (64, 128, 256, 512):
            x = y = row = 0
            ok = True
            for b in boxes:
                w = math.ceil(2 * (b.s[0] + b.s[2]))
                h = math.ceil(b.s[1] + b.s[2])
                if x + w > size:
                    x, y, row = 0, y + row, 0
                if y + h > size or w > size:
                    ok = False
                    break
                b.uv = (x, y)
                x += w
                row = max(row, h)
            if ok:
                break
        assert ok, self.name
        for bone in self.bones.values():
            for b in bone.boxes:
                if b.key is not None:
                    b.uv = seen[b.key].uv
        self.size = size
        img = np.zeros((size * D, size * D, 4), np.uint8)
        for i, b in enumerate(boxes):
            rnd = random.Random(f"{self.name}{i}")
            if calm:
                rnd.random = lambda grain=rnd.random: .5 + (grain() - .5) * .3
            for face, (fx, fy, fw, fh) in self._regions(b).items():
                for py in range(fh):
                    for px in range(fw):
                        c = b.mat.pixel(face, px, py, fw, fh, rnd)
                        if b.fn:
                            c2 = b.fn(face, px, py, fw, fh, c)
                            c = c2 if c2 is None or len(c2) == 4 else (*c2, 255)
                        img[fy + py, fx + px] = c if c is not None else (0, 0, 0, 0)
                for face2, dx, dy, art, pal in b.decals:
                    if face2 != face:
                        continue
                    for ry, line in enumerate(art):
                        for rx, ch in enumerate(line):
                            if ch in pal and 0 <= dx + rx < fw and 0 <= dy + ry < fh:
                                v = pal[ch]
                                img[fy + dy + ry, fx + dx + rx] = (*rgb(v), 255) if v is not None else (0, 0, 0, 0)
        self.img = img
        return self

    def export(self, folder):
        self.pack(calm=folder in settle.FOLDERS)
        geo = ASSETS / "voxel" / folder
        tex = ASSETS / "textures/entity/voxel" / folder
        geo.mkdir(parents=True, exist_ok=True)
        tex.mkdir(parents=True, exist_ok=True)
        f = lambda v: int(v) if float(v).is_integer() else round(float(v), 3)
        bones = []
        for b in self.bones.values():
            e = {"n": b.name, "o": [f(v) for v in b.pivot]}
            if b.parent:
                e["p"] = b.parent
            if any(b.rot):
                e["r"] = [f(v) for v in b.rot]
            if b.name in self.glow:
                e["g"] = 1
            if b.boxes:
                # A tenth number marks a box with see-through pixels: the game must not draw an ink line round its box shape.
                e["c"] = [[f(v) for v in (*x.o, *x.s, *x.uv, x.grow)] + ([1] if self._cut(x) else []) for x in b.boxes]
            bones.append(e)
        out = {"size": self.size, "scale": self.scale, "hover": self.hover, "bones": bones}
        if getattr(self, "flags", None):
            out["flags"] = self.flags
        if folder in settle.FOLDERS:
            settle.settle(out)
        (geo / f"{self.name}.json").write_text(json.dumps(out, separators=(",", ":")) + "\n")
        Image.fromarray(self.img).save(tex / f"{self.name}.png")

    # ------------------------------------------------------------ preview

    def quads(self, pose=None):
        """Every textured face as (4 corners, uv rect, normal shade, glow)."""
        pose = pose or {}
        mats = {}
        for b in self.bones.values():
            r = [a + p for a, p in zip(b.rot, (pose.get(b.name) or (0, 0, 0)))]
            m = np.eye(4)
            m[:3, :3] = rot(*r)
            m[:3, 3] = b.pivot
            mats[b.name] = mats[b.parent] @ m if b.parent else m
        for bone in self.bones.values():
            m = mats[bone.name]
            if "atk_" in bone.name and not pose.get("attack"):    # parts that only show while striking
                continue
            for b in bone.boxes:
                x0, y0, z0 = (o - b.grow for o in b.o)
                x1, y1, z1 = (o + s + b.grow for o, s in zip(b.o, b.s))
                reg = self._regions(b)
                # corners in order: uv (0,0) (1,0) (1,1) (0,1)
                fs = {"front": [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)],
                      "back": [(x1, y0, z1), (x0, y0, z1), (x0, y1, z1), (x1, y1, z1)],
                      "right": [(x0, y0, z1), (x0, y0, z0), (x0, y1, z0), (x0, y1, z1)],
                      "left": [(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)],
                      "top": [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)],
                      "bottom": [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)]}
                for name, pts in fs.items():
                    if min(reg[name][2:]) == 0:
                        continue
                    p = (np.c_[np.array(pts, float), np.ones(4)] @ m.T)[:, :3]
                    yield p, reg[name], bone.name in self.glow


def rot(x, y, z):
    x, y, z = (math.radians(v) for v in (x, y, z))
    rx = np.array([[1, 0, 0], [0, math.cos(x), -math.sin(x)], [0, math.sin(x), math.cos(x)]])
    ry = np.array([[math.cos(y), 0, math.sin(y)], [0, 1, 0], [-math.sin(y), 0, math.cos(y)]])
    rz = np.array([[math.cos(z), -math.sin(z), 0], [math.sin(z), math.cos(z), 0], [0, 0, 1]])
    return rz @ ry @ rx


def render(models, yaw=25, pitch=8, px=6, w=300, h=420, floor=24, bg=(120, 150, 185), poses=None):
    """Draws models on top of each other (one figure) into an RGB array."""
    img = np.zeros((h, w, 3), float) + np.array(bg)
    zb = np.full((h, w), 1e9)
    cam = rot(-pitch, 0, 0) @ rot(0, yaw, 0)
    light = np.array([-.35, -.8, -.5])
    light /= np.linalg.norm(light)
    for mi, m in enumerate(models):
        if not hasattr(m, "img"):
            m.pack()
        s = m.scale
        for p, (u, v, tw, th), glow in m.quads((poses or {}).get(mi)):
            p = p.copy()
            p[:, 1] -= floor
            q = (p * s) @ cam.T
            n = np.cross(q[1] - q[0], q[3] - q[0])
            ln = np.linalg.norm(n)
            if ln < 1e-9:
                continue
            nw = np.cross(p[1] - p[0], p[3] - p[0])
            nw /= np.linalg.norm(nw)
            sh = 1.0 if glow else .66 + .34 * abs(float(nw @ light)) + (.06 if nw[1] < -.5 else 0)
            sx, sy, sz = w / 2 + q[:, 0] * px, h - 40 + q[:, 1] * px, q[:, 2]
            ax, ay, bx, by = sx[1] - sx[0], sy[1] - sy[0], sx[3] - sx[0], sy[3] - sy[0]
            det = ax * by - ay * bx
            if abs(det) < 1e-6:
                continue
            x0, x1 = max(0, int(sx.min())), min(w - 1, int(sx.max()) + 1)
            y0, y1 = max(0, int(sy.min())), min(h - 1, int(sy.max()) + 1)
            if x1 < x0 or y1 < y0:
                continue
            gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + .5, np.arange(y0, y1 + 1) + .5)
            dx, dy = gx - sx[0], gy - sy[0]
            a = (dx * by - dy * bx) / det
            b = (ax * dy - ay * dx) / det
            ins = (a >= 0) & (a < 1) & (b >= 0) & (b < 1)
            if not ins.any():
                continue
            z = sz[0] + a * (sz[1] - sz[0]) + b * (sz[3] - sz[0])
            tx = np.clip((u + a * tw).astype(int), 0, m.img.shape[1] - 1)
            ty = np.clip((v + b * th).astype(int), 0, m.img.shape[0] - 1)
            t = m.img[ty, tx]
            sub = zb[y0:y1 + 1, x0:x1 + 1]
            ok = ins & (z < sub) & (t[..., 3] > 25)
            sub[ok] = z[ok]
            img[y0:y1 + 1, x0:x1 + 1][ok] = np.clip(t[ok][:, :3] * sh, 0, 255)
    return img.astype(np.uint8)


def sheet(cells, cols, path, label=True):
    from PIL import ImageDraw
    h, w = cells[0][1].shape[:2]
    rows = math.ceil(len(cells) / cols)
    out = Image.new("RGB", (cols * w, rows * h))
    dr = ImageDraw.Draw(out)
    for i, (name, im) in enumerate(cells):
        out.paste(Image.fromarray(im), (i % cols * w, i // cols * h))
        if label:
            dr.text((i % cols * w + 8, i // cols * h + 6), name, fill="white")
    out.save(path, quality=90)
