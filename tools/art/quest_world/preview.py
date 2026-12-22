"""Draws a Site as a shaded isometric picture (average vanilla texture colours), to check builds without the game."""
import colorsys
import glob
import os
import zipfile
from pathlib import Path

import numpy as np
from PIL import Image

_col = {}
_zip = None


def _textures():
    global _zip
    if _zip is None:
        jars = [j for j in glob.glob(os.path.expanduser("~/.gradle/caches/**/*.jar"), recursive=True) if "client" in j or "minecraft" in j.lower()]
        for j in sorted(jars, key=os.path.getsize, reverse=True):
            try: z = zipfile.ZipFile(j)
            except Exception: continue
            if "assets/minecraft/textures/block/stone.png" in z.namelist(): _zip = z; break
    return _zip


def colour(block):
    name = block.split("[")[0].replace("minecraft:", "")
    if name in _col: return _col[name]
    z = _textures()
    tries = [name + "_top", name, name + "_side", name + "_front"]
    base = name
    for cut in ("_stairs", "_slab", "_wall", "_fence", "_pane", "_wood", "_carpet"):
        if name.endswith(cut):
            b = name[:-len(cut)]
            tries += [b, b + "s", b + "_planks", b + "_log", b + "_wool", b + "_block", b + "_block_top"]
    tries += {"snow_block": ["snow"], "smooth_quartz": ["quartz_block_bottom"], "quartz_block": ["quartz_block_side"], "smooth_sandstone": ["sandstone_top"], "magma_block": ["magma"], "campfire": ["campfire_fire"], "water": ["water_still"]}.get(name, [])
    c = (150, 150, 150)
    for t in tries:
        p = f"assets/minecraft/textures/block/{t}.png"
        if z and p in z.namelist():
            a = np.asarray(Image.open(z.open(p)).convert("RGBA")).reshape(-1, 4).astype(float)
            a = a[a[:, 3] > 40]
            if len(a): c = tuple(a[:, :3].mean(0)); break
    if "leaves" in name and "cherry" not in name or name in ("grass_block", "short_grass", "fern", "vine"): c = (c[0] * .45, c[1] * .72, c[2] * .3)
    if name == "water": c = (55, 105, 215)
    _col[name] = c
    return c


def draw(s, path, sea=True, scale=4):
    """View from the south-east... looking north-west, sea drawn at y 0."""
    a = s.a.copy()
    pal = np.array([colour(p) if p else (0, 0, 0) for p in s.pal] + [(60, 110, 220)], float)
    water = len(s.pal)
    vis = (a > 1)
    k = -s.y0
    if sea: a = np.where((np.arange(a.shape[0])[:, None, None] == k) & (a == 0), water, a); vis = a > 1
    vis[:k] = False
    vis &= ~np.array([p.split('[')[0].replace('minecraft:', '') in ('short_grass', 'tall_grass', 'fern', 'seagrass') for p in s.pal] + [False])[a]
    zz, xx = np.where((a[k + 1:] > 1).any(0))                              # crop to the build
    lo, hi = (max(0, zz.min() - 8), max(0, xx.min() - 8)), (zz.max() + 9, xx.max() + 9)
    top = np.where((a > 1).any((1, 2)))[0].max() + 3
    a, vis = a[:top, lo[0]:hi[0], lo[1]:hi[1]], vis[:top, lo[0]:hi[0], lo[1]:hi[1]]
    ny, nz, nx = a.shape
    W, H = (nx + nz) * scale + 20, (nx + nz) * scale // 2 + (ny - k) * scale + 20
    img = np.zeros((H, W, 3), np.uint8); img[:] = (178, 208, 240)
    up = np.zeros_like(vis); up[:-1] = vis[1:]
    so = np.zeros_like(vis); so[:, :-1] = vis[:, 1:]
    ea = np.zeros_like(vis); ea[:, :, :-1] = vis[:, :, 1:]
    show = vis & ~(up & so & ea)
    ys, zs, xs = np.where(show)
    order = np.argsort(xs + zs + ys, kind="stable")
    h2 = scale // 2 + scale % 2
    for i in order:
        y, z, x = ys[i], zs[i], xs[i]
        c = pal[a[y, z, x]]
        px = (x - z + nz) * scale + 10
        py = (x + z) * scale // 2 + (ny - 1 - y) * scale + 10
        if not up[y, z, x]: img[py:py + scale, px - scale + 1:px + scale] = np.minimum(255, c * 1.08)
        if not so[y, z, x]: img[py + h2:py + h2 + scale, px - scale:px] = c * .8
        if not ea[y, z, x]: img[py + h2:py + h2 + scale, px:px + scale] = c * .62
    path = Path(path); path.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(img).save(path)
