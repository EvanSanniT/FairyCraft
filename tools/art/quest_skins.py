"""Step 4.3: original 64x64 player-model outfits for quest givers (textures/entity/quest/<look>.png).
Run from the repo root: python3 tools/art/quest_skins.py"""
from PIL import Image

OUT = "common/src/main/resources/assets/arcaneguilds/textures/entity/quest/"

def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)

LOOKS = {
    # look: skin, hair, beard(None), coat, trim, trousers, shoes, extra
    "guild_master":  ("e8c4a0", "d8d8d8", "d8d8d8", "283c78", "e0b040", "283c78", "3a2a1a", "robe"),
    "guild_mage":    ("f0c8a8", "3a2a1a", None,     "2a7a80", "e8e0c8", "2a2a3a", "2a1a10", "coat"),
    "barkeep":       ("e8b898", "7a3a1a", None,     "f0f0e8", "6a3a20", "3a3a4a", "2a1a10", "apron"),
    "townsfolk":     ("f0c8a8", "5a3a1a", None,     "8a5a2a", "c8a070", "4a4a5a", "3a2a1a", "shirt"),
    "ranger":        ("e0b090", "2a2a2a", "2a2a2a", "c8d0d8", "f8f8f8", "5a4a3a", "3a2a1a", "fur"),
    "rune_knight":   ("e8c0a0", "2a2a3a", None,     "9aa4b0", "2a4aa0", "6a7480", "3a3a40", "plate"),
    "village_elder": ("d8b090", "e8e8e8", "e8e8e8", "3a6a3a", "c8b060", "3a6a3a", "3a2a1a", "robe"),
}

def box(px, x, y, w, h, c):
    for i in range(x, x + w):
        for j in range(y, y + h):
            px[i, j] = c

def part(px, ox, oy, w, h, d, c):
    """Fills one cuboid's whole UV net (top, bottom, 4 sides) at origin ox, oy."""
    box(px, ox + d, oy, w, d, c)
    box(px, ox + d + w, oy, w, d, c)
    box(px, ox, oy + d, 2 * (w + d), h, c)

def skin(look, pal):
    s, hair, beard, coat, trim, legs, shoes, kind = pal
    S, H, C, T, L, F = rgb(s), rgb(hair), rgb(coat), rgb(trim), rgb(legs), rgb(shoes)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    px = img.load()
    # head
    part(px, 0, 0, 8, 8, 8, S)
    box(px, 8, 0, 8, 8, H)                        # top
    box(px, 24, 8, 8, 8, H)                       # back
    box(px, 0, 8, 8, 3, H); box(px, 16, 8, 8, 3, H)  # sides
    box(px, 8, 8, 8, 2, H)                        # fringe
    eye = (255, 255, 255, 255); pupil = (40, 40, 60, 255)
    for ex in (9, 13):
        box(px, ex, 12, 2, 1, eye); box(px, ex + (1 if ex == 9 else 0), 12, 1, 1, pupil)
    box(px, 11, 14, 2, 1, (150, 90, 80, 255))
    if beard:
        B = rgb(beard)
        box(px, 9, 14, 6, 2, B); box(px, 10, 13, 4, 1, B)
        box(px, 11, 14, 2, 1, (120, 80, 70, 255))
    # body, arms, legs
    part(px, 16, 16, 8, 12, 4, C)                 # body
    part(px, 40, 16, 4, 12, 4, C)                 # right arm
    part(px, 32, 48, 4, 12, 4, C)                 # left arm
    part(px, 0, 16, 4, 12, 4, L)                  # right leg
    part(px, 16, 48, 4, 12, 4, L)                 # left leg
    for (ox, oy) in ((40, 16), (32, 48)):         # hands
        box(px, ox, oy + 4 + 9, 16, 3, S)
    for (ox, oy) in ((0, 16), (16, 48)):          # shoes
        box(px, ox, oy + 4 + 10, 16, 2, F)
    # front details: collar, trim, belt
    box(px, 20, 20, 8, 1, T)
    if kind in ("robe", "coat", "fur"):
        box(px, 23, 20, 2, 12, T)
        if kind == "robe":
            part(px, 0, 16, 4, 10, 4, C); part(px, 16, 48, 4, 10, 4, C)   # robe hem over the legs
            box(px, 4, 30, 4, 1, T); box(px, 20, 62, 4, 1, T)
    if kind == "apron":
        box(px, 21, 25, 6, 7, rgb("6a3a20")); box(px, 4, 20, 4, 6, rgb("6a3a20")); box(px, 20, 52, 4, 6, rgb("6a3a20"))
    if kind == "fur":
        box(px, 20, 20, 8, 2, T); box(px, 44, 20, 4, 2, T); box(px, 36, 52, 4, 2, T)
    if kind == "plate":
        box(px, 21, 21, 6, 10, T)                 # tabard
        box(px, 23, 23, 2, 4, rgb("e8e8f0"))      # rune mark
        box(px, 44, 20, 4, 3, rgb("c0c8d0")); box(px, 36, 52, 4, 3, rgb("c0c8d0"))
    box(px, 20, 27, 8, 1, T if kind != "apron" else rgb("3a2a1a"))
    img.save(OUT + look + ".png")

if __name__ == "__main__":
    import os
    os.makedirs(OUT, exist_ok=True)
    for look, pal in LOOKS.items():
        skin(look, pal)
    print("wrote", len(LOOKS), "quest outfits")
