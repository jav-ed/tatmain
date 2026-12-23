#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Finds files of a QuranEnc reading that carry the ayah of a neighbour, and ayat read only up to their first explanation. Works from lengths alone, loads no sound. Text is only read, never written.

    shifted_files.py FILES CSV [CSV-like pairs ...]     FILES from quranenc_files.py, CSV the text of QuranEnc

A length swings, so a single ayah proves nothing: a run of ayat is reported when their lengths fit the texts one or two places further much better than their own. What it prints is a question to somebody who listens.
"""
import csv, math, re, statistics, sys
from pathlib import Path

RUN = 7  # ayat in a row that are weighed together
OWN, OTHER = 0.24, 0.55  # reported when the own texts miss the lengths by more than OWN (log), and another place misses by less than OTHER of that


def look(files: Path, table: Path) -> None:
    rows = sorted((l.split("|") for l in files.read_text().splitlines()), key=lambda r: int(r[0]))
    lines = table.read_text(encoding="utf-8-sig").splitlines(True)
    head = next(i for i, l in enumerate(lines) if l.startswith("id,sura"))
    raw = [r["translation"] for r in csv.DictReader(lines[head:])]
    if not len(rows) == len(raw) == 6236:
        sys.exit(f"{files} holds {len(rows)} ayat and {table} {len(raw)}, both must hold 6236")
    clean = lambda t: re.sub(r"\[\d+\]", "", t)
    said, seconds, names = [len(clean(t)) for t in raw], [float(r[5]) for r in rows], [r[1] for r in rows]
    slope, fixed = statistics.linear_regression(said, seconds)
    pace = lambda n: max(0.6, slope * n + fixed)
    miss = lambda i, j: abs(math.log(seconds[i] / pace(said[j])))
    runs: dict[int, tuple[int, float, float]] = {}
    for i in range(6236 - RUN):
        if names[i][:3] != names[i + RUN - 1][:3]:
            continue
        own = statistics.fmean(miss(k, k) for k in range(i, i + RUN))
        for by in (-2, -1, 1, 2):
            if own > OWN and 0 <= i + by and i + by + RUN <= 6236:
                other = statistics.fmean(miss(k, k + by) for k in range(i, i + RUN))
                if other < own * OTHER:
                    for k in range(i, i + RUN):
                        if k not in runs or own - other > runs[k][1] - runs[k][2]:
                            runs[k] = (by, own, other)
    print(f"{files.stem}: {len(runs)} ayat in runs that fit another place better")
    last = None
    for k in sorted(runs):
        if last is None or k != last + 1:
            print("   ", end="")
        print(f" {int(names[k][:3])}:{int(names[k][3:])}({runs[k][0]:+d})", end="" if k + 1 in runs else "\n")
        last = k
    short = [(k, seconds[k] / pace(said[k]), seconds[k] / pace(len(raw[k][: raw[k].index("[1]")]))) for k in range(6236) if "[1]" in raw[k]]
    cut = [(k, all_, part) for k, all_, part in short if all_ < 0.62 and 0.75 < part < 1.35 and said[k] - raw[k].index("[1]") > 40]
    print("    read only up to the first explanation?", ", ".join(f"{int(names[k][:3])}:{int(names[k][3:])} ({all_:.2f})" for k, all_, _ in cut) or "none")


for at in range(1, len(sys.argv) - 1, 2):
    look(Path(sys.argv[at]), Path(sys.argv[at + 1]))
