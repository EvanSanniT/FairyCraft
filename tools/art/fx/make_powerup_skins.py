"""Original textures for power-ups (step 3.7 round 3): an energy swirl that wraps the body, and skin marks
painted in the 64x64 player skin layout. Run from the repo root: python3 tools/art/fx/make_powerup_skins.py

swirl.png        greyscale, tiling; drawn additively and tinted per power-up (white = glow, black = clear)
dragon_scales.png  white/grey scales, tinted per element: forearms, backs of the hands, cheeks, neck
devil_marks.png  black hooked marks with a pale-ice edge over the left side: face, neck, chest, left arm
light_veins.png  thin white veins (drawn additive, gold): arms, chest, under the eyes
shadow_veins.png dark smoky streaks: face, arms
god_marks.png    black flame-shaped bands: forearms, shins, under the eyes
"""
import math
import random
from pathlib import Path

from PIL import Image

OUT = Path("common/src/main/resources/assets/arcaneguilds/textures/entity/powerup")

# Player skin regions (64x64, box UV): faces as (u0, v0, u1, v1), exclusive ends.
HEAD_FRONT = (8, 8, 16, 16)
HEAD_RIGHT = (0, 8, 8, 16)    # the player's right side
HEAD_LEFT = (16, 8, 24, 16)   # the player's left side
BODY_FRONT = (20, 20, 28, 32)
BODY_LEFT = (28, 20, 32, 32)
BODY_BACK = (32, 20, 40, 32)
R_ARM = (40, 20, 56, 32)      # right arm strip all round (wide arms; slim arms use 40..54)
L_ARM = (32, 52, 48, 64)      # left arm strip all round
R_LEG = (0, 20, 16, 32)
L_LEG = (16, 52, 32, 64)


def put(img, x, y, rgba):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), rgba)


def swirl():
    """Warped diagonal streaks (tiling): reads as energy flowing over the body when scrolled."""
    n = 64
    img = Image.new("RGBA", (n, n))
    for y in range(n):
        for x in range(n):
            u = math.tau * (x + y) / n
            w = math.tau * (x - y) / n
            warp = .9 * math.sin(w * 2) + .5 * math.sin(w * 3 + u)
            # Fine streaks: a body face is only 4-8 pixels wide, so wide bands read as a flat veil.
            v = math.sin(u * 8 + warp * 2)
            v = max(0.0, v - .35) / .65
            # Break the streaks up a little along their length.
            v *= .7 + .3 * math.sin(w * 5 + 1.3)
            g = int(255 * min(1.0, v) ** 1.6)
            img.putpixel((x, y), (g, g, g, 255))
    return img


def dragon_scales():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    hi, base, shade = (255, 255, 255, 255), (214, 214, 214, 255), (150, 150, 150, 255)

    def scales(region, rows_from, ragged=True):
        u0, v0, u1, v1 = region
        for y in range(max(v0, rows_from), v1):
            for x in range(u0, u1):
                # Ragged top edge so the scales grow up the limb unevenly.
                if ragged and y - rows_from < 2 and (x * 7 + y * 3) % 5 < 2:
                    continue
                row = (y - v0) // 2
                cx = (x - u0 + (row % 2)) % 2
                cy = (y - v0) % 2
                put(img, x, y, hi if cx == 0 and cy == 0 else shade if cx == 1 and cy == 1 else base)

    # Forearms and the backs of the hands: lower half of each arm all round.
    scales(R_ARM, 26)
    scales(L_ARM, 58)
    # Arm tops are the shoulders: leave them. Hands (arm bottoms): scales.
    for (u, v) in ((48, 16), (40, 48)):
        for y in range(v, v + 4):
            for x in range(u, u + 4):
                put(img, x, y, base if (x + y) % 2 else shade)
    # Cheeks: the outer two columns of the face, lower half, and the lower back of each side of the head.
    for x0 in (8, 14):
        for y in range(12, 16):
            for x in (x0, x0 + 1):
                if y == 12 and (x == 9 or x == 14):
                    continue
                put(img, x, y, hi if (x + y) % 2 == 0 else base)
    for region in (HEAD_RIGHT, HEAD_LEFT):
        u0, v0, u1, v1 = region
        for y in range(13, 16):
            for x in range(u0, u1):
                if y == 13 and (x - u0) % 3 == 0:
                    continue
                put(img, x, y, hi if (x + y) % 2 == 0 else shade)
    # Neck band at the top of the body, front and back (a couple of rows).
    for region in (BODY_FRONT, BODY_BACK):
        u0, v0, u1, _ = region
        for x in range(u0, u1):
            if (x - u0) in (0, 1, u1 - u0 - 2, u1 - u0 - 1):
                put(img, x, v0, base)
    return img


def strokes(img, pts, ink, edge=None):
    """A 1-pixel polyline; edge colour goes on the pixel just below each step (a pale rim)."""
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        steps = max(abs(x1 - x0), abs(y1 - y0), 1)
        for i in range(steps + 1):
            x = round(x0 + (x1 - x0) * i / steps)
            y = round(y0 + (y1 - y0) * i / steps)
            if edge is not None and 0 <= x < 64 and y + 1 < 64 and img.getpixel((x, y + 1))[3] == 0:
                put(img, x, y + 1, edge)
            put(img, x, y, ink)


