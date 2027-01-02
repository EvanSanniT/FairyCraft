"""Puts the traders' new names into a copy of the Fiore Character Traders jar. Nothing else in it changes: same looks,
same trades, same ids, so placed traders and spawn eggs keep working.

    python rename_traders.py <fiorecast jar> <new jar> [version]
"""
import copy
import json
import re
import sys
import zipfile
from pathlib import Path

NAMES = Path(__file__).resolve().parents[3] / "common/src/main/resources/data/arcaneguilds/trader_names/fiore_traders.json"
LANG = "assets/fiorecast/lang/en_us.json"


def main(source, target, version="1.8.4-nametest"):
    names = json.loads(NAMES.read_text(encoding="utf-8"))
    with zipfile.ZipFile(source) as jar, zipfile.ZipFile(target, "w", zipfile.ZIP_DEFLATED) as new:
        for info in jar.infolist():
            data = jar.read(info)
            if info.filename == LANG:
                lang = json.loads(data.decode("utf-8-sig"))
                for who, one in names.items():
                    assert lang[f"entity.fiorecast.{who}"] in (one["was"], one["name"]), who  # a jar may have some new names already
                    lang[f"entity.fiorecast.{who}"] = one["name"]
                    lang[f"item.fiorecast.{who}_spawn_egg"] = one["name"] + " Spawn Egg"
                data = json.dumps(lang, ensure_ascii=False, indent=2)
            elif info.filename == "META-INF/neoforge.mods.toml":
                data, n = re.subn(rb'(?m)^version="[^"]*"', b'version="' + version.encode() + b'"', data)
                assert n == 1
            new.writestr(copy.copy(info), data)


if __name__ == "__main__":
    main(*sys.argv[1:])
