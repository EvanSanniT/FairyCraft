"""What a mage's own body wears while casting: the element round the arms, and whole bodies for spells that become it.

Read by CastWorn.java, at the joints of a player. Pale models (fire, water, wind, lightning) are tinted with the
colour of the spell, so every rainbow fire burns in its own colour. Bones named spin_* turn round the limb, flick_* jump
about, drift_* sway, and those with "hot" in their name take a paler shade of the colour.
"""

from __future__ import annotations

import math

from conjure import shards
from requip import leggings, sleeves, worn
from take_over import flags
from voxkit import Mat, shift, rgb

ARMS = ("right_arm", "left_arm")


def side(b):
    return -1 if b[0] == "r" else 1


def ring(m, bone, name, y, r, mat, n=8, h=1.0, gap=0, tilt=0, x=0, w=None, glow=False, d=.75):
    """A hoop round a limb or the waist, on a bone of its own so that it can spin."""
    m.bone(name, (x, y, 0), (tilt, 0, 0), bone, glow)
    w = w or 2 * r * math.tan(math.pi / n) * 1.05
    for i in range(n - gap):
        a = math.radians(i * 360 / n)
        m.box(name, -w / 2, -h / 2, -d / 2, w, h, d, mat, rot=(0, math.degrees(a), 0), pivot=(math.sin(a) * r, 0, math.cos(a) * r), key=f"{name[:6]}{r}{h}", glow=glow)


def tongue(m, bone, name, x, y, z, ln, t, rx, rz, col, tip):
    m.bone(name, (x, y, z), (rx, 0, rz), bone, True)
    a = .0
    for i, (tw, tl) in enumerate(((1, .4), (.7, .34), (.38, .3))):
        w, h = max(.5, round(t * tw * 2) / 2), max(.5, round(ln * tl * 2) / 2)
        m.box(name, -w / 2, -a - h, -w / 2, w, h, w, Mat((col, col, tip)[i], "glow"), key=f"tg{t}{ln}{i}{col}")
        a += h
    m.bone(name + "hot", (0, 0, 0), (0, 0, 0), name, True)
    m.box(name + "hot", -t / 4, -ln * .55, -t / 2 - .25, t / 2, round(ln) / 2, t + .5, Mat("#FFFFFF", "glow"), key=f"th{t}{ln}")


def fire_arms():
    """Fists wrapped in fire: a hot heart and tongues licking back up the forearm."""
    m = flags(worn("fire"), "tint")
    for b in ARMS:
        s = side(b)
        m.box(b, -2 + s, 5.5, -2, 4, 5, 4, Mat("#FFFFFF", "glow"), .45, glow=True, key="heart")
        m.bone(f"{b}hot", (0, 0, 0), (0, 0, 0), b, True)
        m.box(f"{b}hot", -2 + s, 8, -2, 4, 4, 4, Mat("#FFFFFF", "glow"), .7, key="palm")
        m.box(b, -2 + s, 6.5, -2, 4, 4, 4, Mat("#D8D8D8", "glow"), .95, glow=True, key="hot", fn=lambda f, x, y, w, h, c: None if (x * 3 + y * 5) % 7 < 3 or f in ("top", "bottom") else c)
        for i in range(10):
            a = math.radians(i * 36 + 10)
            tongue(m, b, f"flick_{b[0]}{i}", s + math.sin(a) * 2.4, 10 - (i % 3) * 1.8, math.cos(a) * 2.4, 5 + (i * 7 % 4), 2 if i % 2 else 2.5,
                   -math.cos(a) * 16, math.sin(a) * 16, "#E2E2E2" if i % 2 else "#BDBDBD", "#FFFFFF")
    return m


def water_arms():
    """Water wound round both arms, ending in a cupped wave over each hand."""
    m = flags(worn("water"), "tint", "clear")
    w, p = Mat("#D8E6F2", "water"), Mat("#FFFFFF", "water")
    sleeves(m, w, 1, 10, .55)
    for b in ARMS:
        s = side(b)
        for i in range(3):
            ring(m, b, f"spin_{b[0]}{i}", 2.5 + i * 3, 3.7, p, 8, 1.25, 2, 14, s, d=1)
        m.box(b, -2.5 + s, 9, -2.5, 5, 3, 5, p, .4, key="cup")
    return m


def earth_arms():
    """Rock gauntlets: slabs down the forearm and a boulder of a fist."""
    m = flags(worn("earth"))
    a, b2, c = Mat("#A08466", "rock"), Mat("#75593F", "rock"), Mat("#C07A3E", "rock")
    for b in ARMS:
        s = side(b)
        m.box(b, -3 + s, 7.5, -3, 6, 5.5, 6, a, key="fist")
        m.box(b, -2.75 + s, 2.5, -2.75, 5.5, 6, 5.5, b2, key="fore")
        m.box(b, -3.5 + s, 4, -3.5, 7, 1.5, 7, c, key="band")
        for i in range(3):
            m.box(b, -3.25 + s + i * 2.25, 11, -3.6, 2, 2.5, 2, b2 if i % 2 else a, key=f"kn{i % 2}")
        shards(m, b, [(s * 2.5, 4, 1, 4, 2.5, 20, s * 50), (s * 1, 3, 2.5, 4, 2.5, -40, 0)], "#A08466", "#D9BC8E", "rock")
    return m


