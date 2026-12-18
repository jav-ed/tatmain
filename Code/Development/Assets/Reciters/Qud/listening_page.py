# /// script
# requires-python = ">=3.11"
# dependencies = ["numpy"]
# ///
"""Make one page for the owner's ear: the openings of shifted files, and ayat cut exactly at QUD's times. For Scratch only.

The page holds recitation and is cut by QUD's times, so it is never committed, published or sent on. The files must have been
fetched by start_offset.py. A shift is added to QUD's times, in seconds. Needs ffmpeg.

    uv run Code/Development/Assets/Reciters/Qud/listening_page.py --out Scratch/Audit/Qud/listening.html \
        --openings mp3quran.92:70 ... --ayat mp3quran.219:70:20=Scratch/Audit/Qud/Zip/NAME.zip[+3.3] ...
    uv run Code/Development/Assets/Reciters/Qud/listening_page.py --out Scratch/Audit/Qud/missing.html --faulty Scratch/Audit/Qud/Zip --around 0

--faulty finds by itself every ayah QUD left out in our voices and fetches those surahs. An ayah the owner hears whole and right goes into HEARD of select_voices.py.
"""
import argparse
import base64
import html
import json
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parents[5]
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
import assets_library  # noqa: F401,E402  (puts the tools of Quran_Resources on the import path)
from Sound.decode import cut_mp3  # noqa: E402
from qud_zip import canonical, missing, open_zip  # noqa: E402
AUDIO = REPO / "Scratch/Audit/Qud/Audio"
OPENING = 14
HEARD = ["Ayah 1 at once", "Silence, then ayah 1", "The basmala, then ayah 1", "Silence, then the basmala", "The isti'adha (refuge from the devil), then the basmala", "Something else"]
FAULT = ["Whole and correct", "A word or a part is repeated", "A word or a part is missing", "A mistake, then put right", "A mistake that stays", "Noise or a cut in the sound", "Not sure"]
SITS = ["Starts and ends right", "The first word is cut", "The last word is cut", "The ayah before or after is heard", "Another ayah"]

STYLE = """
:root{--bg:#f7f6f2;--card:#fff;--ink:#1d2421;--soft:#5d6762;--line:#dfe2dc;--key:#1f6b52}
@media(prefers-color-scheme:dark){:root{--bg:#141816;--card:#1d2320;--ink:#e8ece9;--soft:#9aa5a0;--line:#323a36;--key:#6fc3a3}}
*{box-sizing:border-box}body{margin:0;background:var(--bg);color:var(--ink);font:16px/1.5 system-ui,sans-serif}
main{max-width:720px;margin:0 auto;padding:32px 16px 96px}h1{font-size:26px;margin:0 0 8px}h2{font-size:19px;margin:40px 0 4px}
p{margin:0 0 12px;color:var(--soft)}section>article{background:var(--card);border:1px solid var(--line);border-radius:12px;padding:16px;margin:12px 0}
h3{margin:0 0 8px;font-size:16px}audio{width:100%;margin-bottom:8px}label{display:flex;gap:10px;align-items:center;min-height:36px;cursor:pointer}
input{accent-color:var(--key)}button{font:inherit;padding:12px 20px;border:0;border-radius:10px;background:var(--key);color:var(--bg);cursor:pointer}
textarea{width:100%;min-height:140px;margin-top:16px;font:14px/1.5 ui-monospace,monospace;background:var(--card);color:var(--ink);border:1px solid var(--line);border-radius:10px;padding:12px}
"""
SCRIPT = """
document.querySelector('button').onclick=()=>{
  const lines=[...document.querySelectorAll('article')].map(a=>a.dataset.name+': '+(a.querySelector('input:checked')?.value??'not heard'));
  const box=document.querySelector('textarea');box.value=lines.join('\\n');box.select();navigator.clipboard?.writeText(box.value)};
document.addEventListener('play',e=>document.querySelectorAll('audio').forEach(a=>a!==e.target&&a.pause()),true);
"""


def cut(path, start, length):
    try:
        return base64.b64encode(cut_mp3(path, start, length)).decode()
    except ValueError as failed:
        raise SystemExit(str(failed)) from failed


def clip(voice, surah, start, length):
    path = AUDIO / voice / f"{surah:03d}.mp3"
    if not path.exists():
        raise SystemExit(f"{path} is not here: fetch it first with start_offset.py {voice}=ZIP --surahs {surah}")
    return cut(path, start, length)


def voice_name(voice):
    return json.loads((REPO / f"Code/Development/Assets/Reciters/Verified/{voice}.json").read_text())["source"]["name"]


def card(name, sound, answers):
    choices = "".join(f'<label><input type="radio" name="{html.escape(name)}" value="{html.escape(a)}">{html.escape(a)}</label>' for a in answers)
    return f'<article data-name="{html.escape(name)}"><h3>{html.escape(name)}</h3><audio controls preload="metadata" src="data:audio/mpeg;base64,{sound}"></audio>{choices}</article>'


def ayah_card(entry):
    place, rest = entry.split("=")
    voice, surah, ayah = place.split(":")
    zip_path, _, shift = rest.partition("+")
    found = [row for row in canonical(open_zip(zip_path)[1])[int(surah)] if row[0] == int(ayah)]
    if len(found) != 1:
        raise SystemExit(f"{zip_path} has {len(found)} usable rows for {surah}:{ayah}: take another ayah.")
    start, end = found[0][1] / 1000 + float(shift or 0), found[0][2] / 1000 + float(shift or 0)
    name = f"{voice_name(voice)}, {surah}:{ayah}" + (f", moved by {shift} s" if shift else "")
    return card(name, clip(voice, int(surah), start, end - start), SITS)


