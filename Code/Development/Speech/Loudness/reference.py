# /// script
# dependencies = ["numpy", "scipy"]
# ///
"""The numbers `LoudnessTest` holds the Kotlin calculation against: an artificial sound, measured and leveled by Quran_Resources' Code/Sound/loudness.py.

uv run Code/Development/Speech/Loudness/reference.py prints them; after a change of the calculation they are pasted into the test.
"""
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "Assets"))
import assets_library  # noqa: F401  (puts Quran_Resources' Code/ on the path)
from Sound.loudness import leveled, loudness

GAIN = 6.0


def made(rate, channels, seconds=3):
    """Noise from a counter, half a second loud and a quarter silent, with a hard peak of 5 ms every fifth of a second. The same steps stand in the test."""
    out, seed = np.zeros((rate * seconds, channels)), 1
    for frame in range(len(out)):
        size = 0.0 if frame % (rate * 3 // 4) >= rate // 2 else 0.9 if frame % (rate // 5) < rate // 200 else 0.2
        for channel in range(channels):
            seed = (seed * 1103515245 + 12345) % 2147483648
            out[frame, channel] = np.float32((seed / 1073741824 - 1) * size)
    return out


for rate, channels in ((48000, 2), (22050, 1)):
    sound = made(rate, channels)
    louder, taken = leveled(sound, rate, GAIN)
    places = [rate // 1000 * k + 7 for k in (0, 3, 201, 399, 1000, 2700)]
    print(rate, channels, "loudness", round(loudness(sound, rate), 3), "leveled", round(loudness(louder, rate), 3), "peak", round(float(np.abs(louder).max()), 4),
          "samples", [round(float(louder[p, 0]), 5) for p in places], "taken at most", round(float(taken.max()), 2))
