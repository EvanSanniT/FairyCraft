"""Changes what the game's mod list says about a mod we bundle: its author, its display name and its version.
Works on a copy of the jar. Mod ids, item ids, looks and trades stay the same.

    python jar_info.py <jar> <new jar> --version 1.2.3 [--author "Kojiko Network"] [--name "Old Name" "New Name"]
"""
import argparse
import copy
import importlib.util
import json
import re
import zipfile
from pathlib import Path

TOML = "META-INF/neoforge.mods.toml"
FLAGS = Path(__file__).resolve().parents[1] / "art/guild_flags/make_flags.py"


def field(text, key, value):
    """Sets one field of the [[mods]] block, or adds it under the display name."""
    line = f'{key}="{value}"'
    new, n = re.subn(rf'(?m)^{key}="[^"]*"', lambda m: line, text)
    if n == 0:
        new, n = re.subn(r'(?m)^(displayName="[^"]*"(\r?\n))', lambda m: m[1] + line + m[2], text)
    assert n == 1, f"{key}: found {n} places"
    return new


def swap_class_text(data, old, new):
    spec = importlib.util.spec_from_file_location("make_flags", FLAGS)
    flags = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(flags)
    return flags.swap_text(data, {old.encode(): new.encode()})


def main(source, target, version, author=None, name=None):
    with zipfile.ZipFile(source) as jar, zipfile.ZipFile(target, "w", zipfile.ZIP_DEFLATED) as new:
        for info in jar.infolist():
            path, data = info.filename, jar.read(info)
            if path == TOML:
                text = data.decode("utf-8")
                if name:
                    assert f'displayName="{name[0]}"' in text, name[0]
                    text = field(text, "displayName", name[1])
                text = field(text, "version", version)
                if author:
                    text = field(text, "authors", author)
                data = text.encode("utf-8")
            elif name and path == "pack.mcmeta":
                data = data.replace(json.dumps(name[0]).encode(), json.dumps(name[1]).encode())
            elif name and path.endswith(".class") and b"\x01" + len(name[0]).to_bytes(2, "big") + name[0].encode() in data:
                data = swap_class_text(data, *name)     # the creative tab's title
            new.writestr(copy.copy(info), data)


if __name__ == "__main__":
    a = argparse.ArgumentParser()
    a.add_argument("source"), a.add_argument("target")
    a.add_argument("--version", required=True), a.add_argument("--author")
    a.add_argument("--name", nargs=2, metavar=("OLD", "NEW"))
    main(**vars(a.parse_args()))
