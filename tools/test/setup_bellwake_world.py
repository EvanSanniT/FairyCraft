"""Prepare a disposable GameTestServer world with the same Bellwake dimension as production."""
import argparse
import json
from pathlib import Path
from zipfile import ZipFile

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("world", type=Path, help="new, empty GameTestServer world directory")
parser.add_argument("resources", type=Path, help="Minecraft 1.21.1 JAR containing the vanilla flat preset")
args = parser.parse_args()
if (args.world / "level.dat").exists():
    parser.error("Choose a fresh test world")
key = "data/minecraft/worldgen/world_preset/flat.json"
with ZipFile(args.resources) as vanilla:
    preset = json.loads(vanilla.read(key))
# The 1.21.1 GameTestServer reads its dimensions exclusively from the flat preset.
dimension = Path(__file__).resolve().parents[2] / "common/src/main/resources/data/arcaneguilds/dimension/bellwake.json"
preset["dimensions"]["arcaneguilds:bellwake"] = json.loads(dimension.read_text())
pack = args.world / "datapacks/bellwake_test"
dest = pack / key
dest.parent.mkdir(parents=True, exist_ok=True)
dest.write_text(json.dumps(preset))
(pack / "pack.mcmeta").write_text(json.dumps({"pack": {"pack_format": 48, "description": "Bellwake GameTest world"}}))
