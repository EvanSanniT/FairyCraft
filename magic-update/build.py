"""Build the FairyCraft mod JAR, CurseForge pack, and dedicated-server pack."""

import argparse
import json
import os
from pathlib import Path
import subprocess
import tempfile
from zipfile import ZIP_DEFLATED, ZipFile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
VERSION = "0.5.0-preview.1"
LOADER = "21.1.268"


def build(server: Path, client: Path, compiler: Path):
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
        patched_client, patched, universal, *mapped_client, *sorted(libraries.rglob("*.jar")),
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
        resources = HERE / "resources"
        with ZipFile(jar, "w", ZIP_DEFLATED) as updated:
            updated.writestr("META-INF/MANIFEST.MF", "Manifest-Version: 1.0\n\n")
            for path in sorted(classes.rglob("*.class")):
                updated.write(path, path.relative_to(classes))
            for path in sorted(resources.rglob("*")):
                if path.is_file():
                    updated.write(path, path.relative_to(resources))

        manifest = {
            "minecraft": {"version": "1.21.1", "modLoaders": [{"id": f"neoforge-{LOADER}", "primary": True}]},
            "manifestType": "minecraftModpack",
            "manifestVersion": 1,
            "name": "FairyCraft",
            "version": VERSION,
            "author": "",
            "files": [],
            "overrides": "overrides",
        }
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
