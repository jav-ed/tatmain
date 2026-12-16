"""Cut an adhan recording into the pieces its pauses leave: the muezzin's breaths between the phrases. Used to measure candidates
(islamweb.py) and to time the phrases of a voice (phrase_times.py). Needs ffmpeg.
"""
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import assets_library  # noqa: F401,E402  (puts the tools of Quran_Resources on the import path)
from check_timings import HOP, loudness  # noqa: E402

# A pause between two phrases: this long below the floor. Shorter dips are breaths inside a phrase.
PAUSE_S = 0.7
# A piece of sound shorter than this is a click or a cough, not a phrase.
PHRASE_S = 0.8
# Quieter than the loud part of the file by this much counts as a pause (the floor follows each file, recordings differ a lot).
BELOW_LOUD_DB = 30


def decibels(path):
    """The loudness every HOP seconds in dB below full scale."""
    return 20 * np.log10(np.maximum(loudness(path), 1) / 32768)


def pieces(path, below_loud_db=BELOW_LOUD_DB, pause_s=PAUSE_S, db=None):
    """(start, end) in seconds of each piece of sound, in order. A reverb or a hall keeps the sound up between the phrases, so
    phrase_times.py tries a higher floor and shorter pauses for such a voice; db lets it measure the loudness once for all tries."""
    if db is None:
        db = decibels(path)
    floor = np.percentile(db, 95) - below_loud_db
    sound = db >= floor
    found, start, quiet = [], None, 0
    for i, on in enumerate(sound):
        if on:
            if start is None:
                start = i
            quiet = 0
        elif start is not None:
            quiet += 1
            if quiet * HOP >= pause_s:
                end = i - quiet + 1
                if (end - start) * HOP >= PHRASE_S:
                    found.append((start * HOP, end * HOP))
                start, quiet = None, 0
    if start is not None and (len(sound) - start) * HOP >= PHRASE_S:
        found.append((start * HOP, len(sound) * HOP))
    return found
