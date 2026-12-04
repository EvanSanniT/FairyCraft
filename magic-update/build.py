"""Build the FairyCraft client and server packs from the verified 0.1.0 mod JAR."""

import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import tempfile
from zipfile import ZIP_DEFLATED, ZipFile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
OLD_VERSION = "0.1.0"
VERSION = "0.3.0"
LOADER = "21.1.268"
BASE_HASH = "6f5419e0720fe88249034308110a788bfc5741bb476ba37cc4e2e9fff3815e2c"
LANG = "assets/arcaneguilds/lang/en_us.json"
MOD_INFO = "META-INF/neoforge.mods.toml"


def build(server: Path, client: Path, compiler: Path):
    old = ROOT / "releases" / OLD_VERSION
    base = old / f"arcaneguilds-{OLD_VERSION}.jar"
    if hashlib.sha256(base.read_bytes()).hexdigest() != BASE_HASH:
        raise ValueError("The base JAR must be the FairyCraft 0.1.0 release")
    libraries = server / "libraries"
    neo = libraries / "net/neoforged/neoforge" / LOADER
    patched = neo / f"neoforge-{LOADER}-server.jar"
    universal = neo / f"neoforge-{LOADER}-universal.jar"
    if not patched.is_file() or not universal.is_file():
        raise ValueError(f"Install NeoForge {LOADER} into the supplied server folder first")
    client_libs = client / "libraries"
    patched_client = client_libs / "net/neoforged/neoforge" / LOADER / f"neoforge-{LOADER}-client.jar"
    mapped_client = sorted((client_libs / "net/minecraft/client").glob("1.21.1-*/*-srg.jar"))
    if not patched_client.is_file() or len(mapped_client) != 1:
        raise ValueError(f"Install NeoForge {LOADER} into the supplied Minecraft client folder first")
    classpath = os.pathsep.join(map(str, dict.fromkeys([
        base, patched_client, patched, universal, *mapped_client, *sorted(libraries.rglob("*.jar")),
        *sorted(client_libs.rglob("*.jar"))
    ])))
    sources = sorted((HERE / "src").rglob("*.java"))
    with tempfile.TemporaryDirectory() as tmp:
        classes = Path(tmp) / "classes"
        subprocess.run([
            "java", "-jar", str(compiler), "-21", "-proc:none", "-encoding", "UTF-8",
            "-cp", classpath, "-d", str(classes), *map(str, sources)
        ], check=True)
        tests = Path(tmp) / "tests"
        test_sources = sorted((HERE / "test").rglob("*.java"))
        subprocess.run([
            "java", "-jar", str(compiler), "-21", "-proc:none", "-encoding", "UTF-8",
            "-cp", os.pathsep.join([str(classes), classpath]), "-d", str(tests), *map(str, test_sources)
        ], check=True)
        subprocess.run([
            "java", "-cp", os.pathsep.join([str(tests), str(classes), classpath]),
            "com.arcaneguilds.magic.TrainingChecks"
        ], check=True)

        jar_name = f"arcaneguilds-{VERSION}.jar"
        jar = Path(tmp) / jar_name
        replacements = {
            path.relative_to(classes).as_posix(): path.read_bytes()
            for path in sorted(classes.rglob("*.class"))
        }
        with ZipFile(base) as original, ZipFile(jar, "w", ZIP_DEFLATED) as updated:
            translations = json.loads(original.read(LANG))
            translations.update(json.loads((HERE / "resources/en_us.json").read_text(encoding="utf-8")))
            replacements[LANG] = json.dumps(translations, ensure_ascii=False, indent=2).encode()
            metadata = original.read(MOD_INFO).decode()
            old_version = f'version="{OLD_VERSION}"'
            if metadata.count(old_version) != 1:
                raise ValueError("Could not identify the original mod version")
            replacements[MOD_INFO] = metadata.replace(old_version, f'version="{VERSION}"').encode()
            for info in original.infolist():
                if not info.is_dir() and info.filename not in replacements:
                    updated.writestr(info, original.read(info))
            for name, contents in replacements.items():
                updated.writestr(name, contents)

        with ZipFile(old / f"Arcane-Guilds-{OLD_VERSION}-CurseForge.zip") as previous:
            manifest = json.loads(previous.read("manifest.json"))
        manifest.update(name="FairyCraft", version=VERSION)
        output = ROOT / "releases" / VERSION
        output.mkdir(parents=True, exist_ok=True)
        with ZipFile(output / f"FairyCraft-{VERSION}-CurseForge.zip", "w", ZIP_DEFLATED) as pack:
            pack.writestr("manifest.json", json.dumps(manifest, indent=2) + "\n")
            pack.write(jar, f"overrides/mods/{jar_name}")
        with ZipFile(output / f"FairyCraft-{VERSION}-Server.zip", "w", ZIP_DEFLATED) as pack:
            pack.write(HERE / "SERVER.md", "README.md")
            pack.write(jar, f"mods/{jar_name}")
        (output / jar_name).write_bytes(jar.read_bytes())


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("neoforge_server", type=lambda value: Path(value).resolve())
    parser.add_argument("neoforge_client", type=lambda value: Path(value).resolve())
    parser.add_argument("ecj_jar", type=lambda value: Path(value).resolve())
    args = parser.parse_args()
    build(args.neoforge_server, args.neoforge_client, args.ecj_jar)
