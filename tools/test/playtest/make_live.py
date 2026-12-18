#!/usr/bin/env python3
"""Cuts the live playtest screen recording into one captioned clip per spell, and one MP4 per school.

usage: make_live.py <recording.mp4> <recording start, epoch ms file> <cues.tsv> <out dir>
cues.tsv rows: epoch_ms, start|end, school, move id, title, damage dealt, mana spent (LivePlaytest).
"""
import subprocess
import sys
import tempfile
from collections import defaultdict
from pathlib import Path

FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"


def main() -> int:
    raw, start_file, cues_file, out = sys.argv[1], Path(sys.argv[2]), Path(sys.argv[3]), Path(sys.argv[4])
    rec0 = int(start_file.read_text().strip())
    out.mkdir(parents=True, exist_ok=True)
    pending, done = {}, defaultdict(list)
    results = ["school\tmove\ttitle\tdealt\tmana"]
    for line in cues_file.read_text(encoding="utf-8").splitlines():
        parts = line.split("\t")
        if len(parts) < 7:
            continue
        ms, event, school, move, title, dealt, mana = parts[:7]
        if event == "start":
            pending[(school, move)] = int(ms)
            continue
        begin = pending.pop((school, move), None)
        if begin is None:
            continue
        results.append("\t".join([school, move, title, dealt, mana]))
        off = max(0.0, (begin - rec0) / 1000 - 0.1)
        dur = (int(ms) - begin) / 1000 + 0.2
        caption = f"{school.replace('_', ' ').title()}  |  {title or move}  |  {float(dealt):.0f} damage, {float(mana):.0f} mana"
        with tempfile.NamedTemporaryFile("w", suffix=".txt", delete=False, encoding="utf-8") as t:
            t.write(caption)
        (out / school).mkdir(exist_ok=True)
        clip = out / school / f"{move}.mp4"
        vf = (f"scale=854:-2,drawbox=x=0:y=0:w=iw:h=34:color=black@0.6:t=fill,"
              f"drawtext=fontfile={FONT}:textfile={t.name}:fontcolor=white:fontsize=18:x=12:y=9")
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-ss", f"{off:.2f}", "-i", raw, "-t", f"{dur:.2f}",
                        "-vf", vf, "-r", "20", "-c:v", "libx264", "-preset", "veryfast", "-crf", "31",
                        "-pix_fmt", "yuv420p", "-an", str(clip)], check=True)
        done[school].append(clip)
    for school, clips in done.items():
        listing = out / school / "list.txt"
        listing.write_text("".join(f"file '{c.name}'\n" for c in clips), encoding="utf-8")
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "concat", "-safe", "0", "-i", str(listing),
                        "-c", "copy", str(out / f"{school}.mp4")], check=True)
        listing.unlink()
    (out / "live-results.tsv").write_text("\n".join(results) + "\n", encoding="utf-8")
    print(f"made {sum(len(c) for c in done.values())} clips in {len(done)} schools")
    return 0 if done else 1


if __name__ == "__main__":
    sys.exit(main())
