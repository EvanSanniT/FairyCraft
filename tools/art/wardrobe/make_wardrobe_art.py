#!/usr/bin/env python3
"""Generates all original Phase 4 step 4.13 Part 1 Wardrobe art, icons, textures,
chunky 3D model cube tables (WardrobeModels.java), and en_us.json lang keys.

Every texture is 100% original pixel art with crisp ink outlines and cel-shaded blocks,
never copying anime frames or other mods.
"""

from __future__ import annotations

import json
import os
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / "common/src/main/resources/assets/arcaneguilds"
GUI_DIR = ASSETS / "textures/gui/wardrobe"
COSMETIC_DIR = ASSETS / "textures/cosmetic"
ENTITY_DIR = ASSETS / "textures/entity/wardrobe"
LANG_FILE = ASSETS / "lang/en_us.json"
MODELS_JAVA = ROOT / "common/src/main/java/com/arcaneguilds/magic/client/WardrobeModels.java"

INK = (26, 23, 33, 255)


def hex_rgba(h: str, alpha: int = 255) -> tuple[int, int, int, int]:
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), alpha)


def shade(col: tuple[int, int, int, int], factor: float) -> tuple[int, int, int, int]:
    return (
        max(0, min(255, int(col[0] * factor))),
        max(0, min(255, int(col[1] * factor))),
        max(0, min(255, int(col[2] * factor))),
        col[3],
    )


def mix(a: tuple[int, int, int, int], b: tuple[int, int, int, int], t: float) -> tuple[int, int, int, int]:
    return (
        int(a[0] * (1 - t) + b[0] * t),
        int(a[1] * (1 - t) + b[1] * t),
        int(a[2] * (1 - t) + b[2] * t),
        255,
    )


# ---------------------------------------------------------------------------
# Cube pack helper for Minecraft 64x64 entity texture boxes (UV unwrap)
# Standard box unwrap at (u, v):
#   top:    (u + d,     v,     w, d)
#   bottom: (u + d + w, v,     w, d)
#   left:   (u,         v + d, d, h)
#   front:  (u + d,     v + d, w, h)
#   right:  (u + d + w, v + d, d, h)
#   back:   (u + 2d + w,v + d, w, h)
# ---------------------------------------------------------------------------


