"""Finds ayat where words are missing INSIDE the recording (a cut by its maker, not a wrong border): half a sentence can turn a meaning around, so such an ayah is left out by lists.py.

Every ayah in which align.py found at least one word that it could hardly hear is written down by a second, independent model (Whisper, by faster-whisper) and compared with the text word by word. What it prints is a
question to a person who listens, never a verdict: the reader sometimes follows another wording. Text is only read, never written. Goes on where it stopped.

    missing_words.py TIMES MP3 TEXT MODELS OUT.jsonl [--gpu] [surah ...]
    missing_words.py --show OUT.jsonl
"""
import difflib, json, re, subprocess, sys
from pathlib import Path

DENY = {"nicht", "kein", "keine", "keinen", "keiner", "keinem", "außer", "ohne", "niemals", "nie", "niemand", "weder", "noch", "nur"}


def words(text):
    return re.findall(r"[a-zäöü]+", text.lower().replace("ß", "ss"))


def like(a, b):
    return a == b or difflib.SequenceMatcher(None, a, b).ratio() >= 0.7


def missing(text, heard):
    """Runs of words of the text with nothing heard in their place."""
    t, h = words(text), words(heard)
    runs = []
    for kind, a, b, c, d in difflib.SequenceMatcher(None, t, h, autojunk=False).get_opcodes():
        if kind in ("delete", "replace"):
            left = [w for w in t[a:b] if not any(like(w, x) for x in h[max(0, c - 1):d + 1])]
            lost = (b - a) - (d - c)
            if left and (lost >= 2 or (lost >= 1 and DENY & {w.replace("ss", "ß") for w in left} | DENY & set(left))):
                runs.append(" ".join(t[a:b]))
    return runs


def show(path):
    rows = [json.loads(line) for line in Path(path).read_text().splitlines()]
    odd = [r for r in rows if r["missing"]]
    print(f"{len(rows)} ayat heard, {len(odd)} to listen to")
    for r in sorted(odd, key=lambda r: r["score"]):
        print(f"{r['ayah']} (score {r['score']}, {r['seconds']} s): not heard: {r['missing']}\n    heard: {r['heard'][:260]}")


if sys.argv[1] == "--show":
    show(sys.argv[2]); raise SystemExit
import numpy as np
from faster_whisper import WhisperModel
gpu = "--gpu" in sys.argv
rest = [a for a in sys.argv[1:] if a != "--gpu"]
times, mp3, text, models, out = map(Path, rest[:5]); only = set(map(int, rest[5:]))
said = {}
for line in text.read_text().splitlines():
    p = line.split("|", 2)
    if len(p) == 3 and p[0].isdigit():
        said[int(p[0]), int(p[1])] = p[2]
done = {json.loads(line)["ayah"] for line in out.read_text().splitlines()} if out.exists() else set()
model = WhisperModel("small", device="cuda" if gpu else "cpu", compute_type="int8", cpu_threads=3, download_root=str(models), local_files_only=True)
# The ayat with the most words that were hardly heard come first: a cut in the recording takes several words with it.
doubtful = []
for file in times.glob("[0-9][0-9][0-9].json"):
    made = json.loads(file.read_text())
    for a in made["ayat"] if not only or made["surah"] in only else []:
        unheard = round(a["weak"] * len(words(said[made["surah"], a["ayah"]])))
        if unheard or a["score"] <= -0.5:
            doubtful.append((-unheard, a["score"], made["surah"], a))
for unheard, _, surah, a in sorted(doubtful, key=lambda d: d[:3]):
    name = f"{surah}:{a['ayah']}"
    if name in done:
        continue
    start = max(0, a["start"] / 1000 - 0.15); seconds = a["end"] / 1000 - start + 0.3
    raw = subprocess.run(["ffmpeg", "-v", "error", "-ss", str(start), "-t", str(seconds), "-i", str(mp3 / f"{surah:03}.mp3"), "-ac", "1", "-ar", "16000", "-f", "f32le", "-"], capture_output=True, check=True).stdout
    heard = " ".join(s.text.strip() for s in model.transcribe(np.frombuffer(raw, np.float32), language="de", beam_size=1, condition_on_previous_text=False)[0])
    with out.open("a") as f:
        f.write(json.dumps({"ayah": name, "score": a["score"], "unheard": -unheard, "seconds": round(seconds, 1), "heard": heard, "missing": missing(said[surah, a["ayah"]], heard)}, ensure_ascii=False) + "\n")
print("ALL HEARD", len(doubtful))