def devil_marks():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    ink, edge = (14, 10, 22, 255), (190, 236, 255, 150)
    # Face, player's left half (columns 12..15): a hook from the brow down past the eye to the jaw.
    strokes(img, [(15, 9), (13, 10), (12, 12), (13, 14), (15, 15)], ink, edge)
    strokes(img, [(14, 12), (15, 12)], ink)
    # Left side of the head: marks sweeping back from the temple.
    strokes(img, [(16, 10), (19, 11), (21, 10), (23, 11)], ink, edge)
    strokes(img, [(16, 14), (18, 13), (21, 14), (23, 13)], ink, edge)
    # Chest, player's left half (columns 24..27) and the left side, running down to the ribs.
    strokes(img, [(27, 20), (25, 22), (25, 25), (27, 27)], ink, edge)
    strokes(img, [(24, 21), (26, 23)], ink)
    strokes(img, [(28, 21), (30, 23), (29, 26), (31, 29)], ink, edge)
    # Left arm, all round: winding marks from the shoulder to the wrist.
    strokes(img, [(32, 52), (35, 54), (38, 53), (41, 55), (44, 54), (47, 56)], ink, edge)
    strokes(img, [(32, 57), (34, 58), (37, 57), (40, 59), (43, 58), (47, 60)], ink, edge)
    strokes(img, [(33, 62), (36, 61), (39, 63), (42, 62), (46, 63)], ink, edge)
    # Left hand (bottom of the arm).
    for x in range(40, 44):
        put(img, x, 48 + (x % 2) * 2, ink)
    return img


def veins(color, seed, smoky=False):
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    rnd = random.Random(seed)

    def vein(region, n, length, down=True):
        u0, v0, u1, v1 = region
        for _ in range(n):
            x = rnd.randrange(u0, u1)
            y = v0 if down else rnd.randrange(v0, v1)
            for step in range(length):
                a = color[3] if not smoky else int(color[3] * (1 - step / length * .6))
                put(img, x, y, color[:3] + (a,))
                if smoky and step % 2 == 0:
                    put(img, x + 1, y, color[:3] + (a // 2,))
                y += 1
                x += rnd.choice((-1, 0, 0, 1))
                x = min(max(x, u0), u1 - 1)
                if y >= v1:
                    break

    vein(R_ARM, 6, 12)
    vein(L_ARM, 6, 12)
    vein(BODY_FRONT, 3, 8)
    vein(R_LEG, 3, 6)
    vein(L_LEG, 3, 6)
    # Under the eyes: two short streaks down each cheek.
    for x in (9, 14):
        for y in range(12, 15 if not smoky else 16):
            put(img, x, y, color)
    return img


def god_marks():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    ink = (10, 8, 12, 255)

    # Forearm bands with flame tips licking up, both arms; shin bands on both legs.
    for x in range(40, 56):
        h = 3 + (x * 3) % 4
        for y in range(32 - h, 32):
            put(img, x, y, ink)
    for x in range(32, 48):
        h = 3 + (x * 3) % 4
        for y in range(64 - h, 64):
            put(img, x, y, ink)
    for x in range(0, 16):
        h = 2 + (x * 5) % 3
        for y in range(32 - h, 32):
            put(img, x, y, ink)
    for x in range(16, 32):
        h = 2 + (x * 5) % 3
        for y in range(64 - h, 64):
            put(img, x, y, ink)
    # Under the eyes: black tear lines; and a band across the brow.
    for x in (9, 14):
        for y in range(12, 15):
            put(img, x, y, ink)
    return img


def aura():
    """The big aura round the body: 8 looping frames of 32x64 stacked down (32x512). RGB and alpha both carry the
    intensity, so it works drawn additively (light auras) and blended (dark auras). Brightest on its rim, with flame
    tongues streaming up past the head; the shapes rise one full cycle over the 8 frames so the loop is seamless."""
    fw, fh, frames = 32, 64, 8
    img = Image.new("RGBA", (fw, fh * frames))
    waves = [(3, 2, 1.0, 0.0), (5, 3, .6, 1.7), (9, 5, .35, 4.1), (2, 1, .5, 2.3)]

    def half_width(y):
        # y: 0 feet .. 1 top of the quad. The body (to ~.68) is wrapped; above it the aura narrows into tongues.
        if y < .08:
            return .55 + 1.5 * y
        if y < .62:
            return .67 + .12 * math.sin((y - .08) / .54 * math.pi)
        return max(0.0, .67 - (y - .62) * 1.55)

    for f in range(frames):
        t = f / frames
        for py in range(fh):
            y = 1 - (py + .5) / fh
            for px in range(fw):
                x = (px + .5) / fw * 2 - 1
                n = 0.0
                for fx, fy, amp, ph in waves:
                    n += amp * math.sin(fx * x * math.pi + math.tau * fy * (y - t) + ph)
                n /= 2.45
                # Flame tips: a fast ripple across the width that grows towards the top.
                tips = .16 * max(0.0, y - .35) * 2 * math.sin(7 * math.pi * x + math.tau * 3 * (y - t))
                edge = half_width(y) + .22 * n * (.4 + y) + tips - abs(x)
                if edge <= 0:
                    v = 0.0
                else:
                    rim = math.exp(-edge / .09)
                    inner = .28 + .12 * n
                    v = min(1.0, rim + inner)
                    # Soft out at the feet and fade the very top.
                    v *= min(1.0, y / .05) * min(1.0, (1 - y) / .12)
                g = int(255 * max(0.0, v))
                img.putpixel((px, f * fh + py), (g, g, g, g))
    return img


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    swirl().save(OUT / "swirl.png")
    dragon_scales().save(OUT / "dragon_scales.png")
    devil_marks().save(OUT / "devil_marks.png")
    veins((255, 255, 255, 255), 11).save(OUT / "light_veins.png")
    veins((40, 12, 52, 230), 23, smoky=True).save(OUT / "shadow_veins.png")
    god_marks().save(OUT / "god_marks.png")
    aura().save(OUT / "aura.png")


if __name__ == "__main__":
    main()