def ice_arms():
    """Hands rimed over, crystals standing off the wrists."""
    m = flags(worn("ice_make"))
    f, a = Mat("#E4F8FF", "ice"), Mat("#8FDCFB", "ice")
    sleeves(m, a, 5, 5.5, .35)
    for b in ARMS:
        s = side(b)
        m.box(b, -2 + s, 8.5, -2, 4, 3.5, 4, f, .5, key="hand", fn=lambda q, x, y, w, h, c: None if y < 2 and (x * 5) % 3 == 0 else c)
        shards(m, b, [(s * 2.6, 7, 0, 5, 2, 0, s * 38), (s * 2.4, 5, 1, 4, 1.5, -20, s * 24), (s * 1, 7, 2.4, 4.5, 2, -40, 0), (s, 6, -2.4, 3.5, 1.5, 34, 0), (-s * .6, 8, 2, 3, 1.5, -30, -s * 30)])
    return m


def wind_arms():
    """Spinning hoops of air round each forearm, wider towards the hand."""
    m = flags(worn("wind"), "tint", "clear")
    for b in ARMS:
        s = side(b)
        for i in range(4):
            ring(m, b, f"spin_{b[0]}{i}", 2 + i * 2.9, 2.9 + i * .55, Mat("#FFFFFF" if i % 2 else "#D5E5DC", "gust"), 10, 1.25, 3 + i % 2, 12 - i * 8, s, d=.5)
    return m


def zigzag(m, bone, name, pts, t, col):
    """A jagged stroke through the points, as flat boxes."""
    if col == "#FFFFFF":
        name += "hot"
    m.bone(name, (0, 0, 0), (0, 0, 0), bone, True)
    for (x0, y0, z0), (x1, y1, z1) in zip(pts, pts[1:]):
        dx, dy, dz = x1 - x0, y1 - y0, z1 - z0
        ln = math.sqrt(dx * dx + dy * dy + dz * dz)
        yaw, pitch = math.degrees(math.atan2(dx, dz)), math.degrees(math.asin(max(-1, min(1, -dy / ln))))
        m.box(name, -t / 2, -t / 2, -.1, t, t, round(ln * 2) / 2 + .5, Mat(col, "glow"), rot=(pitch, yaw, 0), pivot=(x0, y0, z0), glow=True, key=f"z{t}{round(ln)}{col}")


def coil(s, r, y0, y1, turns, n, phase=0, jag=.9):
    out = []
    for i in range(n + 1):
        a = phase + i / n * turns * math.tau
        k = r + (jag if i % 2 else -jag * .3)
        out.append((s + math.sin(a) * k, y0 + (y1 - y0) * i / n + (.6 if i % 2 else -.6), math.cos(a) * k))
    return out


def lightning_arms():
    m = flags(worn("lightning"), "tint")
    for b in ARMS:
        s = side(b)
        m.box(b, -2 + s, 8, -2, 4, 4, 4, Mat("#FFFFFF", "glow"), .35, glow=True, key="palm", fn=lambda q, x, y, w, h, c: None if (x * 5 + y * 3) % 5 < 3 else c)
        for i in range(3):
            zigzag(m, b, f"flick_{b[0]}{i}", coil(s, 2.8, 0, 11.5, .8, 6, i * 2.1), .75, ("#FFFFFF", "#CFCFCF", "#FFFFFF")[i])
        for i in range(3):
            a = i * 2.1 + .6
            zigzag(m, b, f"flick_{b[0]}x{i}", [(s + math.sin(a) * 2, 11, math.cos(a) * 2), (s + math.sin(a) * 4, 12.5, math.cos(a) * 4), (s + math.sin(a + .5) * 5, 11.5, math.cos(a + .5) * 5), (s + math.sin(a + .2) * 7, 14, math.cos(a + .2) * 7)], .5, "#FFFFFF")
    return m


# ---------------------------------------------------------------- whole bodies

def body_of(m, mat, grow=.02, head=True):
    m.box("body", -4, 0, -2, 8, 12, 4, mat, grow)
    sleeves(m, mat, -2, 12, grow)
    leggings(m, mat, 0, 12, grow)
    if head:
        m.box("head", -4, -8, -4, 8, 8, 8, mat, grow)


def water_body():
    """A body made of water, like Juvia's: a flowing skirt of waves, a lock of falling water, calm eyes."""
    m = flags(worn("water_body"), "tint", "clear", "body")
    w, p = Mat("#D8E6F2", "water"), Mat("#FFFFFF", "water")
    m.box("body", -4, 0, -2, 8, 12, 4, w)
    sleeves(m, w, -2, 12, 0)
    m.box("head", -4, -8, -4, 8, 8, 8, w, decals=[("front", 3, 8, ["KKK....KKK", "KWK....KWK"], {"K": "#1E3E70", "W": "#FFFFFF"})])
    m.box("head", -4, -8, -4, 8, 8, 8, p, .5, fn=lambda f, x, y, W, h, c: None if f in ("front", "bottom") and y > 4 + (x * 5 % 3) or y > 11 + (x * 3 % 4) else c)
    for i in range(8):
        a = math.radians(i * 45)
        m.bone(f"drift_h{i}", (math.sin(a) * 3.6, -2 + (1 if abs(math.sin(a)) < .3 else 0), math.cos(a) * 3.6), (math.cos(a) * 8, 0, -math.sin(a) * 8), "head")
        if math.cos(a) > -.6:
            m.box(f"drift_h{i}", -1.5, 0, -.75, 3, 7, 1.5, p, key="lk")
    for r, (y, rad, h, n) in enumerate(((10, 3.4, 6, 8), (14.5, 5, 6, 10), (19, 6.6, 5, 12))):
        ring(m, "body", f"spin_s{r}", y + 2, rad, w if r % 2 else p, n, h, d=1)
    for i in range(3):
        ring(m, "body", f"spin_o{i}", 4 + i * 6, 7.5 + i, p, 12, .75, 7, 16 - i * 14)
    return m


