#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Looks for files that are too short or too long for the ayah they should hold: the seconds of each file (its size at the bitrate) against the letters of the text that is read. Finds candidates to hear, proves nothing.

    lengths.py SIZES KBPS TEXT     SIZES from sizes.py, TEXT the translation (surah|ayah|text)
"""
import statistics, sys

rows = {int(n): int(size) for n, _, size, _ in (l.split("|", 3) for l in open(sys.argv[1]))}
kbps = float(sys.argv[2])
text = [l.rstrip("\n").split("|", 2) for l in open(sys.argv[3]) if l[:1].isdigit()]
seconds = [rows[i] / kbps / 125 for i in range(1, 6237)]
letters = [len(t[2]) for t in text]
# A reading has a fixed part (silence at the ends) and a part that grows with the text.
fit = statistics.linear_regression(letters, seconds)
odd = sorted((s / (fit.slope * n + fit.intercept), f"{t[0]}:{t[1]}", round(s, 1), n) for s, n, t in zip(seconds, letters, text))
print(f"{sum(seconds) / 3600:.1f} hours, {1 / fit.slope:.1f} letters a second, {fit.intercept:.1f} s fixed")
print("shortest for their text:", *(f"{name} {s} s for {n} letters ({r:.2f})" for r, name, s, n in odd[:10]), sep="\n  ")
long = [o for o in odd if o[3] > 100][:8]
print("shortest among the longer texts:", *(f"{name} {s} s for {n} letters ({r:.2f})" for r, name, s, n in long), sep="\n  ")
print("longest for their text:", *(f"{name} {s} s for {n} letters ({r:.2f})" for r, name, s, n in odd[-6:]), sep="\n  ")
