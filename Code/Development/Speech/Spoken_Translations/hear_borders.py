#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""A page to hear where the ayat are cut: the last seconds of an ayah, a tick, the first seconds of the next one, exactly as the app plays them. Reads the shipped list and the recordings, changes neither.

    hear_borders.py MP3_FOLDER OUT.html 2:3 78:23 ...   (the ayah after the border; without any: 16 spread over the Quran)
"""
import base64, subprocess, sys
from pathlib import Path

LIST = Path(__file__).resolve().parents[4] / "shared/src/commonMain/composeResources/files/spoken/de.radhan.txt"
SECONDS = 3.0
mp3, out, asked = Path(sys.argv[1]), Path(sys.argv[2]), sys.argv[3:]
cuts = {}
for line in LIST.read_text().splitlines():
    surah, first, _, address, spans = line.split("|")
    if not address:
        cuts[int(surah)] = [tuple(map(int, s.split("-"))) for s in spans.split()]
if not asked:
    borders = [(s, a + 1) for s, c in cuts.items() for a in range(1, len(c))]
    asked = [f"{s}:{a}" for s, a in borders[:: len(borders) // 16][:16]]
rows = []
for name in asked:
    surah, ayah = map(int, name.split(":"))
    before, after = cuts[surah][ayah - 2], cuts[surah][ayah - 1]
    a0 = max(before[0], before[1] - int(SECONDS * 1000)) / 1000
    b1 = min(after[1], after[0] + int(SECONDS * 1000)) / 1000
    graph = (f"[0:a]atrim={a0}:{before[1] / 1000},asetpts=PTS-STARTPTS[a];[0:a]atrim={after[0] / 1000}:{b1},asetpts=PTS-STARTPTS[b];"
             "sine=f=1200:d=0.05:r=48000,volume=0.25,apad=pad_dur=0.25[t];[a][t][b]concat=n=3:v=0:a=1")
    sound = subprocess.run(["ffmpeg", "-v", "error", "-i", str(mp3 / f"{surah:03}.mp3"), "-filter_complex", graph, "-ac", "1", "-b:a", "64k", "-f", "mp3", "-"], capture_output=True, check=True).stdout
    rows.append(f"<li><b>{surah}:{ayah - 1}</b> and <b>{surah}:{ayah}</b><audio controls preload=none src='data:audio/mpeg;base64,{base64.b64encode(sound).decode()}'></audio></li>")
out.write_text("<!doctype html><meta charset=utf-8><meta name=viewport content='width=device-width'><title>Where the ayat are cut</title><style>body{font:18px/1.5 system-ui;max-width:640px;margin:24px auto;padding:0 16px;background:#17211c;color:#ece7d8}li{margin:18px 0}audio{display:block;width:100%;margin-top:6px}</style>"
               "<h1>Where the German ayat are cut</h1><p>You hear the end of one ayah, a short tick, and the beginning of the next. Good is: no word is cut off, and no word of the neighbour is heard.</p><ol>" + "".join(rows) + "</ol>")
print(f"{len(rows)} borders in {out}")