def missing_card(entry, around):
    """An ayah QUD left out: the sound between its neighbours, with a few seconds around, above the same ayah of another recording when one is given."""
    name, path, place, zip_path, *reference = entry.split("|")
    surah, ayah = place.split(":")
    rows = canonical(open_zip(zip_path)[1])[int(surah)]
    before, after = ([row for row in rows if row[0] == int(ayah) + step] for step in (-1, 1))
    if len(before) != 1 or len(after) != 1:
        raise SystemExit(f"{zip_path} has no single row on both sides of {place}.")
    start, end = before[0][2] / 1000 - around, after[0][1] / 1000 + around
    body = card(f"{name}, {place}", cut(path, start, end - start), FAULT)
    if not reference:
        return body
    other = base64.b64encode(Path(reference[0]).read_bytes()).decode()
    return body.replace("</audio>", f'</audio><p>The same ayah in the recording we use today:</p><audio controls preload="metadata" src="data:audio/mpeg;base64,{other}"></audio>', 1)


def faulty_entries(zips):
    """--missing entries for every ayah QUD left out in a surah of our voices (Qud/selection.json, "faulty"), with the surah fetched from MP3Quran into Scratch and held
    against the evidence. An ayah without a neighbour on both sides cannot be filled between them: it is listed, not heard."""
    from start_offset import fetch  # noqa: E402  (downloads into the same Scratch folder and checks size and SHA-256)
    sys.path.insert(0, str(REPO / "Code/Development/Assets"))
    from assets_manifest import REPO as ASSETS
    from fetch_audio import ayah_counts
    counts = dict(enumerate(ayah_counts(ASSETS), 1))
    voices = json.loads((REPO / "Code/Development/Assets/Reciters/Qud/selection.json").read_text())["voices"]
    entries, unfillable = [], []
    for voice, record in voices.items():
        if not record["faulty"]:
            continue
        evidence = json.loads((REPO / f"Code/Development/Assets/Reciters/Verified/{voice}.json").read_text())["surahs"]
        zip_path = zips / f"{record['recitation']}.zip"
        times = open_zip(zip_path)[1]
        for surah in record["faulty"]:
            listed = {ayah for ayah, _, _ in canonical(times)[surah]}
            for ayah in missing(times, surah, counts[surah]):
                if ayah - 1 not in listed or ayah + 1 not in listed:
                    unfillable.append(f"{voice_name(voice)} ({voice}) {surah}:{ayah}")
                    continue
                path = fetch(voice, surah, evidence[str(surah)])
                entries.append(f"{voice_name(voice)} ({voice})|{path}|{surah}:{ayah}|{zip_path}")
    return entries, unfillable


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--openings", nargs="*", default=[], help="voice:surah")
    parser.add_argument("--ayat", nargs="*", default=[], help="voice:surah:ayah=zip, with +seconds at the end for a shift")
    parser.add_argument("--missing", nargs="*", default=[], help="name|mp3 of the surah|surah:ayah|zip|mp3 of the ayah in another recording: an ayah QUD left out")
    parser.add_argument("--faulty", type=Path, help="the folder of QUD's zips: one card for every ayah QUD left out in our voices, found by itself")
    parser.add_argument("--around", type=float, default=6, help="seconds before and after an ayah of --missing; 0 cuts exactly between its neighbours")
    args = parser.parse_args()
    unfillable = []
    if args.faulty:
        found, unfillable = faulty_entries(args.faulty)
        args.missing += found
    missing = [missing_card(entry, args.around) for entry in args.missing]
    openings = []
    for entry in args.openings:
        voice, surah = entry.split(":")
        openings.append(card(f"{voice_name(voice)}, surah {surah}, the opening", clip(voice, int(surah), 0, OPENING), HEARD))
    ayat = [ayah_card(entry) for entry in args.ayat]
    args.out.write_text(f"""<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Listening check</title><style>{STYLE}</style><main><h1>Listening check</h1>
<p>{len(openings) + len(ayat) + len(missing)} short clips from MP3Quran's files. Best with headphones. At the end, press the button and paste the lines into the chat.</p>
<section{'' if openings else ' hidden'}><h2>The openings</h2><p>Listen to the first {OPENING} seconds. What is heard before ayah 1 begins?</p>{''.join(openings)}</section>
<section{'' if missing else ' hidden'}><h2>Ayat without a time</h2><p>{f'Each clip begins {args.around:g} seconds before the ayah, with the end of the one before it, and goes on {args.around:g} seconds into the next.' if args.around else 'Each clip is cut where the ayah before ends and the ayah after begins.'} Is the ayah recited whole and correctly? Compare with the Quran.</p>{''.join(missing)}{f"<p>Not on this page, because no ayah on both sides has a time: {html.escape(', '.join(unfillable))}.</p>" if unfillable else ''}</section>
<section{'' if ayat else ' hidden'}><h2>Single ayat</h2><p>Each clip is cut exactly where QUD says the ayah begins and ends. Compare with the ayah in the Quran: is the first word whole, is the last word whole, and is nothing else heard? A breath or the echo of the last word is fine.</p>{''.join(ayat)}</section>
<p></p><button>Copy my answers</button><textarea aria-label="Answers" readonly></textarea></main><script>{SCRIPT}</script></html>""")
    print(f"{args.out}: {len(openings)} openings, {len(ayat)} ayat, {args.out.stat().st_size / 1e6:.1f} MB")


if __name__ == "__main__":
    main()
