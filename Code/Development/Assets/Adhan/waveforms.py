# /// script
# dependencies = ["numpy"]
# ///
"""Measure the audible part of each catalogue file. Only small amplitude envelopes enter the app."""
import argparse
from hashlib import sha256
from pathlib import Path
import sys

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from assets_library import ASSETS
from Sound.decode import RATE, samples

REPO = Path(__file__).resolve().parents[4]
FILES = REPO / "shared/src/commonMain/composeResources/files"
OUTPUT = FILES / "adhan/waveforms.txt"
BINS = 576


def recordings():
    for line in (ASSETS / "Code/Adhan/catalog.txt").read_text().splitlines():
        if line and not line.startswith("#"):
            fields = line.split("|")
            yield fields[0], ASSETS / fields[3], fields[4], int(fields[5]), int(fields[10]), int(fields[14])
    for line in (FILES / "downloads/adhan_aladhan.txt").read_text().splitlines():
        if line and not line.startswith("#"):
            fields = line.split("|")
            audio = REPO / "Scratch/Audit/Adhan_AlAdhan" / (fields[0] + ".mp3")
            yield fields[0], audio, None, int(fields[5]), int(fields[7]), int(fields[6])


def measure(voice, path, digest, size, opening, duration):
    if path.stat().st_size != size or digest and sha256(path.read_bytes()).hexdigest() != digest:
        raise ValueError(f"{voice}: wrong source for the waveform at {path}")
    pcm = samples(path)
    if abs(len(pcm) * 1000 / RATE - duration) > 250:
        raise ValueError(f"{voice}: decoded length disagrees with catalogue duration {duration} ms")
    # Same envelope as the listening study. The player starts at zero after skipping the reviewed lead-in.
    audible = pcm[round(opening * RATE / 1000):]
    levels = [float(np.sqrt(np.mean(chunk ** 2))) for chunk in np.array_split(audible, BINS)]
    peak = max(levels)
    if not peak > 0:
        raise ValueError(f"{voice}: no sound in the reviewed interval")
    values = ",".join(str(round(100 * (level / peak) ** .61)) for level in levels)
    return f"{voice}|{size}|{opening}|{duration}|{values}"


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--write", action="store_true")
    args = parser.parse_args()
    rows = sorted(measure(*recording) for recording in recordings())
    content = "\n".join(rows) + "\n"
    if args.write:
        OUTPUT.write_text(content)
    elif OUTPUT.read_text() != content:
        raise SystemExit(f"{OUTPUT} disagrees with the catalogue audio. Check the sources before running --write.")
    print(f"{len(rows)} recordings, {BINS} measurements each, {len(content)} bytes")
