"""The Star Climbs: a parkour course round each Zodiac Isle, from a gold plate by the gate to a crown over the isle.

Called from isles.py. Each climb winds round its isle on floating stones in the isle's own colours, with three rest
platforms (the checkpoints), then turns in to the crown. Every jump is tried here with the game's own movement numbers,
run up and all, from a standstill on the stone before it: `reach` says how far that carries, and no jump asks for more
than its climb's share of it. StarClimbTest checks the finished layout again with its own copy of the numbers.
"""
import math
import random
from functools import lru_cache

HALF = .8                                # half a stone, and the .3 a player's feet may hang over its edge


@lru_cache(None)
def reach(run, dy):
    """How far past the edge a sprinting jump carries, after `run` blocks of run-up, landing dy higher (or lower)."""
    best = -1
    for wait in range(1, 24):            # ticks on the ground before the jump
        x = v = 0.0
        for _ in range(wait):
            v += .1274
            x += v
            v *= .546
        if x > run:
            break
        v += .2 + .1274
        y, vy, off = 0.0, .42, x
        for t in range(60):
            x += v
            y += vy
            v = v * (.546 if t == 0 else .91) + .02548
            vy = (vy - .08) * .98
            if vy < 0 and y + vy <= dy <= y:
                best = max(best, x + v * min(1, (y - dy) / -vy) - run)
                break
    return best


def span(a, b, wide_a=0, wide_b=0):
    """(run-up on a, gap to clear) between two stones, along the straight line between their middles."""
    dx, dz = b[0] - a[0], b[2] - a[2]
    d = math.hypot(dx, dz)
    lean = max(abs(dx), abs(dz)) / d
    return 2 * (HALF + wide_a) / lean, d - (2 * HALF + wide_a + wide_b) / lean


def effort(a, b, wide_a=0, wide_b=0):
    """The share of a full sprinting jump this one takes: over 1 can't be made from a standstill."""
    run, gap = span(a, b, wide_a, wide_b)
    far = reach(round(run, 3), b[1] - a[1])
    return 9 if far <= 0 else max(0, gap) / far


# sign: (stones, share of ups, easiest and hardest jump, stone, trim, what hangs under it)
STYLES = {
    "aries": (26, .50, .50, .86, "white_wool", "pink_wool", "cloud"),
    "taurus": (26, .45, .52, .86, "mossy_stone_bricks", "lime_stained_glass", "post"),
    "gemini": (28, .45, .45, .80, "quartz_bricks", "polished_blackstone_bricks", "rod"),
    "cancer": (26, .45, .50, .86, "prismarine_bricks", "dark_prismarine", "drip"),
    "leo": (30, .50, .60, .93, "cut_sandstone", "gold_block", "post"),
    "virgo": (26, .50, .50, .86, "moss_block", "flowering_azalea_leaves", "vine"),
    "libra": (28, .45, .55, .88, "calcite", "gold_block", "chain"),
    "scorpio": (30, .50, .55, .88, "purpur_block", "obsidian", "crystal"),
    "sagittarius": (28, .40, .62, .92, "stripped_birch_wood", "magenta_stained_glass", "rod"),
    "capricorn": (36, .62, .55, .92, "andesite", "snow_block", "post"),
    "aquarius": (28, .45, .55, .88, "prismarine", "cyan_stained_glass", "drip"),
    "pisces": (28, .45, .55, .88, "blue_terracotta", "light_blue_stained_glass", "chain"),
}
RESTS = 3


