#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["numpy>=2,<3"]
# ///
"""Label every saved surah 5 window like ayah 1 (A) or like ayah 65 (B) and list where the voice block switches,
ayah by ayah. Reads the vectors that run.py saved: no audio and no model. A block is a sound, not a speaker:
a second reciter and a second recording session of one reciter look the same here."""
import argparse
from pathlib import Path
import sys

import numpy as np

SPEAKER = Path(__file__).resolve().parent
sys.path.insert(0, str(SPEAKER.parents[1] / 'Review'))  # source.py adds the Timing folder itself
from source import load
import analysis
from decode import RATE, WINDOW
from models import MODELS

AYAH_A, AYAH_B = 1, 65  # the two excerpts the owner reported as different reciters
SMOOTH = 9  # windows, 18 s: a switch counts only when it holds, so one odd window cannot flip a block


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--run', type=Path, required=True, help='folder that run.py wrote')
    args = parser.parse_args()
    ayahs = load().ayahs
    begin = {row['ayah']: row['publisher_start_ms'] / 1000 for row in ayahs}
    end = {row['ayah']: row['publisher_end_ms'] / 1000 for row in ayahs}

    def ayah_of(second):
        # The published times leave gaps (the opening, pauses), reported as ayah 0.
        return next((a for a in begin if begin[a] <= second < end[a]), 0)

    for name in MODELS:
        saved = np.load(args.run / f'{name}_surah5.npz')
        starts, vectors = saved['starts'], saved['vectors'].astype(np.float64)
        centers = {}
        for ayah in (AYAH_A, AYAH_B):
            inside = (starts >= begin[ayah] * RATE) & (starts + WINDOW <= end[ayah] * RATE)
            centers[ayah] = analysis.centroid(vectors[inside])
        raw = (vectors @ centers[AYAH_A] > vectors @ centers[AYAH_B]).astype(int)  # 1 = block A
        held = (np.convolve(raw, np.ones(SMOOTH) / SMOOTH, mode='same') > 0.5).astype(int)
        seconds = (starts + WINDOW / 2) / RATE
        print(f'\n{name}: windows like ayah 1 (A): {raw.mean():.1%} raw, {held.mean():.1%} held')
        for i in np.flatnonzero(np.diff(held)) + 1:
            print(f'  switch to {"A" if held[i] else "B"} at {seconds[i]:7.1f} s ({seconds[i] / 60:4.1f} min), ayah {ayah_of(seconds[i])}')
        per_ayah = {}
        for second, value in zip(seconds, raw):
            per_ayah.setdefault(ayah_of(second), []).append(value)
        groups = []
        for ayah, values in sorted(per_ayah.items()):
            if not ayah:
                continue
            is_a = np.mean(values) > 0.5
            if groups and groups[-1][2] == is_a and ayah == groups[-1][1] + 1:
                groups[-1][1] = ayah
            else:
                groups.append([ayah, ayah, is_a])
        print('  ayahs by majority:', ', '.join(f'{lo}-{hi}:{"A" if a else "B"}' for lo, hi, a in groups))
        before = raw[seconds < begin[1]]
        print(f'  voiced windows before ayah 1 starts ({begin[1]:.1f} s): {before.size}')
    print('\nPublished starts, for reading the switches: '
          + ', '.join(f'ayah {a} at {begin[a]:.1f} s' for a in (12, 51, 52, 65)))


if __name__ == '__main__':
    main()