def lightning_body():
    """A body of light: no face, only a white core with bolts running off it."""
    m = flags(worn("lightning_body"), "tint", "body")
    core = Mat("#FFFFFF", "bolt")
    for b, box in (("body", (-3.5, 0, -1.75, 7, 12, 3.5)), ("head", (-3.5, -7.5, -3.5, 7, 7, 7)), ("right_arm", (-2.5, -2, -1.5, 3, 12, 3)), ("left_arm", (-.5, -2, -1.5, 3, 12, 3)),
                   ("right_leg", (-1.5, 0, -1.5, 3, 12, 3)), ("left_leg", (-1.5, 0, -1.5, 3, 12, 3))):
        m.box(b, *box, core, glow=True)
    m.box("head", -2.6, -4.5, -3.8, 1.75, 1, .5, Mat("#5A5A5A", "glow"), glow=True)
    m.box("head", .85, -4.5, -3.8, 1.75, 1, .5, Mat("#5A5A5A", "glow"), glow=True)
    for i in range(6):
        zigzag(m, "body", f"flick_b{i}", coil(0, 5.2, -2, 13, .5, 6, i * 1.05, 1.4), .75, "#FFFFFF" if i % 2 else "#CFCFCF")
    for i in range(7):
        a = i * .9
        zigzag(m, "head", f"flick_h{i}", [(math.sin(a) * 2.5, -7, math.cos(a) * 2.5), (math.sin(a) * 3.4, -10, math.cos(a) * 3.4), (math.sin(a) * 2.8, -11, math.cos(a) * 3), (math.sin(a) * 5, -14.5, math.cos(a) * 5)], .75, "#FFFFFF")
    for b in ("right_arm", "left_arm", "right_leg", "left_leg"):
        for i in range(2):
            zigzag(m, b, f"flick_{b}{i}", coil(side(b) * (.8 if "arm" in b else 0), 2.6, 0, 11, .6, 5, i * 3), .5, "#FFFFFF")
    return m


def storm_mail():
    """Storm Mail: the wearer stands inside a turning wall of wind, blades of air flying round it."""
    m = flags(worn("storm_mail"), "tint", "clear")
    for i in range(8):
        r = 7.5 + abs(3.5 - i) * -.5 + (i % 2) * .8 + i * .35
        ring(m, "body", f"spin_{i}", 23 - i * 4, r, Mat("#FFFFFF" if i % 2 else "#D5E5DC", "gust"), 14, 2 if i % 2 else 1.25, 4 + i % 3, (6 if i % 2 else -6), d=.5)
    for i in range(6):
        m.bone(f"spin_b{i}", (0, 20 - i * 4.2, 0), (0, i * 60, 0), "body", True)
        for k in range(4):
            m.box(f"spin_b{i}", -1.5, -.25, -1.5 + k * .4, 3, .5, 3 - k * .7, Mat("#FFFFFF", "glow"), rot=(0, k * 14, 0), pivot=(math.sin(k * .25) * 11, 0, math.cos(k * .25) * 11), glow=True, key=f"bl{k}")
    return m


def wind_veil():
    m = flags(worn("wind_veil"), "tint", "clear")
    for i in range(4):
        ring(m, "body", f"spin_{i}", 20 - i * 6, 6 + (i % 2), Mat("#FFFFFF", "gust"), 12, 1, 6, (10 if i % 2 else -10), d=.5)
    return m


def water_mantle():
    """A cloak of water from the shoulders, with a hood of spray."""
    m = flags(worn("water_mantle"), "tint", "clear")
    w, p = Mat("#D8E6F2", "water"), Mat("#FFFFFF", "water")
    for i in range(9):
        a = math.radians(-120 + i * 30)
        m.bone(f"drift_c{i}", (math.sin(a) * 4.6, -.5, math.cos(a) * 3), (math.cos(a) * 11, 0, -math.sin(a) * 11), "body")
        m.box(f"drift_c{i}", -2, 0, -.75, 4, 18, 1.5, p if i % 2 else w, rot=(0, math.degrees(a), 0), key=f"cl{i % 2}")
    ring(m, "body", "spin_0", 0, 5, p, 10, 2)
    ring(m, "body", "spin_1", 9, 6.5, p, 12, 1, 5, 12)
    return m


def ice_hedgehog():
    """Hedgehog: ice plates on the back and arms with a coat of long spikes."""
    m = flags(worn("ice_hedgehog"))
    a = Mat("#8FDCFB", "ice")
    m.box("body", -4, 0, -2, 8, 11, 4, a, .5)
    sleeves(m, a, -2, 8, .45)
    m.box("head", -4, -8, -4, 8, 4, 8, a, .5)
    shards(m, "body", [(x * 2.4, 1.5 + y * 3, 2.4, 8 + (x * x + y) % 3, 2.5, -68 + y * 6, x * 24) for x in (-1, 0, 1) for y in range(4)])
    shards(m, "body", [(x * 2.6, 2 + y * 4, -2.4, 4, 2, 74, x * 20) for x in (-1, 1) for y in range(2)])
    for b in ARMS:
        s = side(b)
        shards(m, b, [(s * 2.8, -1 + i * 3, 0, 6, 2, 0, s * (54 + i * 14)) for i in range(3)] + [(s, i * 3, 2.4, 5, 2, -70, 0) for i in range(2)])
    shards(m, "head", [(x * 2, -7, z * 2 + 1, 6, 2, -14 - z * 14, x * 22) for x in (-1, 0, 1) for z in (0, 1)])
    return m


