#!/usr/bin/env python3
"""Preview the whole Sky Bank (island and bank together) with the spirit preview renderer.

    python3 tools/art/bank/preview.py [--angle 0-3] [--scale 4] [--cut Y]   -> build/spirit-preview/bank_all-*.png
--cut is in anchor coordinates (0 = the lawn).
"""
import gzip
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent.parent / "spirit"))
import build_preview as bp  # noqa: E402

ROOT = Path("common/src/main/resources/data/arcaneguilds")
OUT = Path("build/bank-preview")


def main():
    args = sys.argv[1:]
    angle, scale, cut = 0, 4, None
    i = 0
    while i < len(args):
        if args[i] == "--angle":
            angle = int(args[i + 1]); i += 2
        elif args[i] == "--scale":
            scale = int(args[i + 1]); i += 2
        elif args[i] == "--cut":
            cut = int(args[i + 1]); i += 2
        else:
            i += 1
    layout = json.loads((ROOT / "bank" / "layout.json").read_text())
    cells = {}
    for name, b in layout["builds"].items():
        root = bp.read_nbt(ROOT / "structure" / "bank" / f"{name}.nbt")
        pal = root["palette"]
        ox, oy, oz = b["origin"]
        for blk in root["blocks"]:
            x, y, z = blk["pos"]
            st = pal[blk["state"]]
            p = (x + ox, y + oy, z + oz)
            if st["Name"] == "minecraft:air":
                cells.pop(p, None)
            else:
                cells[p] = st
    lo = [min(p[k] for p in cells) for k in range(3)]
    hi = [max(p[k] for p in cells) for k in range(3)]
    pal, index, blocks = [], {}, []
    for p, st in cells.items():
        key = json.dumps(st, sort_keys=True)
        if key not in index:
            index[key] = len(pal)
            pal.append(st)
        blocks.append({"pos": [p[0] - lo[0], p[1] - lo[1], p[2] - lo[2]], "state": index[key]})
    OUT.mkdir(parents=True, exist_ok=True)
    tmp = OUT / "all.nbt"
    sys.path.insert(0, str(Path(__file__).parent))
    import make_bank as mb
    mb.write_nbt(tmp, {"size": [hi[k] - lo[k] + 1 for k in range(3)], "palette": pal, "blocks": blocks,
                       "entities": [], "DataVersion": 3955})
    for k in list(bp.ALIASES):
        pass
    orig = bp.colour

    def colour(name, face):
        ns, path = name.split(":")
        if path.startswith("waxed_"):
            name = ns + ":" + path[len("waxed_"):]
        return orig(name, face)
    bp.colour = colour
    bp.DATA = OUT
    if cut is not None:
        bp.CUT[0] = cut - lo[1]
    img = bp.render("all", angle, scale)
    out = OUT / f"bank_all-{angle}{'' if cut is None else '-cut' + str(cut)}.png"
    img.save(out)
    print("wrote", out, img.size)


if __name__ == "__main__":
    main()
