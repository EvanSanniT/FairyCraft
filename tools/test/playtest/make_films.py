#!/usr/bin/env python3
"""Turns the bench's per-frame film captures into MP4 clips (release playtest, Evan Dec 18).

usage: make_films.py <film dir> <moves json dir> <school json dir> <out dir>

<film dir>/<school>/<move>/f0000.png ... becomes <out dir>/<school>/<move>.mp4 (captioned with the
school and the move's title) and <out dir>/<school>.mp4, every clip of the school in a row.
"""
import json
import subprocess
import sys
import tempfile
from pathlib import Path

FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"


def title(path: Path, slug: str) -> str:
    f = path / f"{slug}.json"
    if f.exists():
        try:
            return json.loads(f.read_text(encoding="utf-8")).get("title") or slug
        except ValueError:
            pass
    return slug.replace("_", " ").title()


def main() -> int:
    film, moves, schools, out = (Path(a) for a in sys.argv[1:5])
    out.mkdir(parents=True, exist_ok=True)
    made = 0
    for school_dir in sorted(p for p in film.iterdir() if p.is_dir()):
        school = school_dir.name
        school_name = title(schools, school)
        if school_name == school:
            school_name = school.replace("_", " ").title()
        clips = []
        (out / school).mkdir(exist_ok=True)
        for move_dir in sorted(p for p in school_dir.iterdir() if p.is_dir()):
            frames = sorted(move_dir.glob("f*.png"))
            if not frames:
                continue
            caption = f"{school_name}  |  {title(moves, move_dir.name)}"
            with tempfile.NamedTemporaryFile("w", suffix=".txt", delete=False, encoding="utf-8") as t:
                t.write(caption)
            clip = out / school / f"{move_dir.name}.mp4"
            vf = (f"scale=854:-2,tpad=stop_mode=clone:stop_duration=0.5,"
                  f"drawbox=x=0:y=ih-34:w=iw:h=34:color=black@0.55:t=fill,"
                  f"drawtext=fontfile={FONT}:textfile={t.name}:fontcolor=white:fontsize=18:x=12:y=h-26")
            subprocess.run(["ffmpeg", "-v", "error", "-y", "-framerate", "20", "-i", str(move_dir / "f%04d.png"),
                            "-vf", vf, "-c:v", "libx264", "-preset", "veryfast", "-crf", "30",
                            "-pix_fmt", "yuv420p", "-r", "20", str(clip)], check=True)
            clips.append(clip)
            made += 1
        if clips:
            listing = out / school / "list.txt"
            listing.write_text("".join(f"file '{c.name}'\n" for c in clips), encoding="utf-8")
            subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "concat", "-safe", "0", "-i", str(listing),
                            "-c", "copy", str(out / f"{school}.mp4")], check=True)
            listing.unlink()
    print(f"made {made} clips")
    return 0 if made else 1


if __name__ == "__main__":
    sys.exit(main())