class Climb:
    def __init__(self, isle):
        self.isle, self.style = isle, STYLES[isle.sid]
        self.stones, self.rests, self.solid = [], [], set()

    def free(self, u, y, v):
        return self.isle.get(u, y, v) is None and (u, y, v) not in self.solid

    def path_clear(self, a, b):
        """Nobody bumps into anything on the way: room for the whole arc of the jump, a player wide."""
        n = 12
        for i in range(n + 1):
            t = i / n
            x, z = a[0] + (b[0] - a[0]) * t, a[2] + (b[2] - a[2]) * t
            for du in (-.3, .3):
                for dv in (-.3, .3):
                    for y in range(max(a[1], b[1]) + 1, max(a[1], b[1]) + 4):
                        if not self.free(round(x + du), y, round(z + dv)):
                            return False
        return True

    def body_of(self, p, rest):
        w = 1 if rest else 0
        return {(p[0] + du, p[1] - dy, p[2] + dv) for du in range(-w, w + 1) for dv in range(-w, w + 1)
                for dy in range(0, 1 if rest else 4) if p[1] - dy > 0}

    def find(self, start):
        for seed in range(400):
            got = self.attempt(start, random.Random(seed * 1000 + self.isle.k))
            if got:
                return
        raise SystemExit(f"no climb found for {self.isle.sid}")

    def attempt(self, start, rng):
        n, ups, lo, hi = self.style[:4]
        self.stones, self.rests, self.solid = [start], [], set()
        rest_at = {round(n * (i + 1) / (RESTS + 1)) for i in range(RESTS)}
        turn = math.atan2(start[2], start[0])
        rising = 0
        for i in range(1, n + 1):
            a, wide = self.stones[-1], 1 if len(self.stones) - 1 in self.rests else 0
            rest, last = i in rest_at, i == n
            left = n - i
            want_r = min(15.6, 11.3 + i * 1.5) if left >= 4 else 4.6 + left * 2.9
            options = []
            for du in range(-6, 7):
                for dv in range(-6, 7):
                    u, v = a[0] + du, a[2] + dv
                    r = math.hypot(u, v)
                    if abs(r - want_r) > 1.5 or max(abs(u), abs(v)) > 17 - (1 if rest else 0):
                        continue
                    on = (turn - math.atan2(v, u) + math.pi) % (2 * math.pi) - math.pi      # always onward, clockwise
                    if on < .04 or on > .9:
                        continue
                    for dy in (0, 1, -1):
                        b = (u, a[1] + dy, v)
                        if b[1] < min(i, 3) or dy < 0 and rng.random() < .8:
                            continue
                        e = effort(a, b, wide, 1 if rest else 0)
                        if not lo <= e <= hi:
                            continue
                        behind = ups * i - rising
                        score = abs(dy - behind) * .8 + rng.random() * 1.6 + abs(r - want_r) * .3
                        options.append((score, b, dy, math.atan2(v, u)))
            for _, b, dy, at in sorted(options):
                body = self.body_of(b, rest)
                if all(self.free(*c) and self.free(c[0], c[1] + 1, c[2]) for c in body) and self.path_clear(a, b) \
                        and all(self.clear_of(b, rest, s) for s in range(len(self.stones))):
                    break
            else:
                return False
            self.stones.append(b)
            self.solid |= body
            if rest:
                self.rests.append(i)
            rising += dy
            turn = at
        top = self.stones[-1]
        self.crown = (0, top[1] + (0 if effort(top, (0, top[1] + 1, 0), 0, 3) > .9 else 1), 0)
        room = [(u, y, v) for u in range(-4, 5) for v in range(-4, 5) if math.hypot(u, v) <= 3.2 for y in range(self.crown[1] - 3, self.crown[1] + 4)]
        return effort(top, self.crown, 0, 2.5) <= .9 and top[1] >= n * ups - 3 and self.crown[1] <= 29 and all(self.free(*c) for c in room)

    def clear_of(self, b, rest, s):
        """A new stone never sits in the way of a jump already made: four blocks over it, or well beside it."""
        o = self.stones[s]
        return s >= len(self.stones) - 1 or max(abs(o[0] - b[0]), abs(o[2] - b[2])) > 1 + rest + (s in self.rests) or abs(o[1] - b[1]) >= 8

    def build(self, start):
        self.find(start)
        put, isle = self.isle.put, self.isle
        stone, trim, hang = self.style[4:]
        put(start[0], start[1], start[2], "gold_block")
        for i, (u, y, v) in enumerate(self.stones[1:], 1):
            if i in self.rests:
                for du in range(-1, 2):
                    for dv in range(-1, 2):
                        corner = du and dv
                        put(u + du, y, v + dv, isle.glass + "_stained_glass" if corner else "quartz_bricks")
                        if corner:
                            put(u + du, y - 1, v + dv, "end_rod", facing="down")
                put(u, y, v, "gold_block")
                put(u, y - 1, v, "sea_lantern")
                put(u, y - 2, v, "amethyst_cluster", facing="down", waterlogged=False)
                continue
            mat = trim if i % 3 == 0 else stone
            put(u, y, v, mat, **({"axis": "y"} if mat.endswith("wood") else {}))
            self.hang(hang, u, y, v, i, stone, trim)
        cu, cy, cv = self.crown
        for du in range(-3, 4):
            for dv in range(-3, 4):
                r = math.hypot(du, dv)
                if r <= 3.2:
                    put(du, cy, dv, "gold_block" if r < .5 or r > 2.7 else isle.glass + "_stained_glass" if (du == 0 or dv == 0 or abs(du) == abs(dv)) else "smooth_quartz")
                if r <= 2.3:
                    put(du, cy - 1, dv, "sea_lantern" if r < 1.1 else "quartz_bricks")
                if r <= 1.1:
                    put(du, cy - 2, dv, "amethyst_block")
        put(0, cy - 3, 0, "amethyst_cluster", facing="down", waterlogged=False)
        for k in range(32):                                   # a gold ring standing over the crown, round a hanging star
            a = math.radians(k * 11.25)
            u, y = round(4.4 * math.cos(a)), cy + 3 + round(4.4 * math.sin(a))
            if y > cy + 2 and y <= 35:
                put(u, y, 0, "gold_block" if k % 2 else isle.glass + "_stained_glass")
        if cy + 6 <= 35:
            put(0, cy + 6, 0, "chain", axis="y", waterlogged=False)
            put(0, cy + 5, 0, "sea_lantern")

    def hang(self, kind, u, y, v, i, stone, trim):
        put = self.isle.put
        if kind == "cloud":
            put(u, y - 1, v, "white_stained_glass")
        elif kind == "post":
            for d in range(1, 2 + i % 3):
                put(u, y - d, v, stone)
        elif kind == "rod":
            put(u, y - 1, v, "end_rod", facing="down")
        elif kind == "drip":
            put(u, y - 1, v, "sea_lantern")
            put(u, y - 2, v, "light_blue_stained_glass_pane", waterlogged=False)
        elif kind == "vine":
            put(u, y - 1, v, "rooted_dirt")
            put(u, y - 2, v, "hanging_roots", waterlogged=False)
        elif kind == "chain":
            put(u, y - 1, v, "chain", axis="y", waterlogged=False)
            put(u, y - 2, v, "lantern", hanging=True, waterlogged=False)
        elif kind == "crystal":
            put(u, y - 1, v, "amethyst_block" if i % 2 else "crying_obsidian")
            put(u, y - 2, v, "amethyst_cluster", facing="down", waterlogged=False)

    def spots(self):
        """The feet of everyone who stands on the plate, the stones, the rests and the crown."""
        out = {"climb_start": self.stones[0], "climb_top": self.crown}
        for i, s in enumerate(self.stones[1:], 1):
            out[f"climb_{i}"] = s
        for j, i in enumerate(self.rests, 1):
            out[f"rest_{j}"] = self.stones[i]
        return {k: (u, y + 1, v) for k, (u, y, v) in out.items()}
