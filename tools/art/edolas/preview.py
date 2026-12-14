#!/usr/bin/env python3
"""A quick software preview of the meshkit models (make_mobs.py), so art can be checked without starting the game.

Renders each model with its texture from a few angles into one sheet. Rotations follow ModelPart (Z, then Y, then
X, about the part's pivot); mirrored boxes flip their texture like vanilla. Poses can be overridden per part path.

    python3 tools/art/edolas/preview.py [model ...]       -> build/edolas-preview/<model>.png
"""
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import make_mobs  # noqa: E402
from meshkit import pack  # noqa: E402

OUT = Path("build/edolas-preview")

# Rest poses the game's animation code sets (so the preview looks like the mob standing still).
POSES = {
    "legion": {("body", "wing_l"): (0, -1.25, 0.2), ("body", "wing_r"): (0, 1.25, -0.2),
               ("body", "back_l"): (0, -1.35, 0.15), ("body", "back_r"): (0, 1.35, -0.15)},
}


def rot(rx, ry, rz):
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    X = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    Y = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Z = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Z @ Y @ X


def quads(parts, tw, th, poses, hidden=()):
    out = []

    def visit(p, M, T, path):
        if path[-1] in hidden or path in hidden:
            return
        r = poses.get(path, p.rot)
        M2 = M @ rot(*r)
        T2 = T + M @ np.array(p.pivot, float)
        for b in p.boxes:
            x0, x1 = b.x, b.x + b.w
            if b.mirror:
                x0, x1 = x1, x0
            y0, y1, z0, z1 = b.y, b.y + b.h, b.z, b.z + b.d
            v = [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0),
                 (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)]
            v = [T2 + M2 @ np.array(p_, float) for p_ in v]
            u, vv = b.uv
            w, h, d = b.w, b.h, b.d
            U = [u, u + d, u + d + w, u + d + w + w, u + d + w + d, u + d + w + d + w]
            V = [vv, vv + d, vv + d + h]
            faces = [((5, 4, 0, 1), U[1], V[0], U[2], V[1]), ((2, 3, 7, 6), U[2], V[1], U[3], V[0]),  # down, up
                     ((0, 4, 7, 3), U[0], V[1], U[1], V[2]), ((1, 0, 3, 2), U[1], V[1], U[2], V[2]),  # west, north
                     ((5, 1, 2, 6), U[2], V[1], U[4], V[2]), ((4, 5, 6, 7), U[4], V[1], U[5], V[2])]  # east, south
            for idx, a0, b0, a1, b1 in faces:
                uvs = [(a1, b0), (a0, b0), (a0, b1), (a1, b1)]
                out.append(([v[i] for i in idx], [(uu / tw, vv_ / th) for uu, vv_ in uvs]))
        for k in p.kids:
            visit(k, M2, T2, path + (k.name,))

    for p in parts:
        visit(p, np.eye(3), np.zeros(3), (p.name,))
    return out


def render(qs, tex, yaw, pitch, size=420, scale=None):
    tex = np.asarray(tex.convert("RGBA")).astype(float)
    TH, TW = tex.shape[:2]
    R = rot(pitch, 0, 0) @ rot(0, yaw, 0)
    pts = [[R @ p for p in q] for q, _ in qs]
    allp = np.array([p for q in pts for p in q])
    lo, hi = allp.min(0), allp.max(0)
    scale = scale or (size * .9) / max(hi[0] - lo[0], hi[1] - lo[1])
    off = np.array([size / 2, size / 2]) - (lo[:2] + hi[:2]) / 2 * scale
    img = np.zeros((size, size, 4))
    img[..., :3] = (58, 64, 78)
    img[..., 3] = 255
    zb = np.full((size, size), np.inf)
    light = np.array([.4, -.8, -.45])
    light /= np.linalg.norm(light)
    for (q, uv), p in zip(qs, pts):
        p = np.array(p)
        n = np.cross(p[1] - p[0], p[2] - p[0])
        if np.linalg.norm(n) < 1e-9:
            continue
        n /= np.linalg.norm(n)
        lit = .62 + .38 * abs(float(n @ light))
        for tri in ((0, 1, 2), (0, 2, 3)):
            P_ = p[list(tri)]
            S = P_[:, :2] * scale + off
            T = np.array([uv[i] for i in tri])
            x0, y0 = np.floor(S.min(0)).astype(int)
            x1, y1 = np.ceil(S.max(0)).astype(int)
            x0, y0, x1, y1 = max(x0, 0), max(y0, 0), min(x1, size - 1), min(y1, size - 1)
            if x1 < x0 or y1 < y0:
                continue
            ys, xs = np.mgrid[y0:y1 + 1, x0:x1 + 1]
            px, py = xs + .5, ys + .5
            (ax, ay), (bx, by), (cx, cy) = S
            den = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy)
            if abs(den) < 1e-9:
                continue
            w0 = ((by - cy) * (px - cx) + (cx - bx) * (py - cy)) / den
            w1 = ((cy - ay) * (px - cx) + (ax - cx) * (py - cy)) / den
            w2 = 1 - w0 - w1
            m = (w0 >= -1e-6) & (w1 >= -1e-6) & (w2 >= -1e-6)
            if not m.any():
                continue
            z = w0 * P_[0, 2] + w1 * P_[1, 2] + w2 * P_[2, 2]
            u = w0 * T[0, 0] + w1 * T[1, 0] + w2 * T[2, 0]
            v = w0 * T[0, 1] + w1 * T[1, 1] + w2 * T[2, 1]
            tx = np.clip((u * TW).astype(int), 0, TW - 1)
            ty = np.clip((v * TH).astype(int), 0, TH - 1)
            c = tex[ty, tx]
            m &= c[..., 3] > 127
            m &= z < zb[ys, xs]
            zb[ys[m], xs[m]] = z[m]
            img[ys[m], xs[m], :3] = c[m][:, :3] * lit
    return Image.fromarray(img.astype(np.uint8))


