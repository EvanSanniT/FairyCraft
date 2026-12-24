"""python3 tools/art/voxel/build.py [preview.jpg]: writes every voxel model and texture; with a path, draws a sheet too."""

import sys

import creatures
import requip
import star_dress
import spirits
from voxkit import render, sheet

ZODIAC = "leo aries aquarius taurus cancer virgo libra scorpio sagittarius capricorn gemini pisces".split()
SILVER = "plue lyra horologium crux pyxis caelum ophiuchus".split()
STARS = ("corvus lepus delphinus columba grus lacerta tucana sculptor fornax sagitta triangulum apus norma cygnus draco pegasus orion "
         "perseus cassiopeia andromeda phoenix ursa_minor hydra").split()


def all_spirits():
    return [getattr(spirits, n)() for n in ZODIAC + SILVER] + [getattr(creatures, n)() for n in STARS]


if __name__ == "__main__":
    groups = {"spirit": all_spirits(), "requip": [f() for f in requip.ALL], "star_dress": [f() for f in star_dress.ALL]}
    for folder, ms in groups.items():
        for m in ms:
            m.export(folder)
    if len(sys.argv) > 1:
        only = sys.argv[2].split(",")
        W, H, P = (int(v) for v in (sys.argv[3] if len(sys.argv) > 3 else "300,330,6").split(","))
        cells = []
        for folder, ms in groups.items():
            for m in ms:
                if m.name in only or folder in only:
                    figure = [m] if folder == "spirit" else [requip.dummy("#F2C95A" if folder == "star_dress" else "#B3262B"), m]
                    cells += [(m.name, render(figure, yaw=28, w=W, h=H, px=P)), (m.name + " (back)", render(figure, yaw=205, w=W, h=H, px=P))]
        sheet(cells, int(sys.argv[4]) if len(sys.argv) > 4 else 8, sys.argv[1])