def thunder_mantle():
    """A thunderhead on the shoulders: dark cloud with bolts hanging from it."""
    m = flags(worn("thunder_mantle"))
    for i in range(10):
        a = math.radians(i * 36)
        m.bone(f"drift_c{i}", (math.sin(a) * 6, -1 + (i % 2), math.cos(a) * 4.5), parent="body")
        m.box(f"drift_c{i}", -2.75, -2, -2.25, 5.5, 4, 4.5, Mat("#4A4660" if i % 2 else "#625C7E", "wool"), key=f"cl{i % 2}")
        if i % 2:
            zigzag(m, "body", f"flick_m{i}", [(math.sin(a) * 6.5, 1, math.cos(a) * 5), (math.sin(a) * 7.5, 5, math.cos(a) * 6), (math.sin(a) * 6, 6.5, math.cos(a) * 5.5), (math.sin(a) * 7.5, 13, math.cos(a) * 6.5)], .75, "#FFE27A")
    return m


def scaled(m, b, a, c, y0=0, rows=5):
    """Rows of overlapping dragon scales down the outside of an arm or leg."""
    s = side(b) if "arm" in b else 0
    for r in range(rows):
        for k in range(3):
            z = -1.75 + k * 1.75 + (r % 2) * .5 - .25
            for d in ((-1, 1) if not s else (s,)):
                m.box(b, (s * 1 + d * 2.1) - .35, y0 + r * 2, z - .9, .7, 2.5, 1.7, a if (r + k) % 2 else c, rot=(0, 0, d * -9), key=f"sc{(r + k) % 2}{d}")


def poison_arms():
    """Cobra's arm: dark red dragon scales to the elbow, a pale palm and long claws."""
    m = flags(worn("poison"))
    a, c, claw = Mat("#7B2338", "metal"), Mat("#5A1830", "metal"), Mat("#F4EBD6", "plain")
    sleeves(m, Mat("#6A1E34", "metal"), 2, 8, .35)
    for b in ARMS:
        s = side(b)
        scaled(m, b, a, c, 1.5, 4)
        m.box(b, -2.6 + s, 8.5, -2.6, 5.2, 3, 5.2, c, key="hand")
        for i in range(4):
            m.box(b, -2.5 + s + i * 1.35, 11, -2.9, .9, 3.4, 1.1, claw, rot=(14, 0, 0), key="claw")
        m.box(b, s * -1.8 + s - .5, 9.5, -.6, 1, 3, 1.1, claw, rot=(0, 0, s * 18), key="thumb")
        shards(m, b, [(s * 2.6, 2 + i * 2.6, 0, 3.4, 1.4, 0, s * 128) for i in range(3)], "#8E2C44", "#C9A24A", "metal")
    return m


def iron_arms():
    """Gajeel's arms: steel scales with rivets, square iron knuckles."""
    m = flags(worn("iron"))
    a, c, d = Mat("#A9B2BE", "metal"), Mat("#7E8894", "metal"), Mat("#4C545F", "metal")
    sleeves(m, Mat("#8C96A3", "metal"), 0, 8, .35)
    for b in ARMS:
        s = side(b)
        scaled(m, b, a, c, .5, 4)
        m.box(b, -2.75 + s, 8, -2.75, 5.5, 1, 5.5, d, key="cuff")
        m.box(b, -2.6 + s, 9, -2.6, 5.2, 3.2, 5.2, a, key="fist")
        for i in range(4):
            m.box(b, -2.5 + s + i * 1.3, 11.6, -2.6, 1.1, 1.1, 5.2, c if i % 2 else d, key=f"kn{i % 2}")
        for i in range(2):
            m.box(b, s + s * 2.7 - .4, 2.2 + i * 4, -.4, .8, .8, .8, d, key="rivet")
    return m


def iron_scales():
    """Iron Dragon's Scales: the whole body turned to steel plate."""
    m = iron_arms()
    m.name = "iron_scales"
    a, c, d = Mat("#A9B2BE", "metal"), Mat("#7E8894", "metal"), Mat("#4C545F", "metal")
    m.box("body", -4, 0, -2, 8, 12, 4, c, .3, key="chest")
    for r in range(5):
        for k in range(4):
            for z in (-1, 1):
                m.box("body", -4.2 + k * 2.1 + (r % 2) * .4 - .2, .3 + r * 2.3, z * 2.35 - .35, 2, 2.8, .7, a if (r + k) % 2 else d, rot=(z * -8, 0, 0), key=f"bs{(r + k) % 2}{z}")
    leggings(m, Mat("#8C96A3", "metal"), 0, 12, .3)
    for b in ("right_leg", "left_leg"):
        scaled(m, b, a, c, .5, 5)
    m.box("head", -4, -8, -4, 8, 8, 8, Mat("#8C96A3", "metal"), .3, key="hd", fn=lambda f, x, y, w, h, c: None if f == "front" and 2 < y < 8 and 0 < x < w - 1 else c)
    for i in range(3):
        for x in (-1, 1):
            m.box("head", x * 4.4 - .4, -7 + i * 2.2, -2.5, .8, 2.6, 5, a if i % 2 else d, rot=(0, 0, x * -8), key=f"hs{i % 2}{x}")
    return m


def shadow_body():
    """Someone who melted into their own shadow: a black shape with frayed edges and two eyes."""
    m = flags(worn("shadow_body"), "body", "clear")
    k = Mat("#17111F", "plain")
    body_of(m, k, .02)
    for x in (-2.6, .85):
        m.box("head", x, -4.6, -4.4, 1.75, 1.1, .5, Mat("#D84A5E", "glow"), glow=True, key="eye")
    for i in range(12):
        a = math.radians(i * 30)
        m.bone(f"flick_w{i}", (math.sin(a) * 4.2, 12 - (i % 3) * 5, math.cos(a) * 2.6), (-math.cos(a) * 26, 0, math.sin(a) * 26), "body")
        for j, (t, h) in enumerate(((2.5, 3), (1.5, 3), (.75, 2.5))):
            m.box(f"flick_w{i}", -t / 2, -sum((3, 3, 2.5)[:j]) - h, -t / 2, t, h, t, Mat(("#17111F", "#2B1D3D", "#4A2F6B")[j], "plain"), key=f"wi{j}")
    for i in range(6):
        a = math.radians(i * 60)
        m.bone(f"flick_h{i}", (math.sin(a) * 3, -7, math.cos(a) * 3), (-math.cos(a) * 18, 0, math.sin(a) * 18), "head")
        m.box(f"flick_h{i}", -1, -4, -1, 2, 4, 2, Mat("#2B1D3D", "plain"), key="wh")
    return m


