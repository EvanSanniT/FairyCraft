"""Validate approved pools and compare two static spell_audit.py CSVs. Usage: part8.py BEFORE AFTER."""
import csv
import sys
from collections import Counter
from pathlib import Path

from spell_audit import NS, KIT, read_catalog, audit
from pools_p8 import ADDITIONS, RENAMES, CHESTS, MAGIC, read, slug
from pool_traits import TRAITS


def validate():
    moves, schools = read_catalog()
    chest_ids = {}
    for group in CHESTS:
        table = read(MAGIC.parent / "loot_table/pool_scrolls" / (group + ".json"))
        for entry in table["pools"][0]["entries"]:
            mid = entry["functions"][0]["tag"]["move"]
            assert mid not in chest_ids, mid
            chest_ids[mid] = group
    registered = (KIT / "Part8Presets.java").read_text()
    for sid, school in schools.items():
        ids = school["pool_moves"]
        assert len(ids) == len(set(ids)) and len(ids) >= 30, sid
        for mid in ids:
            assert moves[mid]["school"] == sid, mid
    for name, specs in ADDITIONS.items():
        pool = schools[NS + name]["pool_moves"]
        assert len(pool) == 30 and len(specs) == 12
        for title, canon, _ in specs:
            mid = NS + "pool_p8_" + slug(title)
            m = moves[mid]
            assert mid in pool and m["source"]["canon"] == canon and m["title"] == title, mid
            assert m["fx"]["preset"] == mid and f'"{mid}"' in registered
            assert m["behavior"]["scroll_chest"] == chest_ids[mid]
    for key, (title, _) in RENAMES.items():
        m = moves[NS + key]
        assert m["title"] == title and not m["source"]["canon"], key
    for key, job in TRAITS.items():
        m = moves[NS + key]
        assert "slayer" not in m["school"] and m["behavior"]["technique"] == job
        assert m["fx"]["preset"] == NS + key and f'"{NS}{key}"' in registered
    return schools


def report(names):
    schools = validate()
    old, new = [list(csv.DictReader(Path(name).open(encoding="utf-8"))) for name in names]
    assert len(new) - len(old) == 60
    counts = [Counter(row["school"] for row in rows if "NEAR_COPY" in row["FLAGS"]) for rows in (old, new)]
    flagged = Counter()
    for row in new:
        flags = set(row["FLAGS"].split(";"))
        assert not flags & {"BALANCE_BAND", "REACH", "ELEMENT_SCHOOL"}, row["id"]
        assert not any(flag.startswith("NAME_") for flag in flags), row["id"]
        if "NEAR_COPY" in flags and row["id"] in schools[row["school"]]["pool_moves"]:
            flagged[row["school"]] += 1
    assert all("slayer" in sid for sid in flagged), flagged
    # Separate combat/profile changes from new preset IDs for the reviewer.
    moves, catalog = read_catalog()
    for row in old:
        moves[row["id"]]["fx"]["preset"] = row["base_look"]
    fixed = sum("NEAR_COPY" in row["FLAGS"] for row in audit(moves, catalog, {}))
    print(f"With previous preset IDs restored in memory, {fixed} rows still flag.\n")
    print("| School | Pool size | Before | After | After in pool |")
    print("|---|---:|---:|---:|---:|")
    for sid, school in sorted(schools.items()):
        print(f'| {sid.removeprefix(NS)} | {len(school["pool_moves"])} | {counts[0][sid]} | {counts[1][sid]} | {flagged[sid]} |')
    print(f'| **Total** | | **{counts[0].total()}** | **{counts[1].total()}** | **{flagged.total()}** |')


if __name__ == "__main__":
    report(sys.argv[1:])
