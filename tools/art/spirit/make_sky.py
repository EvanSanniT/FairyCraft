#!/usr/bin/env python3
"""Paint the Celestial Spirit World's sky textures (plan step S1.2b). Original art, made by code.

  assets/arcaneguilds/textures/environment/spirit_sky_nebula.png   1024 x 512, equirectangular: a violet, blue and
                                                                   rose nebula band with dark dust lanes, over a
                                                                   dust of faint background stars
  assets/arcaneguilds/textures/environment/spirit_star.png         64 x 64: one star sprite, a soft glow with
                                                                   four fine rays

Both are drawn additively, so their light is premultiplied in RGB on a black, fully opaque background
(vanilla's textured shader drops pixels under 10% alpha).

Mapping (must match SpiritSky.java): u = azimuth / 360 (0 at +x, turning toward +z), v = (90 - elevation) / 180.

Run from the repository root:
    python3 tools/art/spirit/make_sky.py
"""
import math
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path("common/src/main/resources/assets/arcaneguilds/textures/environment")
W, H = 1024, 512
BAND_NORMAL = np.array([0.0, math.cos(math.radians(28)), math.sin(math.radians(28))])   # the band's plane, tilted


def hash3(ix, iy, iz, seed):
    h = (ix * 73856093) ^ (iy * 19349663) ^ (iz * 83492791) ^ (seed * 2654435761)
    h = (h ^ (h >> 13)) * 1274126177
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def noise3(p, freq, seed):
    """Smooth value noise on 3D points (N x 3), 0..1."""
    q = p * freq
    i = np.floor(q).astype(np.int64)
    f = q - i
    f = f * f * (3 - 2 * f)
    out = np.zeros(len(p))
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (f[:, 0] if dx else 1 - f[:, 0]) * (f[:, 1] if dy else 1 - f[:, 1]) * (f[:, 2] if dz else 1 - f[:, 2])
                out += w * hash3(i[:, 0] + dx, i[:, 1] + dy, i[:, 2] + dz, seed)
    return out


def fbm(p, freq, seed, octaves=5):
    total, amp, norm = np.zeros(len(p)), 1.0, 0.0
    for o in range(octaves):
        total += amp * noise3(p, freq * 2 ** o, seed + o)
        norm += amp
        amp *= .5
    return total / norm


def directions():
    u = (np.arange(W) + .5) / W
    v = (np.arange(H) + .5) / H
    uu, vv = np.meshgrid(u, v)
    az = uu * 2 * math.pi
    el = (0.5 - vv) * math.pi
    d = np.stack([np.cos(el) * np.cos(az), np.sin(el), np.cos(el) * np.sin(az)], axis=-1)
    return d.reshape(-1, 3), el.reshape(-1)


def nebula():
    d, el = directions()
    across = d @ BAND_NORMAL                             # distance from the band's plane, -1..1
    warp = (fbm(d, 2.0, 11, 4) - .5) * .35
    band = np.exp(-((across + warp) / .26) ** 2)
    cloud = fbm(d, 3.0, 21)
    detail = fbm(d, 9.0, 31, 4)
    glow = band * np.clip((cloud - .32) * 2.2, 0, 1) ** 1.4
    glow *= .65 + .7 * detail
    lanes = np.clip((fbm(d, 6.0, 41, 4) - .45) * 4, 0, 1) * np.exp(-((across + warp * .6) / .12) ** 2)
    glow *= 1 - .75 * lanes
    halo = band * .10                                    # a faint wash along the whole band
    # colour: violet at the heart, blue and rose drifting through it
    mix = fbm(d, 2.2, 51, 3)
    violet = np.array([.50, .26, .95])
    blue = np.array([.20, .42, 1.0])
    rose = np.array([1.0, .38, .66])
    c = violet[None, :] * (1 - np.abs(mix - .5)[:, None] * 2) + \
        np.where((mix > .5)[:, None], rose[None, :], blue[None, :]) * (np.abs(mix - .5)[:, None] * 2)
    rgb = c * (glow * .9 + halo)[:, None]
    rgb += np.array([1.0, .85, .95])[None, :] * (np.clip(glow - .55, 0, 1) ** 2 * .9)[:, None]   # bright knots
    # a faint dust of background stars, thicker along the band
    rng = np.random.default_rng(7)
    img = (np.clip(rgb, 0, 1) * 255).reshape(H, W, 3)
    n = 9000
    vecs = rng.normal(size=(n, 3))
    vecs /= np.linalg.norm(vecs, axis=1)[:, None]
    near = np.exp(-((vecs @ BAND_NORMAL) / .35) ** 2)
    keep = rng.random(n) < .35 + .65 * near
    for p, k in zip(vecs[keep], rng.random(keep.sum())):
        e = math.asin(max(-1, min(1, p[1])))
        a = math.atan2(p[2], p[0]) % (2 * math.pi)
        x, y = int(a / (2 * math.pi) * W) % W, int((.5 - e / math.pi) * H)
        if 0 <= y < H:
            b = 40 + 110 * k ** 3
            tint = [(1, .9, .8), (.8, .9, 1), (1, 1, 1)][int(k * 2.99)]
            stretch = max(1, int(round(1 / max(math.cos(e), .05))))   # equirect: wider near the poles
            for sx in range(stretch):
                for ch in range(3):
                    img[y, (x + sx) % W, ch] = min(255, img[y, (x + sx) % W, ch] + b * tint[ch])
    return Image.fromarray(img.astype(np.uint8), "RGB")


def star_sprite():
    S = 64
    y, x = np.mgrid[0:S, 0:S]
    cx = cy = (S - 1) / 2
    r = np.hypot(x - cx, y - cy) / (S / 2)
    core = np.exp(-(r / .07) ** 2)
    glow = np.exp(-(r / .28) ** 2) * .45
    rays = (np.exp(-((x - cx) / 1.1) ** 2) + np.exp(-((y - cy) / 1.1) ** 2)) * np.clip(1 - r, 0, 1) ** 3 * .55
    v = np.clip(core + glow + rays, 0, 1)
    img = (np.stack([v, v, v], axis=-1) * 255).astype(np.uint8)
    return Image.fromarray(img, "RGB")


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    nebula().save(OUT / "spirit_sky_nebula.png", optimize=True)
    star_sprite().save(OUT / "spirit_star.png", optimize=True)
    for f in ("spirit_sky_nebula.png", "spirit_star.png"):
        print(f, (OUT / f).stat().st_size, "bytes")


if __name__ == "__main__":
    main()