def light_body():
    """A mage moving as holy light: pure white with a gold halo and rays off the back."""
    m = flags(worn("light_body"), "body")
    for b, box in (("body", (-4, 0, -2, 8, 12, 4)), ("head", (-4, -8, -4, 8, 8, 8)), ("right_arm", (-3, -2, -2, 4, 12, 4)), ("left_arm", (-1, -2, -2, 4, 12, 4)),
                   ("right_leg", (-2, 0, -2, 4, 12, 4)), ("left_leg", (-2, 0, -2, 4, 12, 4))):
        m.box(b, *box, Mat("#FFFDF4", "glow"), .02, glow=True)
    ring(m, "head", "spin_halo", -10, 5, Mat("#FFD35A", "glow"), 12, 1, 0, 0, glow=True)
    for i in range(7):
        a = -72 + i * 24
        m.bone(f"flick_r{i}", (0, 4, 2.5), (0, 0, a), "body", True)
        m.box(f"flick_r{i}", -.6, -13, 0, 1.2, 10 + (i % 2) * 3, .75, Mat("#FFE9A6" if i % 2 else "#FFFFFF", "glow"), key=f"ry{i % 2}")
    return m


def devil_arms():
    """The mark of Ice Devil Slayer Magic: black lines climb the arm and frost covers the hand."""
    m = flags(worn("ice_devil"))
    k, f = Mat("#14131C", "plain"), Mat("#CFEFFF", "ice")
    for b in ARMS:
        s = side(b)
        m.box(b, -1.5 + s - .5, 8.6, -2, 4, 3.4, 4, f, .35, key="frost")
        for i, (y, h) in enumerate(((-1.6, 2.2), (2.2, 1.1), (4.6, 2), (7.6, .8))):
            m.box(b, -2 + s, y, -2, 4, h, 4, k, .3, key=f"bd{i}", fn=lambda f_, x, y_, w, h_, c, i=i: None if (x + i) % 4 == 3 else c)
        m.box(b, s * 1 + s * 2.05 - .2, -1, -.6, .4, 9.5, 1.2, k, key="line")
        shards(m, b, [(s * 3, 8 + i, i * 1.4 - 1.4, 4, 1.4, 0, s * 60) for i in range(3)])
    return m


def time_arms():
    """Hoops of clockwork turning backward round the wrists."""
    m = flags(worn("arc_of_time"))
    g = Mat("#F2C14E", "metal")
    for b in ARMS:
        s = side(b)
        for i, (y, r) in enumerate(((8.5, 4.2), (5.5, 3.7))):
            ring(m, b, f"spin_{b[0]}{i}", y, r, g, 12, 1, 0, 8, s, d=1)
            for k in range(6):
                a = math.radians(k * 60 + 15)
                m.box(f"spin_{b[0]}{i}", -.6, -.6, -.8, 1.2, 1.2, 1.6, Mat("#C9B7FF", "glow"), rot=(0, math.degrees(a), 0), pivot=(math.sin(a) * (r + .6), 0, math.cos(a) * (r + .6)), key="tick", glow=True)
        m.box(b, -2 + s, 8, -2, 4, 4, 4, Mat("#C9B7FF", "glow"), .3, glow=True, key="palm", fn=lambda f, x, y, w, h, c: c if (x + y) % 4 == 0 else None)
    return m


def embodied_arms():
    """Rustyrose's right arm: whatever he pictures, here a golden claw; the left one wears the shield's rim."""
    m = flags(worn("arc_of_embodiment"))
    g, d = Mat("#F2C14E", "metal"), Mat("#A8762A", "metal")
    for b in ARMS:
        s = side(b)
        m.box(b, -2 + s, 2, -2, 4, 6, 4, d, .45, key="sl")
        m.box(b, -2.75 + s, 1, -2.75, 5.5, 1.5, 5.5, g, key="rim")
        m.box(b, -2.75 + s, 7.5, -2.75, 5.5, 3.5, 5.5, g, key="hand")
        for i in range(4):
            shards(m, b, [(-2 + s + i * 1.35, 11, -1.6, 4, 1.4, 172, 0)], "#F2C14E", "#FFF3C4", "metal")
        shards(m, b, [(s * 3, 3 + i * 2.4, 0, 4, 1.8, 0, s * 52) for i in range(2)], "#F2C14E", "#FFF3C4", "metal")
    return m


def memory_look():
    """Rufus' habit: fingers to the temple, and letters of light circling the head."""
    m = flags(worn("memory_make"))
    for i in range(10):
        a = math.radians(i * 36)
        n = f"spin_{'ab'[i % 2]}"
        if n not in m.bones:
            m.bone(n, (0, -5 + (i % 2) * 3, 0), (10 if i % 2 else -10, 0, 0), "head", True)
        m.box(n, -.75, -1, -.25, 1.5, 2, .5, Mat("#D7C6FF" if i % 3 else "#FFE9A6", "glow"), rot=(0, math.degrees(a), 0), pivot=(math.sin(a) * 6.5, 0, math.cos(a) * 6.5), key=f"gl{i % 3}", glow=True, fn=lambda f, x, y, w, h, c, i=i: c)
    for b in ARMS:
        m.box(b, -2 + side(b), 7.5, -2, 4, 4.5, 4, Mat("#B79BFF", "glow"), .3, glow=True, key="palm", fn=lambda f, x, y, w, h, c: c if (x * 3 + y * 2) % 5 == 0 else None)
    return m


