#!/usr/bin/env python3
"""Step 4.3 + Story Show-Look: original shaded 64x64 player-model outfits for quest givers AND every story
enemy boss, miniboss, and guild soldier group (textures/entity/quest/<look>.png).
Uses real directional shading, folds, hair strands, collar/belt depth and eye highlights (never flat blocks).
Run from the repo root: python3 tools/art/quest_skins.py"""
import os
from PIL import Image

OUT = "common/src/main/resources/assets/arcaneguilds/textures/entity/quest/"


def rgb(h, mul=1.0):
    return tuple(max(0, min(255, int(round(int(h[i:i + 2], 16) * mul)))) for i in (0, 2, 4)) + (255,)


def mix(a, b, t):
    return tuple(max(0, min(255, int(round(a[i] + (b[i] - a[i]) * t)))) for i in range(3)) + (255,)


# Quest givers (original 13) + all story bosses, minibosses & soldier groups (descriptive ids only!)
LOOKS = {
    # look: skin, hair, beard(None), coat, trim, trousers, shoes, extra
    "guild_master":          ("e8c4a0", "d8d8d8", "d8d8d8", "283c78", "e0b040", "283c78", "3a2a1a", "robe"),
    "guild_mage":            ("f0c8a8", "3a2a1a", None,     "2a7a80", "e8e0c8", "2a2a3a", "2a1a10", "coat"),
    "barkeep":               ("e8b898", "7a3a1a", None,     "f0f0e8", "6a3a20", "3a3a4a", "2a1a10", "apron"),
    "townsfolk":             ("f0c8a8", "5a3a1a", None,     "8a5a2a", "c8a070", "4a4a5a", "3a2a1a", "shirt"),
    "ranger":                ("e0b090", "2a2a2a", "2a2a2a", "c8d0d8", "f8f8f8", "5a4a3a", "3a2a1a", "fur"),
    "rune_knight":           ("e8c0a0", "2a2a3a", None,     "9aa4b0", "2a4aa0", "6a7480", "3a3a40", "plate"),
    "village_elder":         ("d8b090", "e8e8e8", "e8e8e8", "3a6a3a", "c8b060", "3a6a3a", "3a2a1a", "robe"),
    "guild_clerk":           ("f0c8a8", "5a3820", None,     "2e4d7a", "e8dcba", "3a3a4a", "2e1e12", "vest"),
    "maid_outfit":           ("f2ccb0", "4a2e22", None,     "2e3440", "f4f4f0", "2e3440", "1e1a1a", "maid"),
    "conductor":             ("e8c0a0", "2a2626", "4a4444", "1f2f54", "d8a840", "242838", "1c1816", "uniform"),
    "sailor":                ("dfb08a", "3b2a1c", None,     "ebe8dc", "2e5e96", "344a62", "3a281c", "sailor"),
    "spirit_herald":         ("f2d4ba", "f0d470", None,     "f2efe6", "e0b848", "e6dfc8", "b08a38", "robe"),
    "prisoner_rags":         ("d8b298", "3c342e", None,     "7c766e", "a88e64", "5a544e", "3c322a", "rags"),

    # --- Daybreak ---
    "mansion_guard":         ("dfb292", "3a2e26", None,     "4c4260", "d4a840", "342e42", "221c18", "plate"),
    "mansion_captain":       ("e0b290", "2c2020", "2c2020", "5c2c44", "e0b840", "2e2432", "221818", "plate"),
    "dukes_hired_guard":     ("e2c4b0", "d4c4ff", None,     "2c3048", "b8a0f0", "222436", "1a1a22", "coat"),
    "southern_wolf":         ("dfb08c", "443228", None,     "4a566e", "b8c4d8", "2e3646", "222026", "coat"),
    "burrowing_duke":        ("ecc09c", "8a6424", "8a6424", "b88c28", "f4e092", "6c4e1c", "3c2814", "robe"),

    # --- Eisenwald / Oshibana / Clover ---
    "eisenwald_grunt":       ("d8b094", "342c38", None,     "2c2a3c", "7a68a8", "242230", "1a1820", "coat"),
    "eisenwald_shadow_mage": ("e4c0a8", "4c2c70", None,     "2c2044", "c084fc", "1e1630", "161222", "robe"),
    "ribbon_mage":           ("f0ccb4", "8c3c6c", None,     "3c2650", "e084d8", "2c1c3c", "22162c", "coat"),
    "storm_reaper":          ("d8c4b8", "1e2434", None,     "263448", "90d8f8", "1c2634", "161c24", "coat"),

    # --- Galuna ---
    "island_warrior":        ("c69c78", "2c3430", None,     "3c6258", "b8e0d0", "2e463e", "242a26", "fur"),
    "cult_raider":           ("d8b498", "3c3040", None,     "443254", "a068cc", "2c2038", "1e1824", "rags"),
    "moon_drip_cultist":     ("e2c0aa", "503864", None,     "382252", "d488f8", "261838", "1c1228", "robe"),
    "rival_ice_mage":        ("f0d4c4", "d8e4f0", None,     "e8eef4", "68c4f8", "3c5474", "243248", "coat"),
    "masked_time_mage":      ("e8c4b0", "2a2238", None,     "28223c", "c888f8", "1c182c", "161220", "robe"),

    # --- Phantom Lord ---
    "phantom_raider":        ("d8b094", "3a3030", None,     "363c52", "8094b8", "262a38", "1c1e24", "coat"),
    "shade_soldier":         ("848ca0", "1e2230", None,     "282e3e", "586888", "1c202c", "14161e", "plate"),
    "water_element_mage":    ("f2d0be", "4894d8", None,     "265894", "90d8f8", "1e3e6a", "182e4c", "robe"),
    "fire_element_mage":     ("ecc4a6", "d85828", None,     "782c24", "f8a840", "441e18", "2a1410", "coat"),
    "wind_element_mage":     ("e8c8b4", "68c87c", None,     "2a6a4c", "b8f0c8", "1e4632", "183224", "coat"),
    "earth_element_mage":    ("d8aa86", "4a3420", "4a3420", "5c422c", "d4a868", "3c2a1c", "281c14", "plate"),
    "iron_dragon_mage":      ("e0b89c", "1e2028", None,     "363c46", "a0b0c4", "242830", "1a1c22", "plate"),
    "phantom_lord_master":   ("e6d0c0", "2a2a38", "2a2a38", "2c3e68", "78b8f0", "1e2a44", "181c28", "robe"),

    # --- Loke ---
    "graveyard_specter":     ("c8d0dc", "3c4c68", None,     "2a3448", "90b8e8", "1e2432", "161a24", "robe"),
    "lion_spirit":           ("f0caa6", "d88828", None,     "4c3224", "f8c848", "2c1e16", "201610", "coat"),

    # --- Tower of Heaven ---
    "tower_warden":          ("d8b498", "32323c", None,     "484e5c", "94a0b8", "303440", "202228", "plate"),
    "blade_assassin":        ("e4c2ac", "303848", None,     "283040", "a8d8f0", "1c222e", "161820", "coat"),
    "towers_holy_mage":      ("f2d2be", "3868d4", None,     "263460", "f4dc80", "1c2444", "161c30", "robe"),

    # --- Battle of Fairy Tail ---
    "green_rune_trickster":  ("f0ccb4", "40a064", None,     "244e3c", "80e8a0", "1c3428", "18261e", "coat"),
    "stone_eye_tactician":   ("ecd0b8", "688894", None,     "3c505c", "c8d8e0", "28363e", "1c242a", "uniform"),
    "soul_puppeteer":        ("f0d4c0", "7040a8", None,     "3c245c", "d4a0f8", "26183a", "1c122a", "robe"),
    "rune_bound_mate":       ("ecc2a4", "6c4430", None,     "3a4864", "74e898", "263042", "1c2028", "coat"),
    "lightning_heir":        ("f0cba4", "f0c83c", None,     "2e3444", "ffe868", "202430", "1a1c22", "fur"),

    # --- Oracion Seis ---
    "dark_guild_brawler":    ("d4a482", "5a2c1c", None,     "583424", "f08030", "382218", "261812", "fur"),
    "speed_outrider":        ("e4c0a4", "4a2e20", None,     "384452", "90d8f0", "242c36", "1a1e24", "coat"),
    "dream_sleeper":         ("e8d0be", "d8d4e8", None,     "4c4068", "c8b8f4", "322a46", "221c30", "robe"),
    "earth_treasure_hunter": ("d8aa86", "5a442c", "5a442c", "5e4c30", "c8b078", "3c301e", "261e14", "fur"),
    "silver_key_thief":      ("f2d2be", "c0c8d8", None,     "3a3c58", "b8d0f8", "26283c", "1c1c28", "coat"),
    "nirvana_master":        ("d6b49e", "26222e", "26222e", "2c243a", "c878f8", "1c1626", "14101c", "robe"),

    # --- Edolas ---
    "royal_army_soldier":    ("e0b89c", "2c3448", None,     "38486c", "d4b054", "263048", "1c2230", "plate"),
    "fairy_hunter":          ("eec4a8", "903048", None,     "442438", "e0a0b8", "2c1824", "20121a", "plate"),

    # --- Tenrou ---
    "guilds_strongest":      ("e0b492", "a85c28", "a85c28", "3c3026", "f0a838", "2a221c", "1e1814", "coat"),
    "purgatory_sorceress":   ("f0d0c0", "241c38", None,     "2e1c44", "b874f8", "1e122e", "160e22", "robe"),
    "purgatory_captain":     ("d8ac8c", "4c2824", "4c2824", "4c2428", "e08048", "30181a", "201214", "plate"),
    "black_flame_god":       ("e8c4b0", "1e1828", None,     "1e1830", "9068e0", "141022", "100c18", "robe"),
    "grimoires_master":      ("dfc2b0", "d8d4dc", "d8d4dc", "282438", "e0c054", "1a1826", "14121c", "robe"),

    # --- X791 ---
    "ogre_bruiser":          ("d4a482", "3c2c24", "3c2c24", "583828", "e88838", "36241a", "241812", "fur"),
    "ogre_collector":        ("e0b494", "4c3224", None,     "4c3c2e", "d49844", "30261e", "201812", "vest"),
    "twilight_ogre_boss":    ("d8a684", "2c1e1c", "2c1e1c", "5a2e20", "f0a438", "381e14", "24140e", "plate"),

    # --- Grand Magic Games ---
    "tiger_champion":        ("f0d0b8", "d8a838", None,     "2e3c5c", "f8c848", "1e263c", "181e2e", "fur"),
    "white_twin_dragon":     ("f2d4be", "e8d478", None,     "e8ecf4", "f8c848", "d0d4e0", "8c7a4c", "coat"),
    "shadow_twin_dragon":    ("e8c8b6", "1e2230", None,     "242838", "6888a8", "181c26", "14161e", "coat"),
    "crimson_duelist":       ("f2d2c0", "b82428", None,     "681c24", "f06858", "3c1418", "241012", "coat"),
    "pandemonium_keeper":    ("c0c4d0", "282030", None,     "342840", "b878f8", "221a2a", "18121e", "plate"),
    "pandemonium_monster":   ("a8b0bc", "2a2e38", None,     "383c48", "7888a8", "242830", "1a1c22", "rags"),
    "raven_cheater":         ("e4c4b2", "2c2444", None,     "241c3c", "9868e8", "181228", "120e1c", "uniform"),
    "dark_future_traveller": ("e6c4b0", "1e1e2c", None,     "1e2030", "a868f8", "141620", "101018", "coat"),

    # --- Sun Village ---
    "treasure_sniper":       ("e4be9c", "4a3420", None,     "3c4854", "68c8f0", "283038", "1c2026", "coat"),
    "frozen_echo":           ("cce4f4", "90d0f4", None,     "4c80b4", "c8f0ff", "34587c", "243c54", "rags"),
    "succubus_warlord":      ("f0ccd0", "682858", None,     "3c1c40", "f078b8", "241228", "1a0e1c", "robe"),
    "demon_of_regression":   ("c89c98", "281c24", "281c24", "341a28", "e85868", "201018", "160c12", "robe"),
    "tomb_raider_chief":     ("dca886", "3c2c20", "3c2c20", "4e3a28", "e0b848", "34261a", "221810", "uniform"),
    "hammer_hunter":         ("d8a482", "5a3420", None,     "4c4034", "d89c40", "302820", "201a14", "plate"),

    # --- Tartaros ---
    "cube_captain":          ("b8a8c0", "281c38", None,     "2e1c3e", "c868f8", "1c1228", "140c1c", "plate"),
    "cube_soldier":          ("a89cb0", "20182c", None,     "261c34", "9050c8", "181222", "120e18", "plate"),
    "face_warden":           ("b8b8c4", "3a3644", None,     "3a3644", "b888d8", "26242e", "1c1a22", "plate"),
    "cube_scout":            ("c0b0c8", "382448", None,     "342048", "e088f8", "221630", "181020", "rags"),
    "venom_serpent_rider":   ("d8c4b0", "682850", None,     "3c2044", "a048d0", "24142c", "180e1e", "coat"),
    "rock_siren":            ("e8d2be", "3c7c94", None,     "385468", "90d8f0", "243644", "1a2630", "robe"),
    "owl_automaton":         ("c8c0a8", "6c5c44", None,     "685844", "d4b068", "44382c", "2c241c", "plate"),
}


