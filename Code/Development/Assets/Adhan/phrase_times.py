# /// script
# requires-python = ">=3.11"
# dependencies = ["numpy"]
# ///
"""Time the phrases of each adhan voice from its pauses, for showing the phrase while it is called (Project_Manag/Docs/Azan/Adhan/Words).

A muezzin breathes between the phrases, so the pieces of sound left by the pauses are the phrases. Their number tells the shape:
the four opening Allahu Akbar come as two pieces or four, the closing two as one piece or two, and Fajr adds "as-salatu khayrun
mina-n-nawm" twice. So 12 to 15 pieces fit an adhan and 14 to 17 a Fajr adhan, each count one shape only. A voice whose count fits
no shape has phrases that run into each other (an echo, a reverb, a recording that is not one whole adhan) and gets no times.
The times are drafts until the owner has heard them on the page this writes.

    uv run Code/Development/Assets/Adhan/phrase_times.py              # the hosted voices and the active AlAdhan selection
    uv run Code/Development/Assets/Adhan/phrase_times.py --islamweb   # also Islamweb's candidates with good sound

The times are measured from the start of the file, not from where the app starts playing it (some AlAdhan voices play from a few seconds in).
phrase_file.py moves them into the app's file.
"""
import argparse
import base64
import html
import json
import subprocess
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parents[4]
sys.path.insert(0, str(REPO / "Code/Development/Assets"))
import assets_library  # noqa: E402
from pauses import BELOW_LOUD_DB, PAUSE_S, decibels, pieces  # noqa: E402

OUT = REPO / "Scratch/Audit/Adhan_Phrases"
TEMPLATE = REPO / "Code/Development/Duas/ours_sheet_template_adhan.txt"
HOSTED = assets_library.ASSETS / "Audio/Adhan"
# Malmö is the hosted Fajr recording (adhan_Voices.md); the others are called at the other four prayers.
HOSTED_FAJR = {"malmo-2012"}
ALADHAN = REPO / "Scratch/Audit/Adhan_AlAdhan"
ISLAMWEB = REPO / "Scratch/Audit/Adhan_Islamweb"

# Tried in this order until the pieces fit an adhan: the plain settings first, then a floor closer to the voice (for a reverb or a
# hall) and shorter pauses (for a muezzin who breathes quickly). Every try stays a draft for the ear.
TRIES = [(BELOW_LOUD_DB, PAUSE_S), (24, PAUSE_S), (18, PAUSE_S), (24, 0.45), (18, 0.45), (12, 0.45), (12, 0.3)]

MIDDLE = ["shahada-tawhid"] * 2 + ["shahada-risalah"] * 2 + ["hayya-salah"] * 2 + ["hayya-falah"] * 2


def shape(count, fajr):
    """The phrase id of each piece, or None when the count fits no adhan."""
    extra = ["salatu-khayr"] * 2 if fajr else []
    for opening in (2, 4):
        for closing in (1, 2):
            ids = ["allahu-akbar"] * opening + MIDDLE + extra + ["allahu-akbar"] * closing + ["la-ilaha"]
            if len(ids) == count:
                return ids
    return None


# A count that fits can still be luck: a cough split off one phrase while two others ran together. So a cut is only plausible when no
# piece is far shorter or longer than the voice's usual phrase. The last piece (La ilaha illallah) may be short, many call it quickly.
SHORTEST, LONGEST = 0.35, 2.2