def crash_arms():
    """Gildarts' arm: a white net of lines over it, cubes already lifting off."""
    m = flags(worn("crash"))
    for b in ARMS:
        s = side(b)
        m.box(b, -2 + s, 1, -2, 4, 11, 4, Mat("#F4F7FD", "glow"), .35, glow=True, key="net", fn=lambda f, x, y, w, h, c: (120, 180, 255, 255) if x % 4 == 0 or y % 4 == 0 else None)
        for i in range(7):
            a = i * 2.4
            m.bone(f"flick_{b[0]}{i}", (s + math.sin(a) * 3.6, 11 - i * 1.4, math.cos(a) * 3.6), (i * 20, i * 33, 0), b, True)
            z = 1.6 - i % 3 * .3
            m.box(f"flick_{b[0]}{i}", -z / 2, -z / 2, -z / 2, z, z, z, Mat("#F4F7FD", "glow"), key=f"cb{i % 3}")
    return m


def star_arms():
    """Heavenly Body: starlight over the hands and small stars circling the wrist."""
    m = flags(worn("heavenly_body"))
    for b in ARMS:
        s = side(b)
        m.box(b, -2 + s, 6.5, -2, 4, 5.5, 4, Mat("#FFE9A6", "glow"), .35, glow=True, key="palm", fn=lambda f, x, y, w, h, c: c if (x * 5 + y * 3) % 7 < 2 else None)
        for i in range(2):
            n = f"spin_{b[0]}{i}"
            m.bone(n, (s, 9 - i * 4, 0), (12 - i * 24, 0, 0), b, True)
            for k in range(4):
                a = math.radians(k * 90 + i * 45)
                for r in (0, 45):
                    m.box(n, -.9, -.9, -.4, 1.8, 1.8, .8, Mat("#FFFFFF" if k % 2 else "#FFE39A", "glow"), rot=(0, math.degrees(a), r), pivot=(math.sin(a) * 4.6, 0, math.cos(a) * 4.6), key=f"st{k % 2}{r}", glow=True)
    return m


def meteor_body():
    """Meteor: Jellal wrapped in golden light, seven stars of the Great Bear trailing him."""
    m = flags(worn("meteor_body"), "clear")
    for b, box in (("body", (-4, 0, -2, 8, 12, 4)), ("right_arm", (-3, -2, -2, 4, 12, 4)), ("left_arm", (-1, -2, -2, 4, 12, 4)), ("right_leg", (-2, 0, -2, 4, 12, 4)), ("left_leg", (-2, 0, -2, 4, 12, 4))):
        m.box(b, *box, Mat("#FFE39A", "glow"), .5, glow=True, fn=lambda f, x, y, w, h, c: c if (x * 3 + y * 5) % 8 < 3 else None)
    for i, (x, y) in enumerate(((-9, -6), (-6, 0), (-2, 3), (3, 4), (8, 1), (11, 7), (4, 10))):
        m.bone(f"flick_s{i}", (x, y, 7 + i % 3 * 2), (0, 0, i * 20), "body", True)
        for r in (0, 45):
            m.box(f"flick_s{i}", -1.2, -1.2, -.4, 2.4, 2.4, .8, Mat("#FFFFFF" if i % 2 else "#FFD35A", "glow"), rot=(0, 0, r), key=f"bs{i % 2}")
    for i in range(6):
        m.bone(f"flick_t{i}", ((i - 2.5) * 1.8, 2 + i % 3 * 4, 2.5), (78, 0, 0), "body", True)
        m.box(f"flick_t{i}", -.5, 0, -.5, 1, 12 + i % 2 * 5, 1, Mat("#FFD35A", "glow"), key=f"tr{i % 2}")
    return m


def speed_legs():
    """High Speed: rings of wind and dust at the ankles, streaks behind the shoulders."""
    m = flags(worn("high_speed"), "tint", "clear")
    for b in ("right_leg", "left_leg"):
        for i in range(3):
            ring(m, b, f"spin_{b[0]}{i}", 11 - i * 2.8, 4.4 - i * .5, Mat("#FFFFFF", "gust"), 10, 1, 4 + i, 8, 0, d=.75)
    for i in range(6):
        m.bone(f"flick_s{i}", ((i - 2.5) * 1.9, 1 + (i * 5) % 9, 2.5), (84, 0, 0), "body", True)
        m.box(f"flick_s{i}", -.3, 0, -.3, .6, 9 + i % 3 * 4, .6, Mat("#FFFFFF", "glow"), key=f"sk{i % 3}")
    return m


def after_image():
    """What stays where a High Speed mage was: a pale, see-through runner."""
    m = flags(worn("after_image"), "tint", "clear", "body")
    body_of(m, Mat("#FFFFFF", "gust"), .02)
    for i in range(8):
        m.bone(f"flick_s{i}", ((i - 3.5) * 1.1, -6 + i * 3.4, 2.5), (88, 0, 0), "body", True)
        m.box(f"flick_s{i}", -.4, 0, -.4, .8, 10 + i % 3 * 5, .8, Mat("#FFFFFF", "glow"), key=f"sk{i % 3}")
    return m