def box(px, x, y, w, h, c, shade_y=False):
    for j in range(y, y + h):
        t = (j - y) / max(1, h - 1) if shade_y else 0.0
        col = mix(rgb("ffffff"), c, 0.88 + t * 0.12) if shade_y and t < 0.25 else (
            mix(c, rgb("101018"), (t - 0.55) * 0.38) if shade_y and t > 0.55 else c
        )
        for i in range(x, x + w):
            px[i, j] = col


def part(px, ox, oy, w, h, d, c):
    """Shaded cuboid UV net: bright top, front base, darker sides/back/bottom."""
    top = mix(c, rgb("ffffff"), 0.14)
    bot = mix(c, rgb("0c0c14"), 0.34)
    side = mix(c, rgb("0c0c14"), 0.18)
    back = mix(c, rgb("0c0c14"), 0.25)
    box(px, ox + d, oy, w, d, top)
    box(px, ox + d + w, oy, w, d, bot)
    # right, front, left, back
    box(px, ox, oy + d, d, h, side, True)
    box(px, ox + d, oy + d, w, h, c, True)
    box(px, ox + d + w, oy + d, d, h, side, True)
    box(px, ox + 2 * d + w, oy + d, w, h, back, True)


def skin(look, pal):
    s, hair, beard, coat, trim, legs, shoes, kind = pal
    S, H, C, T, L, F = rgb(s), rgb(hair), rgb(coat), rgb(trim), rgb(legs), rgb(shoes)
    H_hi = mix(H, rgb("ffffff"), 0.20)
    H_lo = mix(H, rgb("0c0c18"), 0.22)
    T_hi = mix(T, rgb("ffffff"), 0.22)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    px = img.load()

    # Head with shaded hair strands & gleaming eyes
    part(px, 0, 0, 8, 8, 8, S)
    box(px, 8, 0, 8, 8, H, True)
    box(px, 10, 1, 2, 6, H_hi)
    box(px, 14, 2, 1, 5, H_lo)
    box(px, 24, 8, 8, 8, H_lo, True)
    box(px, 0, 8, 8, 3, H); box(px, 16, 8, 8, 3, H)
    box(px, 8, 8, 8, 2, H); box(px, 9, 9, 2, 1, H_hi); box(px, 13, 9, 2, 1, H_hi)
    # Eyes (white, dark iris, bright glint)
    eye = (248, 250, 255, 255)
    pupil = (36, 36, 56, 255)
    for ex in (9, 13):
        box(px, ex, 12, 2, 1, eye)
        px[ex + (1 if ex == 9 else 0), 12] = pupil
        px[ex + (0 if ex == 9 else 1), 11] = H_lo
    box(px, 11, 14, 2, 1, mix(S, rgb("9a5048"), 0.65))
    if beard:
        B = rgb(beard)
        box(px, 9, 14, 6, 2, B, True); box(px, 10, 13, 4, 1, B)
        box(px, 11, 14, 2, 1, mix(B, rgb("1a1414"), 0.35))

    # Body, arms, legs with fabric shading
    part(px, 16, 16, 8, 12, 4, C)
    part(px, 40, 16, 4, 12, 4, C)
    part(px, 32, 48, 4, 12, 4, C)
    part(px, 0, 16, 4, 12, 4, L)
    part(px, 16, 48, 4, 12, 4, L)
    # Hands & shaded boots
    for (ox, oy) in ((40, 16), (32, 48)):
        box(px, ox, oy + 13, 16, 3, S, True)
        box(px, ox, oy + 12, 16, 1, T)  # cuffs
    for (ox, oy) in ((0, 16), (16, 48)):
        box(px, ox, oy + 14, 16, 2, F, True)
        box(px, ox, oy + 13, 16, 1, mix(F, rgb("ffffff"), 0.16))

    # Subtle vertical cloth folds on torso front
    box(px, 21, 22, 1, 9, mix(C, rgb("080812"), 0.18))
    box(px, 26, 22, 1, 9, mix(C, rgb("080812"), 0.18))

    # Collar, trim & outfit archetype
    box(px, 20, 20, 8, 1, T_hi)
    if kind in ("robe", "coat", "fur"):
        box(px, 23, 20, 2, 12, T, True)
        box(px, 23, 20, 1, 12, T_hi)
        if kind == "robe":
            part(px, 0, 16, 4, 10, 4, C)
            part(px, 16, 48, 4, 10, 4, C)
            box(px, 4, 29, 4, 1, T); box(px, 20, 61, 4, 1, T)
    if kind == "apron":
        box(px, 21, 25, 6, 7, rgb("6a3a20"), True)
        box(px, 4, 20, 4, 6, rgb("6a3a20")); box(px, 20, 52, 4, 6, rgb("6a3a20"))
    if kind == "fur":
        box(px, 20, 20, 8, 2, T_hi)
        box(px, 44, 20, 4, 2, T_hi); box(px, 36, 52, 4, 2, T_hi)
    if kind == "plate":
        box(px, 21, 21, 6, 10, T, True)
        box(px, 23, 23, 2, 4, rgb("e8ecf4"))
        box(px, 44, 20, 4, 3, mix(C, rgb("ffffff"), 0.25))
        box(px, 36, 52, 4, 3, mix(C, rgb("ffffff"), 0.25))
    if kind == "vest":
        box(px, 20, 20, 8, 12, mix(C, rgb("1a1410"), 0.28), True)
        box(px, 23, 21, 2, 6, rgb("e8dcba"))
        box(px, 21, 24, 2, 2, rgb("d8a840"))
    if kind == "maid":
        box(px, 21, 25, 6, 7, T, True)
        box(px, 22, 20, 4, 2, T_hi)
        box(px, 9, 9, 6, 1, T_hi)
    if kind == "uniform":
        box(px, 23, 20, 2, 12, T, True)
        box(px, 21, 22, 1, 1, T_hi); box(px, 26, 22, 1, 1, T_hi)
        box(px, 8, 9, 8, 1, T_hi)
    if kind == "sailor":
        box(px, 20, 20, 8, 3, T, True)
        box(px, 23, 23, 2, 3, T_hi)
    if kind == "rags":
        box(px, 21, 22, 2, 2, mix(C, rgb("141010"), 0.30))
        box(px, 25, 25, 2, 2, mix(C, rgb("141010"), 0.30))
    # Belt + glowing buckle
    box(px, 20, 27, 8, 1, mix(T, rgb("101014"), 0.35) if kind != "apron" else rgb("3a2a1a"))
    box(px, 23, 27, 2, 1, rgb("f4d468"))
    img.save(OUT + look + ".png")


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for look, pal in LOOKS.items():
        skin(look, pal)
    print("wrote", len(LOOKS), "shaded 64x64 skins")
