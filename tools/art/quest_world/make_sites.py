#!/usr/bin/env python3
"""Builds the quest landmarks for the shared world: data/arcaneguilds/quest_sites/*.nbt + quest_world/sites.json.

These are the outsides players travel to (a mountain, a station, a tower at sea). The private fights inside them are the
story arenas (quest_arenas/). All builds are original; what makes each place recognisable is noted beside it, from the
Fairy Tail wiki where it says. The builds are in sites_story.py, sites_towns.py, sites_wild.py, sites_training.py, sites_city.py,
sites_outer.py, sites_ring.py, sites_quarters.py and sites_village.py, with what was added later in sites_more.py; kit.py has the shapes they share. Run from the repository root:

    python3 tools/art/quest_world/make_sites.py            build everything
    python3 tools/art/quest_world/make_sites.py hakobe     build one and draw it to build/quest-sites/
"""
import json
import multiprocessing
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import kit  # noqa: E402
import sites_city  # noqa: E402
import sites_more  # noqa: E402
import sites_outer  # noqa: E402
import sites_quarters  # noqa: E402
import sites_ring  # noqa: E402
import sites_story  # noqa: E402
import sites_towns  # noqa: E402
import sites_training  # noqa: E402
import sites_village  # noqa: E402
import sites_wild  # noqa: E402

ROOT = Path(__file__).resolve().parents[3]
DATA = ROOT / "common/src/main/resources/data/arcaneguilds"
BUILDS = {**sites_story.SITES, **sites_towns.SITES, **sites_wild.SITES, **sites_training.SITES, **sites_village.SITES, **sites_quarters.SITES,
          **sites_outer.SITES, **sites_ring.SITES, **sites_city.SITES}
ORDER = """
hakobe daybreak eisenwald_station oshibana_line oshibana_station clover_canyon clover_valley galuna_village phantom_lord
spirit_grave akane_resort tower_of_heaven eclipse_gate worth_woodsea nirvana windmill_hall twilight_ogre sky_labyrinth
sun_village councillor_house face_canyon cube_shadow tenrou_airship old_guild_ruins lacrima_mine dragon_grave rune_tower
exceed_lookout dark_guild_hideout moonlit_shrine wizards_crater east_bridge training_grounds west_road
quest_village story_quarters council_hall
crocus shirotsume hosenka acalypha onibus
malba clover margaret freesia balsam oak
"""                                                                     # as the story visits them
SITES = {name: BUILDS[name] for name in ORDER.split()}
#: The landmarks that also turn up in the wild on dry land, built without their shores. The rest of ORDER turns up at sea
#: as it is, but for the two that only join other places up.
WILD_LAND = """
hakobe daybreak eisenwald_station oshibana_station clover_canyon clover_valley spirit_grave eclipse_gate worth_woodsea
nirvana windmill_hall twilight_ogre sky_labyrinth sun_village councillor_house face_canyon cube_shadow old_guild_ruins
lacrima_mine dragon_grave rune_tower exceed_lookout moonlit_shrine wizards_crater
""".split()

#: Quest givers added at the story's landmarks after these were drawn: no block changes, so no new revision.
PEOPLE = {
    "oshibana_station": [('railford_signal_keeper', -27, 3, 19, 180)],
    "old_guild_ruins": [('old_hall_sweeper', -7, 6, 10, -90)],
    "nirvana": [('walking_city_salvager', -7, 45, 48, -90)],
    "eclipse_gate": [('gate_clocksmith', -7, 5, 1, -90)],
    "sky_labyrinth": [('labyrinth_cartographer', 0, 130, 27, 180)],
    "twilight_ogre": [('reformed_debt_collector', -7, 5, 17, -90)],
    "lacrima_mine": [('lacrima_vale_foreman', -7, 5, -22, -90)],
    "moonlit_shrine": [('moon_shrine_novice', -7, 5, -3, -90)],
    "face_canyon": [('face_canyon_sentinel', -7, 4, 3, -90)],
    "sun_village": [('flame_altar_apprentice', -7, 13, 49, -90)],
    "tenrou_airship": [('airship_deserter', -7, 47, 21, -90)],
    "cube_shadow": [('cube_shore_exorcist', -7, 4, -3, -90)],
    "quest_village": [('duel_reporter', -7, 4, -41, -90)],
}


def build(name, land, draw_it, out):
    kit.LAND = land or name in sites_outer.SITES or name in sites_ring.SITES or name in sites_city.SITES
    s = SITES[name]()
    if name in sites_more.MORE: sites_more.MORE[name](s)
    for who in PEOPLE.get(name, ()): s.person(*who)
    row = s.save(out)
    if name in sites_more.REVISION: row["revision"] = sites_more.REVISION[name]
    if draw_it:
        from preview import draw
        draw(s, ROOT / f"build/quest-sites/{name}{'-wild' if land else ''}.png")
    return name, land, row, s.check()


def main():
    """No names: rebuild every site. Names: rebuild those and draw them. --draw: rebuild and draw all. --wild: only the dry land ones."""
    names = [a for a in sys.argv[1:] if not a.startswith("--")]
    want = names or list(SITES)
    jobs = [(n, True) for n in want if n in WILD_LAND] + ([] if "--wild" in sys.argv else [(n, False) for n in want])
    folder = {False: DATA / "quest_sites", True: DATA / "quest_sites/wild"}
    files = {False: DATA / "quest_world/sites.json", True: DATA / "quest_world/wild_sites.json"}
    for f in (*folder.values(), files[False].parent): f.mkdir(parents=True, exist_ok=True)
    index = {k: json.loads(f.read_text()) if f.exists() else {} for k, f in files.items()}
    bad = []
    with multiprocessing.Pool() as pool:
        for name, land, row, wrong in pool.starmap(build, [(n, land, bool(names) or "--draw" in sys.argv, folder[land]) for n, land in jobs], 1):
            index[land][name], bad = row, bad + [("wild " if land else "") + w for w in wrong]
            print(f"{name:20s} {'wild' if land else '    '} {row['blocks']:7d} blocks {row['size']} {(folder[land] / (name + '.nbt')).stat().st_size // 1024} KB")
    for land, f in files.items():
        rows = {k: index[land][k] for k in SITES if k in index[land] and (not land or k in WILD_LAND)}
        f.write_text("{\n" + ",\n".join(f"  {json.dumps(k)}: {json.dumps(v)}" for k, v in rows.items()) + "\n}\n")
    for b in bad: print("BAD SPOT", b)
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
