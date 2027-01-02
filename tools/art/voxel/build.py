"""python3 tools/art/voxel/build.py [preview.jpg]: writes every voxel model and texture; with a path, draws a sheet too."""

import pathlib
import sys

import numpy as np
from PIL import Image

import cast_body
import conjure
import conjure_holder
import conjure_lost
import creatures
import held
import magic_items
import requip
import star_dress
import spirits
import take_over
from voxkit import render, sheet

ZODIAC = "leo aries aquarius taurus cancer virgo libra scorpio sagittarius capricorn gemini pisces".split()
SILVER = "plue lyra horologium crux pyxis caelum ophiuchus".split()
STARS = ("corvus lepus delphinus columba grus lacerta tucana sculptor fornax sagitta triangulum apus norma cygnus draco pegasus orion "
         "perseus cassiopeia andromeda phoenix ursa_minor hydra").split()


ICONS = pathlib.Path(__file__).resolve().parents[3] / "common/src/main/resources/assets/arcaneguilds/textures/gui/requip"


def icon(model):
    """The 24 by 24 K menu picture of an armour: the armour alone, from the front quarter."""
    size = dict(yaw=28, w=240, h=264, px=6)
    shot = render([model], **size)
    empty = render([model], **{**size, "px": .001})      # the backdrop alone, to cut the armour out of it
    alpha = np.where((shot == empty).all(axis=2), 0, 255).astype("uint8")
    img = Image.fromarray(np.dstack([shot, alpha]))
    img = img.crop(img.getbbox())
    img.thumbnail((24, 24), Image.LANCZOS)
    out = Image.new("RGBA", (24, 24))
    out.paste(img, ((24 - img.width) // 2, (24 - img.height) // 2))
    out.save(ICONS / (model.name + ".png"))


# The smallest spirits, drawn bigger than life so nobody loses them in a fight (launch audit, Jan 2 2027).
SEEN = {"apus": 1.17, "columba": 1.3, "corvus": 1.49, "delphinus": 1.16, "lacerta": 1.38, "lepus": 1.18, "plue": 1.19, "pyxis": .87,
        "sagitta": 1.39, "triangulum": 1.09, "tucana": 1.45, "ursa_minor": 1.11}


def all_spirits():
    all_of_them = [getattr(spirits, n)() for n in ZODIAC + SILVER] + [getattr(creatures, n)() for n in STARS]
    for m in all_of_them:
        m.scale = SEEN.get(m.name, m.scale)
    return all_of_them


if __name__ == "__main__":
    groups = {"spirit": all_spirits(), "requip": [f() for f in requip.ALL], "star_dress": [f() for f in star_dress.ALL],
              "take_over": [f() for f in take_over.ALL], "conjure": [f() for f in conjure.ALL + conjure_lost.ALL + conjure_holder.ALL], "cast": [f() for f in cast_body.ALL],
              "held": [f() for f in held.ALL + magic_items.ALL]}
    for folder, ms in groups.items():
        for m in ms:
            m.export(folder)
            if folder == "requip":
                icon(m)
    if len(sys.argv) > 1:
        only = sys.argv[2].split(",")
        W, H, P = (int(v) for v in (sys.argv[3] if len(sys.argv) > 3 else "300,330,6").split(","))
        cells = []
        for folder, ms in groups.items():
            for m in ms:
                if m.name in only or folder in only:
                    figure = [m] if folder in ("spirit", "conjure") or folder == "take_over" and "face" not in m.flags else [requip.dummy("#F2C95A" if folder == "star_dress" else "#B3262B"), m]
                    cells += [(m.name, render(figure, yaw=28, w=W, h=H, px=P)), (m.name + " (back)", render(figure, yaw=205, w=W, h=H, px=P))]
        sheet(cells, int(sys.argv[4]) if len(sys.argv) > 4 else 8, sys.argv[1])
