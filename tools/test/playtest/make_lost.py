#!/usr/bin/env python3
"""Cuts the Lost Magic tour recording into one captioned MP4 per path (LostTour.java).

usage: make_lost.py <recording.mp4> <recording start, epoch ms file> <cues.tsv> <out dir>
cues.tsv rows: epoch_ms, start|end, path key, beat id, caption, title.
"""
import subprocess
import sys
import tempfile
from collections import defaultdict
from pathlib import Path

FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"


def text_file(text: str) -> str:
    with tempfile.NamedTemporaryFile("w", suffix=".txt", delete=False, encoding="utf-8") as t:
        t.write(text)
    return t.name


def main() -> int:
    raw, start_file, cues_file, out = sys.argv[1], Path(sys.argv[2]), Path(sys.argv[3]), Path(sys.argv[4])
    rec0 = int(start_file.read_text().strip())
    out.mkdir(parents=True, exist_ok=True)
    pending, done = {}, defaultdict(list)
    for line in cues_file.read_text(encoding="utf-8").splitlines():
        parts = line.split("\t")
        if len(parts) < 6:
            continue
        ms, event, path, beat, caption, title = parts[:6]
        if event == "start":
            pending[(path, beat)] = int(ms)
            continue
        begin = pending.pop((path, beat), None)
        if begin is None:
            continue
        off = max(0.0, (begin - rec0) / 1000)
        dur = (int(ms) - begin) / 1000
        if dur <= 0.2:
            continue
        top, bottom = text_file(title), text_file(caption)
        (out / path).mkdir(exist_ok=True)
        clip = out / path / f"{len(done[path]):02d}-{beat}.mp4"
        vf = (f"scale=960:-2,drawbox=x=0:y=0:w=iw:h=34:color=black@0.65:t=fill,"
              f"drawtext=fontfile={FONT}:textfile={top}:fontcolor=white:fontsize=19:x=12:y=8,"
              f"drawbox=x=0:y=ih-40:w=iw:h=40:color=black@0.65:t=fill,"
              f"drawtext=fontfile={FONT}:textfile={bottom}:fontcolor=0xFFE27A:fontsize=19:x=12:y=h-30")
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-ss", f"{off:.2f}", "-i", raw, "-t", f"{dur:.2f}",
                        "-vf", vf, "-r", "20", "-c:v", "libx264", "-preset", "veryfast", "-crf", "30",
                        "-pix_fmt", "yuv420p", "-an", str(clip)], check=True)
        done[path].append(clip)
    for path, clips in done.items():
        listing = out / path / "list.txt"
        listing.write_text("".join(f"file '{c.name}'\n" for c in clips), encoding="utf-8")
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "concat", "-safe", "0", "-i", str(listing),
                        "-c", "copy", str(out / f"{path}.mp4")], check=True)
        listing.unlink()
    print(f"made {len(done)} path videos")
    return 0 if done else 1


if __name__ == "__main__":
    sys.exit(main())
