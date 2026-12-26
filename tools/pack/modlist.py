#!/usr/bin/env python3
"""Single source for the extra mods in the FairyCraft CurseForge pack and server ZIP.

Reads pack/mods.json and
  validate                         checks the file
  manifest-files                   prints the CurseForge manifest "files" array
  check-library <fileName>         checks that this jar is some mod's serverJar (its version matches gradle.properties)
  bundled-paths                    prints the paths of the jars we ship ourselves (pack/bundled/)
  bundled-globs                    prints a file pattern per bundled mod, to replace older versions
  server-list                      prints mods/required-mods.txt for the server ZIP
  check <curseforge.zip> <server.zip>
                                   checks shared mods and ensures client-only mods stay out of the server ZIP
Standard library only. Run with python3 -I.
"""
import json
import sys
import urllib.parse
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
REQUIRED_LIST = "mods/required-mods.txt"


def plain_jar(name, where):
    if not isinstance(name, str) or not name.endswith(".jar") or "/" in name or "\\" in name or name.startswith("."):
        raise SystemExit(f"{where}: fileName must be a plain .jar name")


def load_bundled(path=ROOT / "pack" / "mods.json"):
    """Mods we may ship ourselves (Evan's own): pack/bundled/<fileName>, put in both ZIPs."""
    data = json.loads(Path(path).read_text(encoding="utf-8"))
    mods = data.get("bundled", [])
    if not isinstance(mods, list):
        raise SystemExit("pack/mods.json: 'bundled' must be a list")
    for i, m in enumerate(mods):
        where = f"pack/mods.json bundled[{i}]"
        if not isinstance(m.get("name"), str):
            raise SystemExit(f"{where}: 'name' must be a str")
        plain_jar(m.get("fileName"), where)
        if "-" not in m["fileName"]:
            raise SystemExit(f"{where}: fileName must look like <mod>-<version>.jar")
        if not (ROOT / "pack" / "bundled" / m["fileName"]).is_file():
            raise SystemExit(f"{where}: pack/bundled/{m['fileName']} is missing")
    return mods


def glob_for(name):
    return name[:name.rindex("-")] + "-*.jar"


def load(path=ROOT / "pack" / "mods.json"):
    data = json.loads(Path(path).read_text(encoding="utf-8"))
    mods = data.get("curseforge")
    if not isinstance(mods, list):
        raise SystemExit("pack/mods.json: 'curseforge' must be a list")
    seen = set()
    for i, m in enumerate(mods):
        where = f"pack/mods.json curseforge[{i}]"
        for key, kind in (("name", str), ("projectID", int), ("fileID", int), ("fileName", str)):
            if not isinstance(m.get(key), kind) or isinstance(m.get(key), bool):
                raise SystemExit(f"{where}: '{key}' must be a {kind.__name__}")
        if not isinstance(m.get('clientOnly', False), bool):
            raise SystemExit(f"{where}: 'clientOnly' must be a bool")
        plain_jar(m["fileName"], where)
        if "serverJar" in m:
            plain_jar(m["serverJar"], where)
        if m["projectID"] in seen:
            raise SystemExit(f"{where}: projectID {m['projectID']} is listed twice")
        seen.add(m["projectID"])
    return mods


def cdn_url(m):
    # Quoted: a name with spaces or [brackets] (Dungeons and Taverns) is no valid address as it stands, and curl gives up.
    fid = str(m["fileID"])
    return f"https://mediafilez.forgecdn.net/files/{int(fid[:-3])}/{int(fid[-3:])}/{urllib.parse.quote(m['fileName'])}"


def manifest_files(mods):
    return [{"projectID": m["projectID"], "fileID": m["fileID"], "required": True} for m in mods]


def server_list(mods):
    lines = ["# Mods the server needs that FairyCraft may not bundle. fetch-mods.sh / fetch-mods.ps1",
             "# downloads each missing one into mods/ (the start scripts run it). Format: file<TAB>url"]
    lines += [f"{m['fileName']}\t{cdn_url(m)}" for m in mods]
    return "\n".join(lines) + "\n"


def jars(names, prefix):
    return {n[len(prefix):] for n in names
            if n.startswith(prefix) and n.endswith(".jar") and "/" not in n[len(prefix):]}


def check(client_zip, server_zip, mods, bundled=()):
    by_ids = {(m["projectID"], m["fileID"]): m["fileName"] for m in mods}
    client_only = {m["fileName"] for m in mods if m.get("clientOnly", False)}
    # The same mod under the name its jar has inside the server ZIP.
    server_names = {m["serverJar"]: m["fileName"] for m in mods if "serverJar" in m}
    problems = []
    with zipfile.ZipFile(client_zip) as z:
        manifest = json.loads(z.read("manifest.json"))
        client = jars(z.namelist(), manifest.get("overrides", "overrides") + "/mods/")
        for f in manifest.get("files", []):
            key = (f.get("projectID"), f.get("fileID"))
            if key not in by_ids:
                problems.append(f"pack manifest lists {key}, which pack/mods.json does not")
            else:
                client.add(by_ids[key])
    with zipfile.ZipFile(server_zip) as z:
        names = z.namelist()
        server = {server_names.get(n, n) for n in jars(names, "mods/")}
        if REQUIRED_LIST in names:
            for line in z.read(REQUIRED_LIST).decode("utf-8").splitlines():
                if line.strip() and not line.startswith("#"):
                    server.add(line.split("\t")[0])
    expected = {m["fileName"] for m in mods} | {m["fileName"] for m in bundled}
    for name in sorted(expected - client):
        problems.append(f"pack is missing {name} from pack/mods.json")
    for name in sorted(expected - client_only - server):
        problems.append(f"server is missing {name} from pack/mods.json")
    for name in sorted(client - server - client_only):
        problems.append(f"only the pack has {name}")
    for name in sorted(server - client):
        problems.append(f"only the server has {name} (players would get a registry error on join)")
    for name in sorted(server & client_only):
        problems.append(f"server contains client-only mod {name}")
    if problems:
        print("Pack and server mods differ:\n  " + "\n  ".join(problems), file=sys.stderr)
        return 1
    print("Pack and server hold the same shared mods: " + ", ".join(sorted(client - client_only)))
    return 0


def main(argv):
    if not argv:
        raise SystemExit(__doc__)
    mods = load()
    bundled = load_bundled()
    cmd = argv[0]
    if cmd == "validate":
        print(f"pack/mods.json OK: {len(mods)} CurseForge mod(s), {len(bundled)} bundled mod(s)")
    elif cmd == "check-library" and len(argv) == 2:
        if argv[1] not in {m.get("serverJar") for m in mods}:
            raise SystemExit(f"pack/mods.json has no mod with serverJar {argv[1]}: update its fileID, fileName and serverJar")
    elif cmd == "bundled-paths":
        print(" ".join(f"pack/bundled/{m['fileName']}" for m in bundled))
    elif cmd == "bundled-globs":
        print(" ".join(glob_for(m["fileName"]) for m in bundled))
    elif cmd == "manifest-files":
        print(json.dumps(manifest_files(mods)))
    elif cmd == "server-list":
        sys.stdout.write(server_list([m for m in mods if not m.get("clientOnly", False) and "serverJar" not in m]))
    elif cmd == "check" and len(argv) == 3:
        return check(argv[1], argv[2], mods, bundled)
    else:
        raise SystemExit(__doc__)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