def rune_arms():
    """Freed's Dark Ecriture: violet runes written down both arms, one eye burning."""
    m = flags(worn("script_magic"))
    glyph = ("KK.K", "K.KK", ".KK.", "KK..", "K.K.", ".K.K", "KKK.")
    for b in ARMS:
        s = side(b)
        m.box(b, -2 + s, -1.5, -2, 4, 13, 4, Mat("#C77BFF", "glow"), .32, glow=True, key="run", fn=lambda f, x, y, w, h, c: c if f in ("front", "back", "left", "right") and y % 5 < 4 and glyph[(y + len(f)) % 7][x % 4] == "K" else None)
        ring(m, b, f"spin_{b[0]}", 9.5, 4.4, Mat("#8E44AD", "glow"), 10, .75, 0, 8, s, glow=True, d=.6)
    m.box("head", -3, -4.6, -4.5, 2, 1.2, .6, Mat("#E9A6FF", "glow"), glow=True)
    shards(m, "head", [(-2, -5, -4.4, 3, .8, 0, -24)], "#C77BFF", "#F0D7FF", "glow")
    return m


def link_arms():
    """Sensory Link: a snake of light round the wrist, its other end on whoever is linked."""
    m = flags(worn("sensory_link"))
    for b in ARMS:
        s = side(b)
        pts = coil(s, 3.2, 1, 11.5, 2.2, 14)
        for i, p in enumerate(pts[:-1]):
            q = pts[i + 1]
            m.box(b, -.7, -.7, -.7, 1.4, 1.4, 2.2, Mat("#2FE0C0" if i % 2 else "#8E44AD", "glow"), rot=(0, math.degrees(math.atan2(q[0] - p[0], q[2] - p[2])), 0), pivot=p, key=f"lk{i % 2}", glow=True)
        ring(m, b, f"spin_{b[0]}", 11.5, 4, Mat("#E8FFFF", "glow"), 10, .6, 3, 0, s, glow=True, d=.6)
    return m


def script_arms():
    """Solid Script: letters hop off the writing hand."""
    m = flags(worn("solid_script"))
    glyphs = (("KKK", "K..", "KK.", "K.."), ("KKK", ".K.", ".K.", ".K."), ("K.K", "KKK", "K.K", "K.K"), ("KKK", "K.K", "K.K", "KKK"), ("K..", "K..", "K..", "KKK"))
    for b in ARMS:
        s = side(b)
        m.box(b, -2 + s, 8, -2, 4, 4, 4, Mat("#5DADE2", "glow"), .3, glow=True, key="ink", fn=lambda f, x, y, w, h, c: c if (x + y * 2) % 5 == 0 else None)
        n = f"spin_{b[0]}"
        m.bone(n, (s, 8, 0), (12, 0, 0), b, True)
        for k in range(5):
            a = math.radians(k * 72)
            for r, row in enumerate(glyphs[k]):
                for x, ch in enumerate(row):
                    if ch == "K":
                        m.box(n, -1.2 + x * .8, -1.6 + r * .8, -.3, .8, .8, .6, Mat("#FFFFFF" if k % 2 else "#8FD0FF", "glow"), rot=(0, k * 72, 0), pivot=(math.sin(a) * 5, 0, math.cos(a) * 5), key=f"g{k % 2}", glow=True)
    return m


def path_body():
    """Someone half way down a Direct Line: the body cut into slices that no longer sit on each other."""
    m = flags(worn("path_body"), "body", "clear")
    for b, (x, y, z, w, h, d) in (("body", (-4, 0, -2, 8, 12, 4)), ("head", (-4, -8, -4, 8, 8, 8)), ("right_arm", (-3, -2, -2, 4, 12, 4)), ("left_arm", (-1, -2, -2, 4, 12, 4)),
                                  ("right_leg", (-2, 0, -2, 4, 12, 4)), ("left_leg", (-2, 0, -2, 4, 12, 4))):
        n = h // 2
        for i in range(n):
            off = ((i * 7 + len(b)) % 5 - 2) * .9
            m.box(b, x + off, y + i * 2, z, w, 1.4, d, Mat(("#5FA8EE", "#2C5FA8", "#BFE6FF")[i % 3], "glow"), key=f"{w}{d}{i % 3}", glow=True)
    return m


def path_arms():
    """Direct Line: slit doors opening round the hands."""
    m = flags(worn("teleport"))
    for b in ARMS:
        s = side(b)
        for i in range(2):
            ring(m, b, f"spin_{b[0]}{i}", 9.5 - i * 4, 4.4 - i * .6, Mat("#8FD0FF" if i else "#3498DB", "glow"), 8, .75, 2 + i, 10 - i * 20, s, glow=True, d=.6)
        for i in range(5):
            m.box(b, -2.4 + s + (i % 2) * .8, 3 + i * 1.8, -2.4, 4, .8, 4.8, Mat("#BFE6FF", "glow"), glow=True, key=f"sl{i % 2}")
    return m


def seith_look():
    """Bickslow's Figure Eyes: the visor is up, both eyes burn green, and loose souls circle the hands."""
    m = flags(worn("seith_magic"))
    k, g = Mat("#3A3550", "metal"), Mat("#5CF5A8", "glow")
    m.box("head", -4.4, -8.6, -4.4, 8.8, 3.4, 8.8, k, key="helm")
    m.box("head", -4.8, -6.4, -5, 9.6, 1.2, 1.6, Mat("#C9A04A", "gold"), key="brow")
    shards(m, "head", [(0, -8, -4, 5, 1.8, -20, 0)], "#C9A04A", "#FFE9A6", "gold")
    for s in (-1, 1):
        m.box("head", s * 2 - 1, -4.6, -4.5, 2, 1.4, .6, g, glow=True, key="eye")
        m.bone(f"flick_e{s}", (s * 3, -4.4, -4.3), (0, 0, s * 62), "head", True)
        m.box(f"flick_e{s}", -.5, -3.5, -.2, 1, 3.5, .5, g, key="wisp", glow=True)
    for b in ARMS:
        s = side(b)
        m.bone(f"spin_{b[0]}", (s, 10, 0), (14, 0, 0), b, True)
        for q in range(3):
            a = math.radians(q * 120)
            m.box(f"spin_{b[0]}", -1, -1.4, -1, 2, 2.8, 2, g, rot=(0, q * 120, 0), pivot=(math.sin(a) * 4.6, q - 1, math.cos(a) * 4.6), key="soulx", glow=True)
    return m


