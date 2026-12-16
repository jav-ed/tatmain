# /// script
# requires-python = ">=3.11"
# dependencies = ["numpy"]
# ///
"""Check the adhan voices of AlAdhan against our list: each file is fetched into Scratch, and its size, its length and where its sound begins are compared.

The list is the app's own resource (shared/src/commonMain/composeResources/files/downloads/adhan_aladhan.txt). There is no hash on purpose: we neither host nor make
these files (Quran_Resources, Project_Manag/Docs/Decisions/hash_Policy.md), so a changed size or length means AlAdhan changed the file, and the list is updated by
hand after a listen. A start above zero must stay before the first sound, and the first sound must not come long after it. Needs ffmpeg.

    uv run Code/Development/Assets/Adhan/aladhan.py            # files kept from an earlier run are used again
    uv run Code/Development/Assets/Adhan/aladhan.py --fresh    # fetch every file again
"""
import argparse
import sys
from pathlib import Path

import numpy as np

REPO = Path(__file__).resolve().parents[4]
sys.path.insert(0, str(REPO / "Code/Development/Assets"))
import assets_library  # noqa: F401,E402  (puts the tools of Quran_Resources on the import path)
from Acquisition.transfer import download  # noqa: E402
from Sound.probe import facts  # noqa: E402
from check_timings import HOP, loudness  # noqa: E402

LIST = REPO / "shared/src/commonMain/composeResources/files/downloads/adhan_aladhan.txt"
FOLDER = REPO / "Scratch/Audit/Adhan_AlAdhan"
# Louder than this counts as sound; the same floor found the 8.9 s of silence a1 opens with.
SOUND_DB = -45
# How long a start may sit before the first sound (the reviewed starts of our hosted voices keep about one second).
MARGIN_MS = 1500


def rows():
    for line in LIST.read_text().splitlines():
        if line and not line.startswith("#"):
            f = line.split("|")
            if len(f) != 9:
                raise ValueError(f"{LIST}: a row needs nine fields: {line}")
            yield {"id": f[0], "url": f[4], "bytes": int(f[5]), "duration_ms": int(f[6]), "start_ms": int(f[7])}


def first_sound_ms(path):
    # loudness() gives the RMS of 16-bit samples every 20 ms; full scale is 32768.
    db = 20 * np.log10(loudness(path) / 32768)
    hits = (db >= SOUND_DB).nonzero()[0]
    if not hits.size:
        raise ValueError(f"{path} never reaches {SOUND_DB} dBFS")
    return int(round(hits[0] * HOP * 1000))


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--fresh", action="store_true", help="fetch every file again")
    args = parser.parse_args()
    problems = []
    for row in rows():
        target = FOLDER / f"{row['id']}.mp3"
        if args.fresh or not target.exists():
            download(row["url"], target)
        size = target.stat().st_size
        length_ms = round(facts(target)["seconds"] * 1000)
        sound_ms = first_sound_ms(target)
        print(f"{row['id']:12} {size:>9} bytes  {length_ms:>7} ms  first sound at {sound_ms:>6} ms  start {row['start_ms']:>6} ms")
        if size != row["bytes"]:
            problems.append(f"{row['id']}: AlAdhan's file has {size} bytes, the list says {row['bytes']}. Listen to it again before the list takes the new size.")
        if abs(length_ms - row["duration_ms"]) > 100:
            problems.append(f"{row['id']}: the file lasts {length_ms} ms, the list says {row['duration_ms']} ms.")
        if row["start_ms"] > sound_ms or (row["start_ms"] > 0 and sound_ms - row["start_ms"] > MARGIN_MS):
            problems.append(f"{row['id']}: the start {row['start_ms']} ms does not sit just before the first sound at {sound_ms} ms.")
    if problems:
        sys.exit("\n".join(problems))
    print("Every AlAdhan voice matches the list.")


if __name__ == "__main__":
    main()
