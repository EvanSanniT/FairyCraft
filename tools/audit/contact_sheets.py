#!/usr/bin/env python3
"""Create a labelled AutoBench contact sheet for each requested school."""
import argparse
import csv
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont, ImageOps


def sheet(directory, rows, output):
    width, height = 192, 140
    columns = 6
    image = Image.new("RGB", (columns * width, math.ceil(len(rows) / columns) * height), "#141927")
    draw = ImageDraw.Draw(image)
    font = ImageFont.truetype("DejaVuSans.ttf", 12)
    for index, row in enumerate(rows):
        slug = row["id"].split(":", 1)[1]
        x, y = index % columns * width, index // columns * height
        for beat, left in (("release", 0), ("impact", width // 2)):
            with Image.open(directory / f"{slug}-day-{beat}.png") as frame:
                thumb = ImageOps.fit(frame.convert("RGB"), (width // 2 - 2, 95))
                image.paste(thumb, (x + left, y))
        title = row["title"]
        if len(title) > 48:
            title = title[:46] + "…"
        draw.text((x + 4, y + 96), title[:27], font=font, fill="white")
        draw.text((x + 4, y + 111), title[27:], font=font, fill="white")
        flags = set(row["FLAGS"].split(";"))
        marks = " · ".join(label for flag, label in (("BORROWED_LOOK", "borrowed"), ("NEAR_COPY", "similar"))
                           if flag in flags)
        draw.text((x + 4, y + 126), marks, font=font, fill="#f5c67d")
    image.save(output, quality=82, optimize=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("capture", type=Path)
    parser.add_argument("csv", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("schools", help="Comma-separated school IDs from AutoBench")
    parser.add_argument("--far", action="store_true", help="The list holds spell IDs from the watcher capture (audit-far)")
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    with args.csv.open(encoding="utf-8", newline="") as stream:
        rows = list(csv.DictReader(stream))
    if args.far:
        wanted = set(args.schools.split(","))
        moves = [row for row in rows if row["id"].split(":", 1)[1] in wanted]
        if len(moves) != len(wanted):
            raise ValueError("Unknown spells: " + ", ".join(wanted - {row["id"].split(":", 1)[1] for row in moves}))
        for page in range(0, len(moves), 36):
            sheet(args.capture / "audit-far", moves[page:page + 36], args.output / f"far-{moves[page]['id'].split(':', 1)[1]}.jpg")
        return
    for school in args.schools.split(","):
        moves = [row for row in rows if row["school"] == "arcaneguilds:" + school]
        if not moves:
            raise ValueError(f"No spells for {school}")
        job = "audit-" + school
        sheet(args.capture / job, moves, args.output / f"{job}.jpg")


if __name__ == "__main__":
    main()