def plausible(cut):
    lengths = [b - a for a, b in cut]
    usual = sorted(lengths)[len(lengths) // 2]
    return all(n <= LONGEST * usual for n in lengths) and all(n >= SHORTEST * usual for n in lengths[:-1])


def best_cut(path, fajr):
    """The first try whose pieces fit an adhan and look plausible; else the first that only fits (doubtful); else nothing."""
    db = decibels(path)
    fitting = None
    for below, pause in TRIES:
        cut = pieces(path, below, pause, db)
        ids = shape(len(cut), fajr)
        if not ids:
            continue
        how = f"floor {below} dB, pause {pause} s"
        if plausible(cut):
            return cut, ids, how, False
        fitting = fitting or (cut, ids, how, True)
    return fitting or (None, None, None, None)


def titles():
    """Our transliteration of each phrase, from the paste sheet's template (one place for those words)."""
    found, current = {}, None
    for line in TEMPLATE.read_text().splitlines():
        if line.startswith("# ---- "):
            current = line.strip("# -")
        elif line.startswith("title:") and current:
            found[current] = line.split(":", 1)[1].strip()
    if len(found) != 7:
        raise SystemExit(f"{TEMPLATE} should name 7 phrases with a title each, it names {len(found)}: {sorted(found)}")
    return found


def voices(with_islamweb):
    found = []
    for path in sorted(HOSTED.glob("*")):
        if path.suffix in {".ogg", ".mp3", ".webm"}:
            found.append((path.stem, f"hosted {path.stem}", path, path.stem in HOSTED_FAJR))
    # Scratch can still hold recordings retired from the app. Follow the shipped catalogue.
    catalogue = REPO / "shared/src/commonMain/composeResources/files/downloads/adhan_aladhan.txt"
    for row in catalogue.read_text().splitlines():
        if row and not row.startswith("#"):
            key = row.split("|", 1)[0]
            found.append((key, f"AlAdhan {key}", ALADHAN / f"{key}.mp3", False))
    if with_islamweb:
        rows = [line.split("\t") for line in (ISLAMWEB / "measured.tsv").read_text().splitlines()[1:]]
        for r in rows:
            if r[3] != "-" and int(r[3]) >= 59:
                found.append((f"islamweb-{r[0]}", f"Islamweb {r[0]} {r[1]}", ISLAMWEB / f"{r[0]}.mp3", "fajr" in r[1].lower()))
    # The id is the voice's id in the app (the hosted catalog's and adhan_aladhan.txt's), so the times can be joined to it.
    for _, name, path, _ in found:
        if not path.exists():
            raise SystemExit(f"{name}: {path} is missing; fetch it first (aladhan.py, islamweb.py, or the Quran_Resources fetcher).")
    return found


def small(path):
    """The whole recording as a small MP3 inside the page, so the page opens on a phone too. For listening only."""
    done = subprocess.run(["ffmpeg", "-v", "error", "-i", str(path), "-ac", "1", "-b:a", "32k", "-f", "mp3", "-"], capture_output=True)
    if done.returncode:
        raise SystemExit(f"ffmpeg could not read {path}: {done.stderr.decode()[:500]}")
    return base64.b64encode(done.stdout).decode()


PLAYER = """<script>
function play(id,a,b){const el=document.getElementById(id);document.querySelectorAll('audio').forEach(x=>x.pause());
el.currentTime=a;el.play();el.ontimeupdate=()=>{if(el.currentTime>=b){el.pause();el.ontimeupdate=null}}}
</script>"""
STYLE = ("<style>body{font-family:sans-serif;max-width:760px;margin:auto;padding:16px}section{border-bottom:1px solid #ddd;padding:10px 0}"
         "audio{width:100%}button{margin:3px;padding:8px 10px;border-radius:8px;border:1px solid #999;background:#f6f6f6;font-size:15px}"
         ".bad{color:#a33}</style>")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--islamweb", action="store_true", help="also Islamweb's candidates with at least 59 kbps")
    args = parser.parse_args()
    names = titles()
    OUT.mkdir(parents=True, exist_ok=True)
    table, cards, timed = ["voice\tfajr\tdoubtful\tpieces\tphrase\tstart s\tend s"], [], {}
    for number, (voice, name, path, fajr) in enumerate(voices(args.islamweb), start=1):
        cut, ids, how, doubtful = best_cut(path, fajr)
        print(f"{name}: " + (f"{len(cut)} phrases, {'DOUBTFUL' if doubtful else 'timed'} ({how})" if ids else "no clean shape"))
        if not ids:
            table.append(f"{name}\t{fajr}\t-\t-\t-\t-\t-")
            cards.append(f'<section><h3>{number}. {html.escape(name)}</h3><p class=bad>no setting cuts it into the phrases of an adhan: no times.</p></section>')
            continue
        timed[voice] = {"doubtful": doubtful, "phrases": [{"phrase": i, "start_ms": round(a * 1000), "end_ms": round(b * 1000)} for i, (a, b) in zip(ids, cut)]}
        table += [f"{name}\t{fajr}\t{doubtful}\t{len(cut)}\t{i}\t{a:.2f}\t{b:.2f}" for i, (a, b) in zip(ids, cut)]
        key = f"v{number}"
        buttons = "".join(f'<button onclick="play(\'{key}\',{a:.2f},{b:.2f})">{k + 1}. {html.escape(names[i])}</button>' for k, (i, (a, b)) in enumerate(zip(ids, cut)))
        cards.append(f'<section><h3>{number}. {html.escape(name)}</h3><p>{len(cut)} phrases{" (Fajr)" if fajr else ""}, cut at {how}.{" <b class=bad>Doubtful: some phrase is far shorter or longer than the others.</b>" if doubtful else ""} Each button plays its phrase only.</p>'
                     f'<audio id={key} controls preload="none" src="data:audio/mpeg;base64,{small(path)}"></audio><div>{buttons}</div></section>')
    (OUT / "times.tsv").write_text("\n".join(table) + "\n")
    (OUT / "times.json").write_text(json.dumps(timed, indent=1, ensure_ascii=False) + "\n")
    head = ("<h1>Phrases of the adhan voices, for hearing</h1><p>Each button should play exactly the phrase on it, from its first sound to its last. "
            "Tell the numbers of the voices where a button is wrong.</p>")
    page = OUT / "phrases.html"
    page.write_text(f"<!doctype html><meta charset=utf-8><meta name=viewport content='width=device-width'>{STYLE}{PLAYER}{head}{''.join(cards)}")
    sure = sum(not v["doubtful"] for v in timed.values())
    print(f"{sure} of {len(cards)} voices timed, {len(timed) - sure} doubtful: {OUT / 'times.tsv'}; page {page} ({page.stat().st_size / 1e6:.1f} MB)")


if __name__ == "__main__":
    main()
