#!/usr/bin/env python3
"""Generates all 19 original chunky 3D Requip armour models & textures (Step 4.13 Requip revamp).

Every armor_* entry of sword_magic.json gets its own distinct silhouette (wings, skirts,
pauldrons, capes, horns, halos, bracers) in 128x128 cel-shaded pixel art with ink borders,
matching make_set_armour.py raised thicknesses, plus 24x24 GUI icons for the K-menu preview.
"""

from __future__ import annotations

from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / "common/src/main/resources/assets/arcaneguilds"
ENTITY_DIR = ASSETS / "textures/entity/requip"
GUI_DIR = ASSETS / "textures/gui/requip"
OUT_JAVA = ROOT / "common/src/main/java/com/arcaneguilds/magic/client/RequipModels.java"

INK = (20, 18, 28, 255)


def hex_rgba(h: str, alpha: int = 255) -> tuple[int, int, int, int]:
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), alpha)


def hex_int(h: str) -> int:
    return int(h.lstrip("#"), 16)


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


def paint_box(
    img: Image.Image,
    u: int,
    v: int,
    w: int,
    h: int,
    d: int,
    base: tuple[int, int, int, int],
    trim: tuple[int, int, int, int],
    accent: tuple[int, int, int, int],
    role: str,
) -> None:
    px = img.load()
    iw, ih = img.size

    def put(x: int, y: int, c: tuple[int, int, int, int]) -> None:
        if 0 <= x < iw and 0 <= y < ih:
            px[x, y] = c

    faces = [
        ("top", u + d, v, w, d, 1.18),
        ("bottom", u + d + w, v, w, d, 0.72),
        ("left", u, v + d, d, h, 0.88),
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
                    c = mix(shade(base, 0.44), INK, 0.72)
                elif role == "plate":
                    if ly == 1 or ly == fh - 2:
                        c = shade(trim, light)
                    elif fname == "front" and abs(lx - fw // 2) <= 1 and 2 <= ly <= fh - 3:
                        c = shade(accent, light * 1.1)
                elif role == "wings":
                    # Feather/blade ribs across wing faces
                    if (lx + ly) % 3 == 0:
                        c = shade(trim, light * 1.15)
                    if ly >= fh - 2 or lx == fw - 1:
                        c = accent
                elif role == "skirt":
                    if (lx % 2) == 0:
                        c = shade(base, light * 0.85)
                    if ly >= fh - 2:
                        c = trim
                elif role == "cape":
                    if (lx % 3) == 1:
                        c = shade(base, light * 0.82)
                    if ly >= fh - 2:
                        c = accent
                elif role in ("crest", "halo", "spike"):
                    c = shade(accent if (lx + ly) % 2 == 0 else trim, light * 1.12)
                elif role == "emblem":
                    if abs(lx - fw // 2) <= 1 and abs(ly - fh // 2) <= 1:
                        c = accent
                    else:
                        c = shade(trim, light)
                elif role == "trim":
                    c = shade(trim, light)
                put(fx + lx, fy + ly, c)


# All 19 Requip armours from sword_magic.json (canon names & themes, 100% original geometry)
# (slug, style, primary, trim, accent)
REQUIPS = [
    ("armor_heavens_wheel", "valkyrie_wings", "#CFD8E4", "#7C8AA2", "#EEF6FF"),
    ("armor_morning_star", "solar_mantle", "#F5F2E8", "#E0B240", "#FFE97D"),
    ("armor_black_wing", "bat_wings", "#23222C", "#8E96A8", "#C83444"),
    ("armor_flame_empress", "flame_plate", "#B42B28", "#F08B2E", "#FFD966"),
    ("armor_sea_empress", "sea_fins", "#2E7EB8", "#74DFEC", "#FFF2CF"),
    ("armor_lightning_empress", "thunder_halo", "#2A448C", "#F2CE46", "#FFFFAA"),
    ("armor_adamantine", "fortress_siege", "#646E7C", "#A8B6C8", "#4890D0"),
    ("armor_purgatory", "spiked_berserk", "#1D1B22", "#9A2226", "#E84848"),
    ("armor_ataraxia", "angel_blades", "#F7F3E6", "#D9A838", "#FFEF9E"),
    ("armor_nakagami", "shogun_cape", "#A82632", "#E6B43C", "#FFF2B2"),
    ("armor_armadura_fairy", "fairy_ribbons", "#F0AFC2", "#FFFFFF", "#58C87E"),
    ("armor_heart_kreuz", "kreuz_skirt", "#C4CEDB", "#2F5096", "#C8323A"),
    ("armor_piercing", "lancer_asymmetric", "#3C7A58", "#C89844", "#B8F078"),
    ("armor_rabbit", "rabbit_agile", "#E8D5B8", "#B8343E", "#FFF5DF"),
    ("armor_giants", "giant_gauntlets", "#D49B34", "#98282E", "#FFE066"),
    ("armor_wind_god", "wind_feathers", "#2F9086", "#E6F4EC", "#B0FFD8"),
    ("armor_robe_of_yuen", "kimono_obi", "#6E3898", "#E6BA44", "#F8E0FF"),
    ("armor_thousand_arms", "brawler_stacked", "#4D4540", "#B8342E", "#F0A848"),
    ("armor_seduction", "corset_rose", "#A8243E", "#28222C", "#FFA0C0"),
]


# Standard part layout: 0=head, 1=body, 2=rArm, 3=lArm, 4=rLeg, 5=lLeg
# cube: (part, x, y, z, w, h, d, inflate100, u, v, role)
def cubes_for(style: str) -> list[tuple[int, int, int, int, int, int, int, int, int, int, str]]:
    c: list[tuple[int, int, int, int, int, int, int, int, int, int, str]] = [
        # Base chunky cuirass, raised chest emblem, belt + pauldrons + gauntlets + boots
        (1, -4, 0, -2, 8, 12, 4, 80, 0, 0, "plate"),
        (1, -3, 1, -3, 6, 5, 1, 45, 0, 22, "emblem"),
        (1, -4, 9, -2, 8, 3, 4, 110, 0, 32, "trim"),
        (2, -4, -3, -3, 5, 4, 6, 48, 32, 0, "trim"),
        (2, -3, 1, -2, 4, 6, 4, 65, 32, 16, "plate"),
        (2, -3, 7, -2, 4, 3, 4, 85, 32, 32, "trim"),
        (3, -1, -3, -3, 5, 4, 6, 48, 32, 0, "trim"),
        (3, -1, 1, -2, 4, 6, 4, 65, 32, 16, "plate"),
        (3, -1, 7, -2, 4, 3, 4, 85, 32, 32, "trim"),
        (4, -2, 0, -2, 4, 7, 4, 62, 64, 0, "plate"),
        (4, -2, 7, -2, 4, 5, 4, 90, 64, 16, "trim"),
        (5, -2, 0, -2, 4, 7, 4, 62, 64, 0, "plate"),
        (5, -2, 7, -2, 4, 5, 4, 90, 64, 16, "trim"),
    ]

    if style == "valkyrie_wings":
        # Crown circlet + armored skirt + 4 metal back wing blades
        c.extend([
            (0, -4, -8, -4, 8, 2, 8, 70, 0, 50, "crest"),
            (4, -2, 0, -2, 4, 6, 4, 95, 64, 32, "skirt"),
            (5, -2, 0, -2, 4, 6, 4, 95, 64, 32, "skirt"),
            (1, -12, -2, 3, 7, 8, 1, 20, 0, 72, "wings"),
            (1, 5, -2, 3, 7, 8, 1, 20, 0, 72, "wings"),
            (1, -10, 6, 4, 6, 7, 1, 15, 24, 72, "wings"),
            (1, 4, 6, 4, 6, 7, 1, 15, 24, 72, "wings"),
        ])
    elif style == "solar_mantle":
        # Golden halo tiara + sunburst cape + flowing white skirt
        c.extend([
            (0, -5, -10, -4, 10, 3, 8, 55, 0, 50, "halo"),
            (1, -6, 0, 2, 12, 15, 2, 35, 0, 72, "cape"),
            (4, -2, 0, -2, 4, 7, 4, 92, 64, 32, "skirt"),
            (5, -2, 0, -2, 4, 7, 4, 92, 64, 32, "skirt"),
        ])
    elif style == "bat_wings":
        # Large dark spread bat wings + armored skirt + crimson hip waist
        c.extend([
            (0, -4, -8, -4, 8, 3, 8, 65, 0, 50, "crest"),
            (1, -14, -4, 3, 10, 12, 1, 25, 0, 72, "wings"),
            (1, 4, -4, 3, 10, 12, 1, 25, 0, 72, "wings"),
            (4, -2, 0, -2, 4, 6, 4, 95, 64, 32, "skirt"),
            (5, -2, 0, -2, 4, 6, 4, 95, 64, 32, "skirt"),
        ])
    elif style == "flame_plate":
        # Flame crown horns + flared dragon coattail cape + jutting shoulder fins
        c.extend([
            (0, -5, -9, -4, 10, 4, 8, 70, 0, 50, "crest"),
            (1, -6, 1, 2, 12, 16, 2, 35, 0, 72, "cape"),
            (2, -5, -5, -3, 3, 3, 5, 40, 24, 72, "spike"),
            (3, 2, -5, -3, 3, 3, 5, 40, 24, 72, "spike"),
        ])
    elif style == "sea_fins":
        # Pearl tiara + aquatic arm/back fins + flowing sea sash
        c.extend([
            (0, -4, -9, -4, 8, 3, 8, 65, 0, 50, "crest"),
            (1, -9, 0, 3, 5, 11, 1, 20, 0, 72, "wings"),
            (1, 4, 0, 3, 5, 11, 1, 20, 0, 72, "wings"),
            (1, -5, 10, 3, 10, 8, 2, 28, 24, 72, "cape"),
        ])
    elif style == "thunder_halo":
        # Lightning headband + golden ring-halo behind back + split skirt
        c.extend([
            (0, -4, -7, -4, 8, 2, 8, 80, 0, 50, "halo"),
            (1, -9, -4, 3, 18, 3, 2, 25, 0, 72, "halo"),
            (1, -9, -4, 3, 3, 14, 2, 20, 0, 88, "halo"),
            (1, 6, -4, 3, 3, 14, 2, 20, 0, 88, "halo"),
            (4, -2, 0, -2, 4, 7, 4, 92, 64, 32, "skirt"),
            (5, -2, 0, -2, 4, 7, 4, 92, 64, 32, "skirt"),
        ])
    elif style == "fortress_siege":
        # Greathelm + gigantic layered shoulder fortress blocks + forearm shield plates + front tasset
        c.extend([
            (0, -4, -8, -4, 8, 8, 8, 95, 0, 50, "plate"),
            (2, -6, -4, -4, 7, 6, 8, 65, 0, 72, "plate"),
            (3, -1, -4, -4, 7, 6, 8, 65, 0, 72, "plate"),
            (1, -5, 8, -3, 10, 7, 2, 50, 24, 72, "trim"),
        ])
    elif style == "spiked_berserk":
        # Horned skull crest + tall jagged shoulder spikes + dark ragged cloak
        c.extend([
            (0, -5, -10, -4, 10, 4, 8, 70, 0, 50, "spike"),
            (2, -5, -7, -2, 3, 5, 4, 45, 0, 72, "spike"),
            (3, 2, -7, -2, 3, 5, 4, 45, 0, 72, "spike"),
            (1, -6, 0, 2, 12, 17, 2, 38, 24, 72, "cape"),
        ])
    elif style == "angel_blades":
        # Angel crown + 6 golden floating back wing-blades + flowing ballgown skirt
        c.extend([
            (0, -4, -9, -4, 8, 3, 8, 72, 0, 50, "halo"),
            (1, -13, -3, 3, 8, 10, 1, 22, 0, 72, "wings"),
            (1, 5, -3, 3, 8, 10, 1, 22, 0, 72, "wings"),
            (1, -9, 6, 4, 5, 8, 1, 22, 24, 72, "wings"),
            (1, 4, 6, 4, 5, 8, 1, 22, 24, 72, "wings"),
            (4, -2, 0, -2, 4, 8, 4, 105, 64, 32, "skirt"),
            (5, -2, 0, -2, 4, 8, 4, 105, 64, 32, "skirt"),
        ])
    elif style == "shogun_cape":
        # Kabuto crest + wide layered crimson-gold cape + flared ceremonial hakama skirt
        c.extend([
            (0, -5, -10, -4, 10, 4, 8, 75, 0, 50, "crest"),
            (1, -6, -1, 2, 12, 18, 2, 45, 0, 72, "cape"),
            (2, -5, -4, -3, 6, 5, 7, 58, 24, 72, "trim"),
            (3, -1, -4, -3, 6, 5, 7, 58, 24, 72, "trim"),
            (4, -2, 0, -2, 4, 7, 4, 96, 64, 32, "skirt"),
            (5, -2, 0, -2, 4, 7, 4, 96, 64, 32, "skirt"),
        ])
    elif style == "fairy_ribbons":
        # Fairy tiara + shoulder wing crests + twin sweeping ribbon tails behind back
        c.extend([
            (0, -4, -9, -4, 8, 2, 8, 70, 0, 50, "halo"),
            (1, -9, -2, 3, 6, 7, 1, 22, 0, 72, "wings"),
            (1, 3, -2, 3, 6, 7, 1, 22, 0, 72, "wings"),
            (1, -5, 4, 3, 3, 14, 2, 20, 24, 72, "cape"),
            (1, 2, 4, 3, 3, 14, 2, 20, 24, 72, "cape"),
            (4, -2, 0, -2, 4, 6, 4, 92, 64, 32, "skirt"),
            (5, -2, 0, -2, 4, 6, 4, 92, 64, 32, "skirt"),
        ])
    elif style == "kreuz_skirt":
        # Iconic blue pleated battle skirt + slim steel pauldrons + red crest collar
        c.extend([
            (1, -5, -1, -3, 10, 3, 6, 45, 0, 50, "trim"),
            (4, -2, 0, -2, 4, 7, 4, 98, 64, 32, "skirt"),
            (5, -2, 0, -2, 4, 7, 4, 98, 64, 32, "skirt"),
        ])
    elif style == "lancer_asymmetric":
        # Plumed helm + heavy right lance-guard shoulder shield + long side waist guard
        c.extend([
            (0, -2, -11, -3, 4, 4, 7, 45, 0, 50, "crest"),
            (2, -6, -4, -4, 7, 5, 8, 55, 0, 72, "plate"),
            (1, -5, 9, -2, 10, 4, 5, 50, 24, 72, "trim"),
        ])
    elif style == "rabbit_agile":
        # Tall sleek rabbit ears on hood helm + fluttering twin tail-flaps behind
        c.extend([
            (0, -4, -8, -4, 8, 8, 8, 70, 0, 50, "plate"),
            (0, -4, -14, -1, 3, 6, 3, 20, 0, 72, "crest"),
            (0, 1, -14, -1, 3, 6, 3, 20, 0, 72, "crest"),
            (1, -5, 9, 2, 10, 6, 2, 25, 24, 72, "cape"),
        ])
    elif style == "giant_gauntlets":
        # Oversized armored throwing gauntlets + headband crest + heavy belt tassets
        c.extend([
            (0, -4, -7, -4, 8, 2, 8, 80, 0, 50, "crest"),
            (2, -4, 4, -3, 6, 7, 6, 60, 0, 72, "plate"),
            (3, -2, 4, -3, 6, 7, 6, 60, 0, 72, "plate"),
            (1, -5, 8, -3, 10, 5, 6, 45, 24, 72, "trim"),
        ])
    elif style == "wind_feathers":
        # Raised fur/feather shoulder mantle + back feather winglet + wide emerald sash tails
        c.extend([
            (0, -4, -7, -4, 8, 2, 8, 75, 0, 50, "halo"),
            (1, -6, -2, -3, 12, 4, 7, 55, 0, 72, "trim"),
            (1, -8, 1, 3, 16, 8, 2, 28, 24, 72, "wings"),
            (4, -2, 0, -2, 4, 8, 4, 98, 64, 32, "skirt"),
            (5, -2, 0, -2, 4, 8, 4, 98, 64, 32, "skirt"),
        ])
    elif style == "kimono_obi":
        # Wide kimono sleeves + huge back gold obi ribbon bow + kimono skirt
        c.extend([
            (0, -4, -9, -4, 8, 2, 8, 65, 0, 50, "crest"),
            (2, -4, 0, -3, 5, 9, 6, 55, 0, 72, "cape"),
            (3, -1, 0, -3, 5, 9, 6, 55, 0, 72, "cape"),
            (1, -5, 6, 2, 10, 6, 3, 45, 24, 72, "emblem"),
            (4, -2, 0, -2, 4, 8, 4, 95, 64, 32, "skirt"),
            (5, -2, 0, -2, 4, 8, 4, 95, 64, 32, "skirt"),
        ])
    elif style == "brawler_stacked":
        # Stacked multi-arm shoulder/forearm bracers + spiked knuckle guards
        c.extend([
            (0, -4, -7, -4, 8, 2, 8, 75, 0, 50, "crest"),
            (2, -6, -2, -3, 4, 6, 5, 45, 0, 72, "trim"),
            (2, -5, 5, -3, 5, 5, 6, 55, 24, 72, "plate"),
            (3, 2, -2, -3, 4, 6, 5, 45, 0, 72, "trim"),
            (3, 0, 5, -3, 5, 5, 6, 55, 24, 72, "plate"),
        ])
    else:  # corset_rose (Seduction)
        # High collar capelet + rose hair crest + flared crimson duelist bustle skirt
        c.extend([
            (0, -5, -8, -3, 4, 4, 4, 40, 0, 50, "crest"),
            (1, -6, -2, -3, 12, 4, 7, 50, 0, 72, "cape"),
            (1, -5, 9, 2, 10, 8, 3, 42, 24, 72, "skirt"),
            (4, -2, 0, -2, 4, 6, 4, 88, 64, 32, "skirt"),
            (5, -2, 0, -2, 4, 6, 4, 88, 64, 32, "skirt"),
        ])
    return c


def draw_icon(path: Path, phex: str, thex: str, ahex: str, style: str) -> None:
    img = Image.new("RGBA", (24, 24), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    p, t, a = hex_rgba(phex), hex_rgba(thex), hex_rgba(ahex)
    if "wings" in style or "blades" in style:
        d.polygon([(2, 6), (8, 9), (8, 17), (3, 15)], fill=a, outline=INK)
        d.polygon([(21, 6), (15, 9), (15, 17), (20, 15)], fill=a, outline=INK)
    d.rectangle([4, 5, 19, 10], fill=t, outline=INK)
    d.rectangle([7, 4, 16, 16], fill=p, outline=INK)
    d.rectangle([10, 7, 13, 10], fill=a)
    d.rectangle([8, 16, 15, 21], fill=t, outline=INK)
    img.save(path)


def main() -> None:
    ENTITY_DIR.mkdir(parents=True, exist_ok=True)
    GUI_DIR.mkdir(parents=True, exist_ok=True)

    java_lines: list[str] = [
        "package com.arcaneguilds.magic.client;",
        "",
        "import java.util.Map;",
        "",
        "/** Generated by tools/art/armour/make_requip_armour.py — 19 original chunky 3D Requip armour models. */",
        "public final class RequipModels {",
        "    private RequipModels() {}",
        "",
        "    /** Cube rows: {part(0=head,1=body,2=rArm,3=lArm,4=rLeg,5=lLeg), x, y, z, w, h, d, u, v, inflate*100}. */",
        "    public static final Map<String, int[][]> ARMOURS = Map.ofEntries(",
    ]
    colour_lines: list[str] = [
        "    /** Primary and accent RGB tints per Requip armour (used by swap flash & preview). */",
        "    public static final Map<String, int[]> COLOURS = Map.ofEntries(",
    ]

    for idx, (slug, style, phex, thex, ahex) in enumerate(REQUIPS):
        full_id = f"arcaneguilds:{slug}"
        cubes = cubes_for(style)
        img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
        p, t, a = hex_rgba(phex), hex_rgba(thex), hex_rgba(ahex)
        seen_uv: set[tuple[int, int]] = set()
        for _, _, _, _, w, h, d, _, u, v, role in cubes:
            if (u, v) in seen_uv:
                continue
            seen_uv.add((u, v))
            paint_box(img, u, v, w, h, d, p, t, a, role)
        img.save(ENTITY_DIR / f"{slug}.png")
        draw_icon(GUI_DIR / f"{slug}.png", phex, thex, ahex, style)

        comma = "," if idx < len(REQUIPS) - 1 else ""
        java_lines.append(f'            Map.entry("{full_id}", new int[][] {{')
        for part, x, y, z, w, h, d, inf, u, v, _ in cubes:
            java_lines.append(f"                    {{{part}, {x}, {y}, {z}, {w}, {h}, {d}, {u}, {v}, {inf}}},")
        java_lines.append(f"            }}){comma}")
        colour_lines.append(f'            Map.entry("{full_id}", new int[] {{0x{hex_int(phex):06X}, 0x{hex_int(ahex):06X}}}){comma}')

    java_lines.append("    );")
    java_lines.append("")
    java_lines.extend(colour_lines)
    java_lines.append("    );")
    java_lines.append("}")
    java_lines.append("")
    OUT_JAVA.write_text("\n".join(java_lines), encoding="utf-8")
    print(f"Generated {len(REQUIPS)} original Requip 3D armour models, textures, and GUI icons.")


if __name__ == "__main__":
    main()
