#!/usr/bin/env python3
"""
Renders numbered contact sheets showing EVERY story boss/miniboss skin (rendered on the player silhouette
from its exact shaded 64x64 texture) and EVERY towering custom StoryBeast model next to a 1.8-block player
stand-in, saved to docs/magic/media/story-show/bosses_sheet_*.png.
"""
from __future__ import annotations
import json
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
SKIN_DIR = ROOT / "common/src/main/resources/assets/arcaneguilds/textures/entity/quest"
QDIR = ROOT / "common/src/main/resources/data/arcaneguilds/quests"
OUT_DIR = ROOT / "docs/magic/media/story-show"


def paste_skin_front(canvas: Image.Image, skin: Image.Image, x: int, bottom_y: int, scale: int = 3):
    def crop_paste(uv, dx, dy):
        part = skin.crop(uv).resize(((uv[2] - uv[0]) * scale, (uv[3] - uv[1]) * scale), Image.NEAREST)
        canvas.paste(part, (x + dx * scale, bottom_y - 32 * scale + dy * scale), part)

    crop_paste((8, 8, 16, 16), -4, 0)     # head
    crop_paste((20, 20, 28, 32), -4, 8)   # torso
    crop_paste((44, 20, 48, 32), -8, 8)   # right arm
    crop_paste((36, 52, 40, 64), 4, 8)    # left arm
    crop_paste((4, 20, 8, 32), -4, 20)    # right leg
    crop_paste((20, 52, 24, 64), 0, 20)   # left leg


def draw_player_standin(draw: ImageDraw.ImageDraw, x: int, bottom_y: int, px_per_block: int = 16):
    h = int(1.8 * px_per_block)
    draw.rectangle([x - 4, bottom_y - h, x + 4, bottom_y], fill=(120, 130, 148), outline=(220, 224, 232))
    draw.rectangle([x - 3, bottom_y - h, x + 3, bottom_y - int(h * 0.72)], fill=(214, 186, 158))
    draw.text((x - 16, bottom_y + 2), "Player", fill=(180, 190, 204))


def draw_beast_silhouette(draw: ImageDraw.ImageDraw, kind: str, x: int, bottom_y: int, ppb: int = 16):
    def r(x0, y0, x1, y1, col):
        draw.rectangle([x + int(x0 * ppb), bottom_y - int(y1 * ppb), x + int(x1 * ppb), bottom_y - int(y0 * ppb)],
                       fill=col, outline=(24, 24, 32))

    if kind in ("snow_vulcan", "white_fur_alpha", "hakobe_ape_king"):
        s = 1.55 if kind == "hakobe_ape_king" else (1.25 if kind == "white_fur_alpha" else 1.0)
        fur = (218, 226, 238) if kind != "white_fur_alpha" else (204, 228, 248)
        r(-0.45 * s, 0, -0.1 * s, 0.85 * s, fur); r(0.1 * s, 0, 0.45 * s, 0.85 * s, fur)
        r(-0.62 * s, 0.8 * s, 0.62 * s, 1.9 * s, fur)
        r(-0.98 * s, 0.55 * s, -0.62 * s, 1.82 * s, fur); r(0.62 * s, 0.55 * s, 0.98 * s, 1.82 * s, fur)
        r(-0.34 * s, 1.85 * s, 0.34 * s, 2.42 * s, (118, 126, 146))
        if kind != "snow_vulcan":
            r(-0.42 * s, 2.4 * s, -0.24 * s, 2.86 * s, (244, 232, 198))
            r(0.24 * s, 2.4 * s, 0.42 * s, 2.86 * s, (244, 232, 198))
        r(-0.22 * s, 2.08 * s, -0.1 * s, 2.18 * s, (255, 220, 72))
        r(0.1 * s, 2.08 * s, 0.22 * s, 2.18 * s, (255, 220, 72))
    elif kind == "lullaby_demon":
        r(-0.35, 0, 0.35, 2.2, (68, 52, 46))
        r(-0.85, 2.0, 0.85, 3.6, (68, 52, 46))
        for ry in (2.2, 2.6, 3.0, 3.35):
            r(-0.92, ry, 0.92, ry + 0.14, (216, 204, 184))
        r(-1.95, 1.4, -0.85, 3.4, (68, 52, 46)); r(0.85, 1.4, 1.95, 3.4, (68, 52, 46))
        r(-0.52, 3.6, 0.52, 4.75, (216, 204, 184))
        r(-0.78, 4.6, -0.44, 5.45, (68, 52, 46)); r(0.44, 4.6, 0.78, 5.45, (68, 52, 46))
        r(-0.3, 4.15, -0.12, 4.35, (255, 58, 72)); r(0.12, 4.15, 0.3, 4.35, (255, 58, 72)); r(-0.1, 4.44, 0.1, 4.62, (255, 58, 72))
    elif kind == "ice_demon":
        r(-0.68, 0, -0.16, 1.4, (76, 98, 128)); r(0.16, 0, 0.68, 1.4, (76, 98, 128))
        r(-1.1, 1.35, 1.1, 3.45, (76, 98, 128))
        r(-1.45, 2.55, -0.85, 3.75, (138, 212, 252)); r(0.85, 2.55, 1.45, 3.75, (138, 212, 252))
        r(-0.48, 3.4, 0.48, 4.35, (76, 98, 128))
        r(-0.78, 4.15, -0.38, 5.1, (138, 212, 252)); r(0.38, 4.15, 0.78, 5.1, (138, 212, 252))
        r(-0.28, 3.85, -0.1, 4.02, (140, 250, 255)); r(0.1, 3.85, 0.28, 4.02, (140, 250, 255))
    elif kind == "giant_temple_rat":
        r(-1.45, 1.3, 1.45, 1.75, (44, 108, 118))
        r(-0.7, 0.75, 0.7, 1.85, (58, 198, 192))
        r(-0.78, 1.75, -0.28, 2.35, (148, 224, 218)); r(0.28, 1.75, 0.78, 2.35, (148, 224, 218))
        r(-0.32, 1.38, -0.14, 1.54, (255, 200, 56)); r(0.14, 1.38, 0.32, 1.54, (255, 200, 56))
    elif kind == "eclipse_dragon":
        r(-2.6, 2.3, 2.6, 3.4, (112, 184, 248))
        r(-0.9, 0, -0.4, 1.75, (196, 224, 246)); r(0.4, 0, 0.9, 1.75, (196, 224, 246))
        r(-1.1, 1.65, 1.1, 3.15, (196, 224, 246))
        r(-0.6, 2.8, 0.6, 4.4, (196, 224, 246))
        r(-0.68, 4.15, 0.68, 5.1, (112, 184, 248))
        r(-0.88, 4.95, -0.52, 5.65, (112, 184, 248)); r(0.52, 4.95, 0.88, 5.65, (112, 184, 248))
        r(-0.4, 4.55, -0.16, 4.76, (255, 196, 62)); r(0.16, 4.55, 0.4, 4.76, (255, 196, 62))
    else:  # dorma_anim
        r(-0.82, 0, -0.18, 1.5, (52, 58, 72)); r(0.18, 0, 0.82, 1.5, (52, 58, 72))
        r(-1.25, 1.45, 1.25, 3.65, (52, 58, 72))
        r(-0.55, 2.15, 0.55, 2.65, (72, 232, 255))
        r(-1.75, 2.55, -1.15, 3.9, (148, 158, 174)); r(1.15, 2.55, 1.75, 3.9, (148, 158, 174))
        r(-0.56, 3.6, 0.56, 4.65, (52, 58, 72))
        r(-0.34, 4.05, 0.34, 4.24, (72, 232, 255))


