#!/usr/bin/env python3
"""Builds the quest landmarks for the shared world: data/arcaneguilds/quest_sites/*.nbt + quest_world/sites.json.

These are the outsides players travel to (a mountain, a station, a tower at sea). The private fights inside them are the
story arenas (quest_arenas/). All builds are original; what makes each place recognisable is noted beside it, from the
Fairy Tail wiki where it says. The builds are in sites_story.py, sites_towns.py, sites_wild.py and sites_training.py; kit.py has the shapes they
share. Run from the repository root:

    python3 tools/art/quest_world/make_sites.py            build everything
    python3 tools/art/quest_world/make_sites.py hakobe     build one and draw it to build/quest-sites/
"""
import json
import multiprocessing
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import sites_story  # noqa: E402
import sites_towns  # noqa: E402
import sites_training  # noqa: E402
import sites_wild  # noqa: E402

ROOT = Path(__file__).resolve().parents[3]
DATA = ROOT / "common/src/main/resources/data/arcaneguilds"
BUILDS = {**sites_story.SITES, **sites_towns.SITES, **sites_wild.SITES, **sites_training.SITES}
ORDER = """
hakobe daybreak eisenwald_station oshibana_line oshibana_station clover_canyon clover_valley galuna_village phantom_lord
spirit_grave akane_resort tower_of_heaven eclipse_gate worth_woodsea nirvana windmill_hall twilight_ogre sky_labyrinth
sun_village councillor_house face_canyon cube_shadow tenrou_airship old_guild_ruins lacrima_mine dragon_grave rune_tower
exceed_lookout dark_guild_hideout moonlit_shrine wizards_crater east_bridge training_grounds west_road
"""                                                                     # as the story visits them
SITES = {name: BUILDS[name] for name in ORDER.split()}


def build(name, draw_it, out):
    s = SITES[name]()
    row = s.save(out)
    if draw_it:
        from preview import draw
        draw(s, ROOT / f"build/quest-sites/{name}.png")
    return name, row, s.check()


def main():
    """No names: rebuild every site. Names: rebuild those and draw them. --draw: rebuild and draw all."""
    names = [a for a in sys.argv[1:] if a != "--draw"]
    want = names or list(SITES)
    out = DATA / "quest_sites"
    out.mkdir(parents=True, exist_ok=True)
    index_file = DATA / "quest_world/sites.json"
    index_file.parent.mkdir(parents=True, exist_ok=True)
    index = json.loads(index_file.read_text()) if index_file.exists() and names else {}
    bad = []
    with multiprocessing.Pool() as pool:
        for name, row, wrong in pool.starmap(build, [(n, bool(sys.argv[1:]), out) for n in want], 1):
            index[name], bad = row, bad + wrong
            print(f"{name:20s} {row['blocks']:7d} blocks {row['size']} {(out / (name + '.nbt')).stat().st_size // 1024} KB")
    index = {k: index[k] for k in SITES if k in index}
    index_file.write_text("{\n" + ",\n".join(f"  {json.dumps(k)}: {json.dumps(v)}" for k, v in index.items()) + "\n}\n")
    for b in bad: print("BAD SPOT", b)
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