def paint_box_faces(
    img: Image.Image,
    u: int,
    v: int,
    w: int,
    h: int,
    d: int,
    base: tuple[int, int, int, int],
    trim: tuple[int, int, int, int],
    accent: tuple[int, int, int, int],
    pattern: str = "solid",
    band_bottom: bool = False,
    band_top: bool = False,
    clasp_front: bool = False,
) -> None:
    px = img.load()
    iw, ih = img.size

    def put(x: int, y: int, c: tuple[int, int, int, int]) -> None:
        if 0 <= x < iw and 0 <= y < ih:
            px[x, y] = c

    faces = [
        ("top", u + d, v, w, d, 1.12),
        ("bottom", u + d + w, v, w, d, 0.78),
        ("left", u, v + d, d, h, 0.90),
        ("front", u + d, v + d, w, h, 1.00),
        ("right", u + d + w, v + d, d, h, 0.94),
        ("back", u + 2 * d + w, v + d, w, h, 0.96),
    ]
    for fname, fx, fy, fw, fh, light in faces:
        for lx in range(fw):
            for ly in range(fh):
                c = shade(base, light)
                edge = lx == 0 or lx == fw - 1 or ly == 0 or ly == fh - 1
                if edge:
                    c = mix(shade(base, 0.55), INK, 0.65)
                elif pattern == "pleats" and fname in ("front", "back"):
                    if (lx % 3) == 1:
                        c = shade(base, light * 0.86)
                    elif (lx % 3) == 2:
                        c = shade(base, light * 1.07)
                elif pattern == "stars" and fname in ("front", "back"):
                    if (lx * 5 + ly * 7) % 13 == 0:
                        c = accent
                elif pattern == "scales" and fname in ("front", "back"):
                    if ((lx + (ly // 2)) % 3 == 0) and ly > 1:
                        c = shade(trim, light * 0.92)
                elif pattern == "stripe" and fname in ("front", "back"):
                    if lx == fw // 2 or lx == fw // 2 - 1:
                        c = trim
                elif pattern == "tattered" and ly >= fh - 3:
                    if (lx + ly) % 2 == 0:
                        c = INK
                    else:
                        c = accent
                elif pattern == "leaf" and fname in ("front", "back") and ly >= fh - 3:
                    c = accent if (lx % 2 == 0) else trim

                if band_bottom and fh >= 4 and ly in (fh - 2, fh - 3):
                    c = accent if ly == fh - 3 else trim
                if band_top and fh >= 4 and ly in (1, 2):
                    c = trim
                if clasp_front and fname == "front" and abs(lx - fw // 2) <= 1 and abs(ly - fh // 2) <= 1:
                    c = accent
                put(fx + lx, fy + ly, c)


# ---------------------------------------------------------------------------
# Catalog metadata (aligned 1:1 with Wardrobe.java and NAMES-4.13.md)
# ---------------------------------------------------------------------------

CAPES = [
    # (id, title, hint, style, primary, trim, accent, pattern)
    ("cape_travellers_drape", "Traveller's Drape", "Early quest: The Quest Book", "half", "#8C6B4A", "#5C442E", "#C8A679", "pleats"),
    ("cape_scarlet_mantle", "Scarlet Guild Mantle", "Complete 5 guild job-board tasks", "royal", "#B82935", "#E8C466", "#FFF0B0", "pleats"),
    ("cape_frostweave_shawl", "Frostweave Shawl", "Mt. Hakobe quest chapter", "shawl", "#8AC4E8", "#F2F8FC", "#D4F0FF", "pleats"),
    ("cape_moonlit_cloak", "Moonlit Half-Cloak", "Galuna Island quest clear", "half", "#35457A", "#CFE0F8", "#9EC0F8", "stars"),
    ("cape_stormguard_cape", "Stormguard Cape", "Phantom Lord chapter clear", "clasped", "#4B627D", "#D2A44E", "#2C3B4E", "stripe"),
    ("cape_starlight_shroud", "Starlight Shroud", "Loke / Celestial Spirit trial clear", "royal", "#1E2952", "#F0CB62", "#FFF4AE", "stars"),
    ("cape_drakewing_cape", "Drakewing Mantle", "Defeat 5 bosses", "notched", "#9C262E", "#2D2832", "#E87042", "scales"),
    ("cape_tenrou_breeze", "Tenrou Leaf Mantle", "Reach Rank B or clear S-Class trial", "notched", "#3C8A52", "#265734", "#E8C663", "leaf"),
    ("cape_royal_herald", "Royal Herald Cape", "Eisenwald / Edolas royal quest clear", "royal", "#EDE4D2", "#3666B5", "#C83842", "stripe"),
    ("cape_thunderbolt_drape", "Thunderstorm Drape", "Battle of Fairy Tail chapter clear", "half", "#22222C", "#F2C84B", "#FFF090", "stripe"),
    ("cape_obsidian_tattered", "Abyssal Tattered Cloak", "Defeat 10 bosses / Tartaros gate", "tattered", "#383542", "#9E64E8", "#D0A6FF", "tattered"),
    ("cape_grand_banner", "Grand Champion Banner", "Tournament victory (step 4.14; /fc cosmetic give)", "royal", "#F5F3EC", "#D9A638", "#C83232", "stripe"),
]

# Cape style cube specs:
# part ids: 1 = body, 2 = rightArm, 3 = leftArm (so shoulder wraps follow torso smoothly)
# cube = (part, x, y, z, w, h, d, inflate100, u, v, role)
# role: 'upper', 'lower', 'collar', 'pad'
def cape_cubes_for_style(style: str) -> list[tuple[int, int, int, int, int, int, int, int, int, int, str]]:
    if style == "half":
        return [
            (1, -5, -1, -2, 10, 3, 5, 22, 0, 0, "collar"),
            (1, -5, 0, 2, 10, 9, 2, 15, 0, 14, "upper"),
            (1, -6, 9, 3, 9, 9, 1, 12, 0, 30, "lower"),
        ]
    if style == "shawl":
        return [
            (1, -6, -1, -3, 12, 4, 6, 26, 0, 0, "collar"),
            (1, -5, 2, 2, 10, 7, 2, 18, 0, 16, "upper"),
            (1, -4, 8, 2, 8, 5, 2, 14, 0, 30, "lower"),
        ]
    if style == "clasped":
        return [
            (1, -5, -1, -3, 10, 3, 6, 22, 0, 0, "collar"),
            (1, -5, 0, 2, 10, 10, 2, 14, 0, 14, "upper"),
            (1, -5, 10, 3, 10, 9, 1, 10, 0, 30, "lower"),
            (1, -3, 0, -3, 6, 2, 1, 10, 28, 14, "pad"),
        ]
    if style == "notched":
        return [
            (1, -6, -1, -3, 12, 3, 6, 24, 0, 0, "collar"),
            (1, -5, 0, 2, 10, 10, 2, 16, 0, 14, "upper"),
            (1, -5, 10, 3, 4, 9, 1, 10, 0, 30, "lower"),
            (1, 1, 10, 3, 4, 9, 1, 10, 14, 30, "lower"),
        ]
    if style == "tattered":
        return [
            (1, -5, -1, -3, 10, 3, 6, 20, 0, 0, "collar"),
            (1, -5, 0, 2, 10, 10, 2, 14, 0, 14, "upper"),
            (1, -5, 10, 3, 3, 9, 1, 8, 0, 30, "lower"),
            (1, -1, 10, 3, 2, 10, 1, 8, 12, 30, "lower"),
            (1, 2, 10, 3, 3, 8, 1, 8, 22, 30, "lower"),
        ]
    # "royal" full floor-length mantle with shoulder pads
    return [
        (1, -6, -1, -3, 12, 3, 6, 26, 0, 0, "collar"),
        (1, -5, 0, 2, 10, 11, 2, 16, 0, 14, "upper"),
        (1, -6, 11, 3, 12, 9, 1, 12, 0, 31, "lower"),
        (1, -7, -1, -2, 3, 3, 4, 20, 32, 0, "pad"),
        (1, 4, -1, -2, 3, 3, 4, 20, 32, 12, "pad"),
    ]


# Outfits: 12 original chunky 3D outfits (part: 0=head, 1=body, 2=rightArm, 3=leftArm, 4=rightLeg, 5=leftLeg)
OUTFITS = [
    # (id, title, hint, style, primary, secondary, trim, head_feat)
    ("outfit_guild_tunic", "Magnolia Apprentice Tunic", "Join any guild", "tunic", "#EADCC2", "#473B35", "#C8423A", "scarf"),
    ("outfit_alpine_parka", "Alpine Scout Parka", "Mt. Hakobe quest chapter", "parka", "#536B82", "#354150", "#EDEFF2", "hood_rim"),
    ("outfit_festival_haori", "Harvest Festival Haori", "Town festival event (step 4.14; /fc cosmetic give)", "haori", "#F2B233", "#2B3D75", "#FFF5D6", "none"),
    ("outfit_astronomer_coat", "Starwatcher Coat", "Loke quest chapter clear", "greatcoat", "#24345C", "#192038", "#D9A84E", "none"),
    ("outfit_port_buccaneer", "Hargeon Sailor Coat", "Complete 3 guild job-board tasks", "greatcoat", "#264978", "#202A3A", "#F2EBDC", "none"),
    ("outfit_library_scholar", "Archive Scholar Robes", "Unlock 15 spells in Move Dex", "robes", "#477858", "#33483B", "#8C5B38", "none"),
    ("outfit_sandstorm_wrap", "Oasis Nomad Wrap", "Daybreak chapter clear", "tunic", "#D6B47E", "#8A6542", "#C26A38", "scarf"),
    ("outfit_tower_monk", "Sky-Spire Battledress", "Tower of Heaven chapter clear", "martial", "#4C5566", "#2A2E38", "#E0B850", "none"),
    ("outfit_royal_mechanist", "Workshop Mechanist Suit", "Craft an Earth Land vehicle", "parka", "#3A3C42", "#26282E", "#D48844", "goggles"),
    ("outfit_banquet_attire", "Grand Banquet Attire", "Reach Rank A or S", "greatcoat", "#F4EFE4", "#32242A", "#8F2838", "none"),
    ("outfit_nightwatch_cloak", "Shadowed Watch Garb", "Defeat 10 quest bosses", "greatcoat", "#2B2E36", "#1A1D24", "#4FA89C", "hood_rim"),
    ("outfit_saint_vestments", "Grand Mage Vestments", "Reach Prestige III", "vestments", "#F7F4EA", "#D8D4CE", "#E2B448", "crown"),
]


def outfit_cubes_for_style(style: str, head_feat: str) -> list[tuple[int, int, int, int, int, int, int, int, int, int, str]]:
    cubes: list[tuple[int, int, int, int, int, int, int, int, int, int, str]] = [
        # Core jacket/torso + belt
        (1, -4, 0, -2, 8, 12, 4, 34, 0, 0, "torso"),
        (1, -4, 9, -2, 8, 3, 4, 48, 0, 20, "belt"),
        # Chunky sleeves on both arms
        (2, -3, -2, -2, 4, 9, 4, 32, 28, 0, "sleeve"),
        (2, -3, 7, -2, 4, 3, 4, 44, 28, 16, "cuff"),
        (3, -1, -2, -2, 4, 9, 4, 32, 28, 0, "sleeve"),
        (3, -1, 7, -2, 4, 3, 4, 44, 28, 16, "cuff"),
        # Trousers + chunky cuffed boots
        (4, -2, 0, -2, 4, 7, 4, 32, 0, 32, "leg"),
        (4, -2, 7, -2, 4, 5, 4, 46, 28, 32, "boot"),
        (5, -2, 0, -2, 4, 7, 4, 32, 0, 32, "leg"),
        (5, -2, 7, -2, 4, 5, 4, 46, 28, 32, "boot"),
    ]
    if style in ("greatcoat", "robes", "vestments", "haori"):
        # Coat tails / flared lower hem wrapping thighs cleanly
        cubes.append((4, -2, 0, -2, 4, 6, 4, 56, 0, 46, "skirt"))
        cubes.append((5, -2, 0, -2, 4, 6, 4, 56, 0, 46, "skirt"))
    if style in ("parka", "vestments", "martial"):
        # Raised collar / shoulder pads
        cubes.append((1, -5, -1, -3, 10, 3, 6, 24, 28, 46, "collar"))
    if style == "vestments":
        # Woven capelet over back shoulders
        cubes.append((1, -5, 0, 2, 10, 8, 2, 18, 0, 50, "capelet"))
    if head_feat == "scarf":
        cubes.append((1, -5, -1, -3, 10, 3, 6, 30, 28, 46, "accent_collar"))
    elif head_feat == "hood_rim":
        cubes.append((0, -4, -3, -4, 8, 3, 8, 38, 28, 46, "hood"))
    elif head_feat == "goggles":
        cubes.append((0, -4, -6, -5, 8, 3, 2, 22, 28, 46, "goggles"))
    elif head_feat == "crown":
        cubes.append((0, -4, -9, -4, 8, 2, 8, 24, 28, 46, "tiara"))
    return cubes


# Extra metadata matching Wardrobe.java (for lang keys & icons)
MARK_SPOTS = [
    ("right_shoulder", "Right Shoulder", "Canonical shoulder placement"),
    ("left_hand", "Left Hand", "Back of left hand placement"),
    ("back", "Back", "Upper back placement"),
    ("chest", "Chest", "Over left chest placement"),
    ("neck", "Neck", "Collar bone placement"),
    ("thigh", "Thigh", "Outer thigh placement"),
    ("hidden", "Hidden", "Conceal guild mark"),
]

MARK_MOTIFS = [
    ("crest_guild", "Guild Banner Crest", "Uses your guild's colour when in a guild", "#D84B4B", "#F3CE6B"),
    ("crest_winged", "Winged Star Crest", "Default original winged fairy-star crest", "#E87846", "#F4E4BA"),
    ("crest_scales", "Twin Scales Crest", "Earned by joining a guild", "#4CA49B", "#DCEEF2"),
    ("crest_spark", "Lightning Crest", "Earned at Rank C or higher", "#E8B838", "#3E6BC4"),
]

MARK_COLOURS = [
    ("mark_crimson", "Crimson Ink", "Starter mark ink", "#C83232", "#7A1818"),
    ("mark_cobalt", "Cobalt Blue", "Earned by finishing a guild daily job", "#3A72D8", "#1C3B78"),
    ("mark_gold", "Sunlit Gold", "Earned by reaching Rank C", "#E8B838", "#8F6A14"),
    ("mark_emerald", "Verdant Green", "Earned from Tenrou or Hakobe quests", "#3CA05A", "#1B572E"),
    ("mark_violet", "Twilight Violet", "Earned from Phantom Lord chapter clear", "#8A44C8", "#471B70"),
    ("mark_silver", "Astral Silver", "Earned at Prestige I", "#DCE4F0", "#7B8AA4"),
    ("mark_obsidian", "Ink Black", "Earned by defeating a quest boss", "#22202A", "#0E0D14"),
    ("mark_rose", "Blossom Pink", "Earned from Daybreak or Loke quests", "#E86EA0", "#8E2B57"),
]

AURAS = [
    ("aura_default", "School True Colour", "Uses your school's palette", "#8EC8F8", "#4E86D8"),
    ("aura_sunflare", "Sunflare Gold", "Prestige I Second Origin awakening", "#FFE880", "#F0A830"),
    ("aura_astral_cyan", "Astral Mist", "Galuna / Loke star mark milestone", "#D8FFFF", "#58C8F0"),
    ("aura_crimson_ember", "Crimson Flame", "Defeat 3 quest bosses", "#FFCEB8", "#D83A3A"),
    ("aura_royal_violet", "Royal Amethyst", "Phantom Lord / Battle of Fairy Tail clear", "#F4D4FF", "#9A4CE0"),
    ("aura_breeze_jade", "Breeze Jade", "Movement & mastery trials (step 4.14; /fc cosmetic give)", "#E8FFE8", "#52D088"),
    ("aura_starlight_ivory", "Ivory Halo", "Reach Prestige II", "#FFFFFF", "#E6DCC0"),
    ("aura_abyss_plum", "Tartaros Dusk", "Defeat 8 bosses / Tartaros milestone", "#E8B0FF", "#541B72"),
]

TINTS = [
    ("tint_natural", "School Native", "Natural school colour", "#D8DCE6", "#94A0B8"),
    ("tint_warm_amber", "Golden Edge", "Reach Move Level 3 on any spell", "#FFE49E", "#F0BA4E"),
    ("tint_frost_glaze", "Frost Glaze", "Hakobe / Galuna completion", "#D6F4FF", "#8CD6FA"),
    ("tint_rose_spark", "Blossom Sheen", "Complete a guild daily job or party quest", "#FFD0E4", "#E886B0"),
    ("tint_emerald_shine", "Jade Mist", "Complete 3 guild daily jobs", "#C8FFD8", "#6CD692"),
    ("tint_dusk_indigo", "Midnight Ink", "Tower of Heaven / boss defeat milestone", "#B8C4FF", "#6E7EE6"),
]


# ---------------------------------------------------------------------------
# 1. Crest PNG generators (32x32 crisp white tintable shapes + ink outline)
# ---------------------------------------------------------------------------

def make_crest(path: Path, kind: str) -> None:
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = img.load()
    white = (255, 255, 255, 255)
    soft = (232, 232, 238, 255)

    def dot(x: int, y: int, c=white) -> None:
        if 1 <= x < 31 and 1 <= y < 31:
            px[x, y] = c

    if kind in ("crest_winged", "crest_guild"):
        # Original winged fairy-star emblem (left/right swept feathers + slender tail + central star)
        # Central spine & head diamond
        for y in range(6, 25):
            dot(15, y)
            dot(16, y)
        for dx, dy in [(0, -2), (-1, -1), (1, -1), (0, 0), (-1, 1), (1, 1)]:
            dot(15 + dx, 8 + dy, soft)
            dot(16 + dx, 8 + dy, soft)
        # Swept stylized wings (3 tiered feathers on each side)
        for i in range(9):
            dot(14 - i, 12 - i // 2)
            dot(17 + i, 12 - i // 2)
            dot(14 - i, 13 - i // 2, soft)
            dot(17 + i, 13 - i // 2, soft)
        for i in range(7):
            dot(14 - i, 15 - i // 3)
            dot(17 + i, 15 - i // 3)
        for i in range(5):
            dot(14 - i, 18)
            dot(17 + i, 18)
        # Curved tail swirl
        for t in range(5):
            dot(16 + t, 24 + (1 if t in (1, 2) else 0))
        if kind == "crest_guild":
            # Add shield banner frame around central crest
            for y in range(4, 21):
                dot(6, y, soft)
                dot(25, y, soft)
            for x in range(6, 26):
                dot(x, 4, soft)
            for i in range(10):
                dot(6 + i, 21 + i // 2, soft)
                dot(25 - i, 21 + i // 2, soft)
    elif kind == "crest_scales":
        # Twin scales & diamond emblem
        for y in range(4, 27):
            dot(15, y)
            dot(16, y)
        for x in range(6, 26):
            dot(x, 9)
        for bx in (7, 24):
            for k in range(5):
                dot(bx - k, 10 + k, soft)
                dot(bx + k, 10 + k, soft)
            for x in range(bx - 4, bx + 5):
                dot(x, 15)
                dot(x, 16, soft)
        for y in range(19, 24):
            w = 3 - abs(y - 21)
            for x in range(15 - w, 17 + w):
                dot(x, y, soft)
    else:  # crest_spark
        pts = [
            (18, 4), (17, 5), (16, 6), (15, 7), (14, 8), (13, 9), (12, 10), (11, 11),
            (10, 12), (11, 12), (12, 12), (13, 12), (14, 12), (15, 12), (16, 12),
            (17, 12), (18, 12), (19, 12), (20, 12), (21, 12),
            (19, 13), (18, 14), (17, 15), (16, 16), (15, 17), (14, 18), (13, 19), (12, 20), (11, 21),
            (13, 21), (15, 21), (17, 21), (19, 21), (16, 22), (15, 23), (14, 24), (13, 25), (12, 26),
        ]
        for x, y in pts:
            for dx in (0, 1):
                for dy in (0, 1):
                    dot(x + dx, y + dy)

    # Add clean 1px dark outline around non-transparent pixels
    copy = img.copy().load()
    for y in range(32):
        for x in range(32):
            if copy[x, y][3] == 0:
                for ox, oy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                    nx, ny = x + ox, y + oy
                    if 0 <= nx < 32 and 0 <= ny < 32 and copy[nx, ny][3] > 0:
                        px[x, y] = (24, 20, 32, 220)
                        break
    img.save(path)


# ---------------------------------------------------------------------------
# 2. GUI Icons (24x24 pixel art swatches / silhouettes)
# ---------------------------------------------------------------------------

def draw_spot_icon(path: Path, spot_id: str) -> None:
    img = Image.new("RGBA", (24, 24), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    body = (212, 204, 190, 255)
    # Stylized torso silhouette
    d.rectangle([8, 3, 15, 8], fill=body, outline=INK)
    d.rectangle([7, 9, 16, 16], fill=body, outline=INK)
    d.rectangle([4, 9, 6, 16], fill=body, outline=INK)
    d.rectangle([17, 9, 19, 16], fill=body, outline=INK)
    d.rectangle([8, 17, 11, 22], fill=body, outline=INK)
    d.rectangle([12, 17, 15, 22], fill=body, outline=INK)

    mark = (216, 52, 56, 255)
    if spot_id == "right_shoulder":
        d.rectangle([4, 9, 6, 11], fill=mark)
    elif spot_id == "left_hand":
        d.rectangle([17, 14, 19, 16], fill=mark)
    elif spot_id == "back":
        d.rectangle([10, 10, 13, 14], fill=mark)
    elif spot_id == "chest":
        d.rectangle([12, 10, 15, 12], fill=mark)
    elif spot_id == "neck":
        d.rectangle([11, 8, 13, 9], fill=mark)
    elif spot_id == "thigh":
        d.rectangle([8, 18, 10, 20], fill=mark)
    elif spot_id == "hidden":
        d.line([4, 20, 20, 4], fill=(195, 50, 50, 255), width=2)
    img.save(path)


def draw_swatch_icon(path: Path, prim: str, sec: str, ring: bool = False) -> None:
    img = Image.new("RGBA", (24, 24), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c1, c2 = hex_rgba(prim), hex_rgba(sec)
    if ring:
        d.ellipse([3, 3, 20, 20], fill=c2, outline=INK)
        d.ellipse([6, 6, 17, 17], fill=c1)
        d.ellipse([9, 9, 14, 14], fill=(255, 255, 255, 235))
    else:
        d.rounded_rectangle([4, 5, 19, 19], radius=4, fill=c1, outline=INK)
        d.rectangle([6, 13, 17, 17], fill=c2)
        d.rectangle([7, 7, 11, 9], fill=shade(c1, 1.35))
    img.save(path)


def draw_cape_icon(path: Path, prim: str, trim: str, accent: str) -> None:
    img = Image.new("RGBA", (24, 24), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c1, c2, c3 = hex_rgba(prim), hex_rgba(trim), hex_rgba(accent)
    poly = [(7, 4), (16, 4), (19, 20), (4, 20)]
    d.polygon(poly, fill=c1, outline=INK)
    d.rectangle([7, 4, 16, 7], fill=c2, outline=INK)
    d.rectangle([10, 5, 13, 7], fill=c3)
    d.line([(6, 18), (17, 18)], fill=c2, width=2)
    img.save(path)


def draw_outfit_icon(path: Path, prim: str, sec: str, trim: str) -> None:
    img = Image.new("RGBA", (24, 24), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c1, c2, c3 = hex_rgba(prim), hex_rgba(sec), hex_rgba(trim)
    # Torso coat + sleeves + trousers
    d.rectangle([4, 4, 19, 10], fill=c1, outline=INK)
    d.rectangle([7, 4, 16, 15], fill=c1, outline=INK)
    d.rectangle([7, 11, 16, 13], fill=c3)
    d.rectangle([8, 15, 11, 21], fill=c2, outline=INK)
    d.rectangle([12, 15, 15, 21], fill=c2, outline=INK)
    img.save(path)


# ---------------------------------------------------------------------------
# 3. Entity 3D sheets & Cube java file
# ---------------------------------------------------------------------------

def build_cape_texture(path: Path, cid: str, style: str, phex: str, thex: str, ahex: str, pat: str) -> None:
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    p, t, a = hex_rgba(phex), hex_rgba(thex), hex_rgba(ahex)
    for (_, _, _, _, w, h, d, _, u, v, role) in cape_cubes_for_style(style):
        if role == "collar":
            paint_box_faces(img, u, v, w, h, d, t, p, a, "solid", clasp_front=True)
        elif role == "pad":
            paint_box_faces(img, u, v, w, h, d, t, a, p, "solid", band_bottom=True)
        elif role == "upper":
            paint_box_faces(img, u, v, w, h, d, p, t, a, pat, band_top=True)
        else:
            paint_box_faces(img, u, v, w, h, d, p, t, a, pat, band_bottom=True)
    img.save(path)


def build_outfit_texture(path: Path, oid: str, style: str, phex: str, shex: str, thex: str, hf: str) -> None:
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    p, s, t = hex_rgba(phex), hex_rgba(shex), hex_rgba(thex)
    seen_uv: set[tuple[int, int]] = set()
    for (_, _, _, _, w, h, d, _, u, v, role) in outfit_cubes_for_style(style, hf):
        if (u, v) in seen_uv:
            continue
        seen_uv.add((u, v))
        if role == "torso":
            paint_box_faces(img, u, v, w, h, d, p, t, s, "stripe", band_top=True)
        elif role == "belt":
            paint_box_faces(img, u, v, w, h, d, t, s, (255, 226, 130, 255), "solid", clasp_front=True)
        elif role == "sleeve":
            paint_box_faces(img, u, v, w, h, d, p, t, s, "solid", band_top=True)
        elif role in ("cuff", "collar", "capelet"):
            paint_box_faces(img, u, v, w, h, d, t, p, s, "solid", band_bottom=True)
        elif role == "leg":
            paint_box_faces(img, u, v, w, h, d, s, p, t, "solid")
        elif role == "boot":
            paint_box_faces(img, u, v, w, h, d, shade(s, 0.72), t, p, "solid", band_top=True)
        elif role == "skirt":
            paint_box_faces(img, u, v, w, h, d, p, t, s, "pleats", band_bottom=True)
        else:
            paint_box_faces(img, u, v, w, h, d, t, p, (130, 220, 255, 255), "solid", clasp_front=True)
    img.save(path)


def emit_wardrobe_models_java(cape_entries: dict, outfit_entries: dict) -> None:
    lines: list[str] = [
        "package com.arcaneguilds.magic.client;",
        "",
        "import java.util.Map;",
        "",
        "/** Generated by tools/art/wardrobe/make_wardrobe_art.py — chunky 3D cape & outfit cube tables. */",
        "public final class WardrobeModels {",
        "    private WardrobeModels() {}",
        "",
        "    /** Cube rows: {part(0=head,1=body,2=rArm,3=lArm,4=rLeg,5=lLeg), x, y, z, w, h, d, u, v, inflate*100}. */",
        "    public static final Map<String, int[][]> CAPES = Map.ofEntries(",
    ]
    c_items = list(cape_entries.items())
    for i, (cid, cubes) in enumerate(c_items):
        comma = "," if i < len(c_items) - 1 else ""
        lines.append(f'            Map.entry("{cid}", new int[][] {{')
        for part, x, y, z, w, h, d, inf, u, v, _ in cubes:
            lines.append(f"                    {{{part}, {x}, {y}, {z}, {w}, {h}, {d}, {u}, {v}, {inf}}},")
        lines.append(f"            }}){comma}")
    lines.append("    );")
    lines.append("")
    lines.append("    public static final Map<String, int[][]> OUTFITS = Map.ofEntries(")
    o_items = list(outfit_entries.items())
    for i, (oid, cubes) in enumerate(o_items):
        comma = "," if i < len(o_items) - 1 else ""
        lines.append(f'            Map.entry("{oid}", new int[][] {{')
        for part, x, y, z, w, h, d, inf, u, v, _ in cubes:
            lines.append(f"                    {{{part}, {x}, {y}, {z}, {w}, {h}, {d}, {u}, {v}, {inf}}},")
        lines.append(f"            }}){comma}")
    lines.append("    );")
    lines.append("}")
    lines.append("")
    MODELS_JAVA.write_text("\n".join(lines), encoding="utf-8")


def update_lang(entries: list[tuple[str, str, str]]) -> None:
    lang = json.loads(LANG_FILE.read_text(encoding="utf-8"))
    # UI & message keys
    lang.update({
        "tab.arcaneguilds.wardrobe": "Wardrobe",
        "wardrobe.arcaneguilds.subtitle": "Cosmetic looks — earned in-world, zero stats",
        "wardrobe.arcaneguilds.section.mark": "Guild Mark",
        "wardrobe.arcaneguilds.section.capes": "Capes",
        "wardrobe.arcaneguilds.section.outfits": "Outfits",
        "wardrobe.arcaneguilds.section.auras": "Second Origin & Power-Up Aura",
        "wardrobe.arcaneguilds.section.tints": "Spell Trail Tint",
        "wardrobe.arcaneguilds.guild_badge": "Guild: %s",
        "wardrobe.arcaneguilds.guild_solo": "Unbound Mage (original crest)",
        "wardrobe.arcaneguilds.clear": "None",
        "wardrobe.arcaneguilds.locked": "Locked",
        "wardrobe.arcaneguilds.equipped": "Equipped",
        "wardrobe.arcaneguilds.unlocked": "Wardrobe unlocked: %s!",
        "wardrobe.arcaneguilds.part2_teaser": "Titles & Vehicle Paints arrive next (step 4.13 Part 2)",
    })
    for cid, title, hint in entries:
        lang[f"cosmetic.arcaneguilds.{cid}"] = title
        lang[f"cosmetic.arcaneguilds.{cid}.hint"] = hint
    LANG_FILE.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def main() -> None:
    GUI_DIR.mkdir(parents=True, exist_ok=True)
    COSMETIC_DIR.mkdir(parents=True, exist_ok=True)
    ENTITY_DIR.mkdir(parents=True, exist_ok=True)

    lang_entries: list[tuple[str, str, str]] = []
    cape_models: dict[str, list] = {}
    outfit_models: dict[str, list] = {}

    for sid, title, hint in MARK_SPOTS:
        draw_spot_icon(GUI_DIR / f"{sid}.png", sid)
        lang_entries.append((sid, title, hint))

    for mid, title, hint, prim, sec in MARK_MOTIFS:
        make_crest(COSMETIC_DIR / f"{mid}.png", mid)
        # Gui icon copies crest with ink colour accent background badge
        crest = Image.open(COSMETIC_DIR / f"{mid}.png").resize((24, 24), Image.NEAREST)
        badge = Image.new("RGBA", (24, 24), (0, 0, 0, 0))
        bd = ImageDraw.Draw(badge)
        bd.rounded_rectangle([1, 1, 22, 22], radius=4, fill=hex_rgba(sec, 70), outline=hex_rgba(prim))
        badge.alpha_composite(crest)
        badge.save(GUI_DIR / f"{mid}.png")
        lang_entries.append((mid, title, hint))

    for cid, title, hint, prim, sec in MARK_COLOURS:
        draw_swatch_icon(GUI_DIR / f"{cid}.png", prim, sec, ring=False)
        lang_entries.append((cid, title, hint))

    for cid, title, hint, style, prim, trim, acc, pat in CAPES:
        draw_cape_icon(GUI_DIR / f"{cid}.png", prim, trim, acc)
        build_cape_texture(ENTITY_DIR / f"{cid}.png", cid, style, prim, trim, acc, pat)
        cape_models[cid] = cape_cubes_for_style(style)
        lang_entries.append((cid, title, hint))

    for oid, title, hint, style, prim, sec, trim, hf in OUTFITS:
        draw_outfit_icon(GUI_DIR / f"{oid}.png", prim, sec, trim)
        build_outfit_texture(ENTITY_DIR / f"{oid}.png", oid, style, prim, sec, trim, hf)
        outfit_models[oid] = outfit_cubes_for_style(style, hf)
        lang_entries.append((oid, title, hint))

    for aid, title, hint, prim, sec in AURAS:
        draw_swatch_icon(GUI_DIR / f"{aid}.png", prim, sec, ring=True)
        lang_entries.append((aid, title, hint))

    for tid, title, hint, prim, sec in TINTS:
        draw_swatch_icon(GUI_DIR / f"{tid}.png", prim, sec, ring=True)
        lang_entries.append((tid, title, hint))

    emit_wardrobe_models_java(cape_models, outfit_models)
    update_lang(lang_entries)
    print(f"Generated {len(lang_entries)} Wardrobe icons/lang entries, 4 crests, {len(CAPES)} capes, {len(OUTFITS)} outfits.")


if __name__ == "__main__":
    main()