def main():
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    # Sheet 1: All 8 custom low-poly beasts, demons & dragons next to a 1.8-block player stand-in
    beasts = ["snow_vulcan", "white_fur_alpha", "hakobe_ape_king", "giant_temple_rat",
              "lullaby_demon", "ice_demon", "eclipse_dragon", "dorma_anim"]
    sw, sh = 900, 360
    s1 = Image.new("RGB", (sw, sh), (26, 24, 34))
    d1 = ImageDraw.Draw(s1)
    d1.text((12, 8), "Story Beasts, Demons & Dragons vs 1.8-block Player (Sheet 1)", fill=(244, 224, 178))
    cols = 4
    for i, kind in enumerate(beasts):
        r, c = divmod(i, cols)
        cx = 115 + c * 220
        by = 165 + r * 165
        d1.line([cx - 95, by, cx + 95, by], fill=(70, 68, 86))
        draw_player_standin(d1, cx - 58, by, 18)
        draw_beast_silhouette(d1, kind, cx + 18, by, 18)
        d1.text((cx - 86, by + 16), f"{i + 1}. {kind}", fill=(230, 232, 240))
    out1 = OUT_DIR / "bosses_sheet_1_beasts.png"
    s1.save(out1)
    print(f"wrote {out1}")

    # Collect unique boss/miniboss mage skins from story quests
    boss_skins = []
    seen = set()
    for p in sorted(QDIR.glob("*.json")):
        d = json.loads(p.read_text(encoding="utf-8"))
        if d.get("kind") != "story":
            continue
        for q in d["quests"]:
            for t in q["tasks"]:
                if t.get("type") == "defeat" and t.get("target") == "arcaneguilds:story_mage":
                    look = t.get("look", "")
                    if look and look not in seen and t.get("role") in ("boss", "miniboss"):
                        seen.add(look)
                        boss_skins.append((t.get("name", look), look, t.get("extra", "")))

    cols, rows = 6, 4
    tw, th = 148, 132
    per_sheet = cols * rows
    for si in range(0, len(boss_skins), per_sheet):
        chunk = boss_skins[si:si + per_sheet]
        num = si // per_sheet + 2
        img = Image.new("RGB", (cols * tw + 16, rows * th + 40), (26, 24, 34))
        dr = ImageDraw.Draw(img)
        dr.text((12, 8), f"Story Bosses & Minibosses — Shaded 64x64 Skins vs Player (Sheet {num})", fill=(244, 224, 178))
        for idx, (name, look, extra) in enumerate(chunk):
            r, c = divmod(idx, cols)
            bx = 8 + c * tw + tw // 2
            by = 34 + r * th + 100
            dr.line([bx - 64, by, bx + 64, by], fill=(70, 68, 86))
            draw_player_standin(dr, bx - 36, by, 28)
            sp = SKIN_DIR / f"{look}.png"
            if sp.exists():
                paste_skin_front(img, Image.open(sp).convert("RGBA"), bx + 20, by, 2)
            label = f"{si + idx + 1}. {name[:19]}"
            dr.text((bx - 68, by + 12), label, fill=(228, 230, 238))
            if extra:
                dr.text((bx - 68, by + 23), f"[{extra}]", fill=(180, 168, 220))
        out = OUT_DIR / f"bosses_sheet_{num}.png"
        img.save(out)
        print(f"wrote {out} ({len(chunk)} bosses)")


if __name__ == "__main__":
    main()