MODEL_OF = {"captains": "army"}  # sheets drawn on another sheet's model


def sheet(name, textures, poses=None, views=((0.0, -0.25), (0.7, -0.3), (2.5, -0.3), (math.pi, -0.2))):
    model = MODEL_OF.get(name, name)
    make, humanoid, scale, _ = make_mobs.MODELS[model]
    parts = make()
    tw, th = pack(parts, reserve=(64, 32) if humanoid else None)
    rows = []
    for t in textures:
        qs = quads(parts, tw, th, poses or POSES.get(model, {}), make_mobs.HIDDEN.get(t, ()))
        tex = Image.open(make_mobs.ENTITY / f"{t}.png")
        rows.append([render(qs, tex, yaw, pitch) for yaw, pitch in views])
    W = 420
    out = Image.new("RGB", (W * len(views), W * len(rows)))
    for j, row in enumerate(rows):
        for i, im in enumerate(row):
            out.paste(im, (i * W, j * W))
    OUT.mkdir(parents=True, exist_ok=True)
    out.save(OUT / f"{name}.png")
    print("wrote", OUT / f"{name}.png")


VIEWS = {"ray": ((0.0, 0.5), (0.7, 0.6), (2.5, 0.6), (math.pi, -0.4))}

SHEETS = {
    "army": ["royal_soldier", "royal_lancer", "royal_rifleman", "fairy_hunter"],
    "captains": ["rose_captain", "conductor", "chief_of_staff", "panther_captain"],
    "husk": ["drained_husk"],
    "legion": ["legion", "legion_tamed", "legion_white"],
    "exceed": ["exceed_0", "exceed_1", "exceed_2"],
    "mite": ["lacrima_mite"],
    "ray": ["skyfin_ray"],
}

def vehicle_sheet(name):
    """Previews a vehicle from make_vehicles.py's MODELS table."""
    import make_vehicles as mv
    from meshkit import B as MB, P as MP
    model = mv.MODELS[name]
    spots, tw, th = mv.pack(model)
    parts = []
    for pname, pivot, bs in model:
        boxes = []
        for i, (x, y, z, w, h, d, c, dec) in enumerate(bs):
            boxes.append(MB(x, y, z, w, h, d, None, uv=spots[(pname, i)]))
        parts.append(MP(pname, pivot=pivot, boxes=boxes))
    qs = quads(parts, tw, th, {})
    tex = Image.open(mv.RES / f"textures/entity/vehicle/{name}.png")
    views = ((0.6, 0.35), (2.4, 0.3), (-0.9, 0.6), (math.pi / 2, 0.05))
    W = 600
    out = Image.new("RGB", (W * 2, W * 2))
    for i, (yaw, pitch) in enumerate(views):
        out.paste(render(qs, tex, yaw, pitch, size=W), ((i % 2) * W, (i // 2) * W))
    OUT.mkdir(parents=True, exist_ok=True)
    out.save(OUT / f"{name}.png")
    print("wrote", OUT / f"{name}.png")


if __name__ == "__main__":
    for name in sys.argv[1:] or SHEETS:
        if name in ("lacrima_cart", "magic_four_wheel", "river_skiff", "sky_skiff", "royal_airship"):
            vehicle_sheet(name)
            continue
        sheet(name, SHEETS[name], views=VIEWS.get(name, ((0.0, -0.25), (0.7, -0.3), (2.5, -0.3), (math.pi, -0.2))))