def card_arms():
    """Card Magic: the next hand of cards circles the wrist, pictures outward."""
    m = flags(worn("card_magic"))
    paint = ("#D8342E", "#2A2030", "#F2B53A", "#4E9BE8", "#3FA463")
    for b in ARMS:
        s = side(b)
        m.bone(f"spin_{b[0]}", (s, 9, 0), (10, 0, 0), b, True)
        for q in range(5):
            a = math.radians(q * 72)

            def face(f, x, y, w, h, c, q=q):
                if x in (0, w - 1) or y in (0, h - 1):
                    return rgb("#241A22")
                return rgb(paint[q]) if f in ("front", "back") and abs(x - (w - 1) / 2) * 1.4 + abs(y - (h - 1) / 2) < 3.4 else c
            m.box(f"spin_{b[0]}", -1.75, -2.5, -.25, 3.5, 5, .5, Mat("#FFF6DE", "cloth"), rot=(0, q * 72, 0), pivot=(math.sin(a) * 5.4, (q % 2) * .8, math.cos(a) * 5.4), key=f"cd{q}", fn=face)
    return m


def gravity_arms():
    """Gravity: a dark hoop round the wrist, and pebbles that have stopped falling."""
    m = flags(worn("gravity_sword"))
    for b in ARMS:
        s = side(b)
        ring(m, b, f"spin_{b[0]}", 8, 4.2, Mat("#7A46C8", "glow"), 12, 1, 0, 12, s, glow=True, d=.7)
        m.bone(f"spin_{b[0]}2", (s, 10.5, 0), (-10, 0, 0), b, True)
        for q in range(4):
            a = math.radians(q * 90 + 20)
            z = 1.2 + q % 2 * .8
            m.box(f"spin_{b[0]}2", -z / 2, -z / 2, -z / 2, z, z, z, Mat("#6E6478", "rock"), rot=(q * 30, q * 90, 20), pivot=(math.sin(a) * 5, q % 3 - 1, math.cos(a) * 5), key=f"pb{q % 2}")
    return m


def staves_look():
    """Mystogan: five staves across the back and small circles stacked on the casting hand."""
    m = flags(worn("edolas_staves"))
    w, g = Mat("#6B4A34", "wood"), Mat("#C9A04A", "gold")
    for q in range(5):
        n = f"st{q}"
        m.bone(n, (0, 6, 3.2 + q % 2 * .9), (0, 0, (q - 2) * 17), "body")
        m.box(n, -.5, -15, -.5, 1, 27, 1, w, key="pole")
        m.box(n, -1.4, -1.4, -1, 2.8, 2.8, 2, g, rot=(0, 0, 45), pivot=(0, -16.3, 0), key="head")
        m.box(n, -.7, -17, -.9, 1.4, 1.4, 1.8, Mat(("#8FD0FF", "#C98CFF", "#7FF0C0", "#FFD35A", "#FF9AB0")[q], "glow"), key=f"lac{q}", glow=True)
    m.box("body", -4.4, 5, -2.4, 8.8, 1.6, 6.2, Mat("#4A3A5A", "cloth"), rot=(0, 0, 0), key="strap")
    for b in ARMS:
        s = side(b)
        for q in range(3):
            ring(m, b, f"spin_{b[0]}{q}", 7 + q * 2.6, 3.6 + q * .9, Mat(("#C98CFF", "#E6D0FF", "#9B59B6")[q], "glow"), 10, .5, 0, 0, s, glow=True, d=.6)
    return m


def gun_arms():
    """Guns Magic: the rounds are made of magic; six of them turn round the hand like a cylinder."""
    m = flags(worn("guns_magic"))
    for b in ARMS:
        s = side(b)
        m.bone(f"spin_{b[0]}", (s, 8, 0), (0, 0, 0), b, True)
        for q in range(6):
            a = math.radians(q * 60)
            m.box(f"spin_{b[0]}", -.7, -1.6, -.7, 1.4, 2.4, 1.4, Mat("#D9A441", "gold"), rot=(0, q * 60, 0), pivot=(math.sin(a) * 4.4, 0, math.cos(a) * 4.4), key="case")
            m.box(f"spin_{b[0]}", -.5, .8, -.5, 1, 1.3, 1, Mat("#FFF0B8", "glow"), rot=(0, q * 60, 0), pivot=(math.sin(a) * 4.4, 0, math.cos(a) * 4.4), key="tipx", glow=True)
        ring(m, b, f"spin_{b[0]}2", 11.5, 4.4, Mat("#F5B041", "glow"), 12, .6, 0, 0, s, glow=True, d=.6)
    return m


ALL = [fire_arms, water_arms, earth_arms, ice_arms, wind_arms, lightning_arms, water_body, lightning_body, storm_mail, wind_veil, water_mantle, ice_hedgehog, thunder_mantle, poison_arms, iron_arms, iron_scales, shadow_body, light_body, devil_arms, time_arms, embodied_arms, memory_look, crash_arms, star_arms, meteor_body, speed_legs, after_image, rune_arms, link_arms, script_arms, path_body, path_arms, seith_look, card_arms, gravity_arms, staves_look, gun_arms]
