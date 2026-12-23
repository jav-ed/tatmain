#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12,<3.13"
# dependencies = ["faster-whisper", "av<17"]  # a newer av no longer knows an argument that faster-whisper passes
# ///
"""Listens to the ayat of a QuranEnc reading that are far too short for their text: is it all said, or was the file cut? Loads only those files. Text is only read, never written.

    short_ayat.py FILES CSV MODELS OUT.jsonl LANGUAGE [--sample N FROM | --places 3:160-182,5:99]     FILES from quranenc_files.py, LANGUAGE as Whisper writes it (en, fr, az)

With --sample it takes N ayat spread over the whole Quran instead, starting at number FROM: does the reader follow this version of the text at all?
With --places it takes exactly these, and says for each which ayah of the seven around it was heard ("fits": 0 is its own, 1 the next): for the runs that shifted_files.py reports.

What it prints is a question to a person who listens, never a verdict: the model mishears names and small languages. Goes on where it stopped.
"""
import csv
import difflib
import json
import re
import statistics
import sys
import time
import urllib.request
from pathlib import Path

from faster_whisper import WhisperModel

# Under this share of the usual pace an ayah is listened to. A longer text swings less, so it counts earlier.
SHORT, LONG_TEXT, SHORT_FOR_LONG = 0.72, 100, 0.78

files, table, models, out, language = Path(sys.argv[1]), Path(sys.argv[2]), sys.argv[3], Path(sys.argv[4]), sys.argv[5]
key = files.stem
rows = sorted((line.split("|") for line in files.read_text().splitlines()), key=lambda r: int(r[0]))
lines = table.read_text(encoding="utf-8-sig").splitlines(True)
head = next(i for i, line in enumerate(lines) if line.startswith("id,sura"))
# The numbers of the explanations stand in the text and are not read aloud.
said = [re.sub(r"\[\d+\]", "", r["translation"]) for r in csv.DictReader(lines[head:])]
if not len(rows) == len(said) == 6236:
    sys.exit(f"{files} holds {len(rows)} ayat and {table} {len(said)}, both must hold 6236")
seconds = [float(r[5]) for r in rows]
slope, fixed = statistics.linear_regression([len(t) for t in said], seconds)
share = [s / max(0.3, slope * len(t) + fixed) for s, t in zip(seconds, said)]
picked = sorted((i for i, t in enumerate(said) if len(t) >= 20 and (share[i] < SHORT or len(t) > LONG_TEXT and share[i] < SHORT_FOR_LONG)), key=lambda i: share[i])
if "--sample" in sys.argv:
    count, first = map(int, sys.argv[sys.argv.index("--sample") + 1:][:2])
    picked = list(range(first, 6236, 6236 // count))[:count]

if "--places" in sys.argv:
    index = {r[1]: i for i, r in enumerate(rows)}
    picked = []
    for place in sys.argv[sys.argv.index("--places") + 1].split(","):
        surah, _, span = place.partition(":")
        first, _, last = span.partition("-")
        picked += [index[f"{int(surah):03}{ayah:03}"] for ayah in range(int(first), int(last or first) + 1)]


def words(text):
    # Chinese writes no spaces, so there every character counts as a word.
    return re.findall(r"[\u4e00-\u9fff]|[^\W\u4e00-\u9fff]+", text.lower())


def alike(text, heard):
    return difflib.SequenceMatcher(None, words(text), words(heard), autojunk=False).ratio()


done = {json.loads(line)["ayah"] for line in out.read_text().splitlines()} if out.exists() else set()
model = WhisperModel("small", device="cpu", compute_type="int8", cpu_threads=3, download_root=models, local_files_only=True)
sound = out.parent / key
sound.mkdir(parents=True, exist_ok=True)
for i in picked:
    name = rows[i][1]
    if name in done:
        continue
    file = sound / f"{name}.mp3"
    if not file.exists():
        ask = urllib.request.Request(f"https://d.quranenc.com/data/audio/{key}/{name}.mp3", headers={"User-Agent": "audio-check/1.0"})
        file.write_bytes(urllib.request.urlopen(ask, timeout=30).read())
        time.sleep(0.1)
    heard = " ".join(s.text.strip() for s in model.transcribe(str(file), language=language, beam_size=1, condition_on_previous_text=False)[0])
    same = difflib.SequenceMatcher(None, words(said[i]), words(heard), autojunk=False)
    found = sum(b.size for b in same.get_matching_blocks()) / max(1, len(words(said[i])))
    with out.open("a") as f:
        f.write(json.dumps({"ayah": name, "share": round(share[i], 2), "seconds": seconds[i], "words": len(words(said[i])), "heard_words": len(words(heard)), "found": round(found, 2), "fits": max(range(max(-3, -i), min(4, 6236 - i)), key=lambda by: alike(said[i + by], heard)), "heard": heard}, ensure_ascii=False) + "\n")
print(key, len(picked), "ayat listened to")
