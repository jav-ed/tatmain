# /// script
# dependencies = ["numpy", "scipy"]
# ///
"""A page on which the owner compares the readers of one language by ear: the same passages from each, at one loudness, with an answer per voice to copy into the chat.

uv run Code/Development/Speech/Spoken_Translations/listening_page.py Code/Development/Speech/Spoken_Translations/Listening/english.toml

Writes Scratch/Spoken_Translations/<name>_voices.html, one file with the sound inside, so it opens on a phone too. The recordings stay in Scratch and are not changed; only what the page plays is leveled, like
in the app. The page names surah and ayah and holds no text of the Quran or of a translation.
"""
import base64
import html
import re
import subprocess
import sys
import tempfile
import tomllib
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import numpy as np

ROOT = Path(__file__).resolve().parents[4]
sys.path.insert(0, str(ROOT / "Code/Development/Assets"))
import assets_library  # noqa: E402, F401  (puts Quran_Resources' Code/ on the path)
from Sound.loudness import leveled, loudness  # noqa: E402
from Sound.voice_loudness import RATE, sound_of  # noqa: E402

HELD = ROOT / "Scratch/Research/Translation_Audio/listening"
LEVEL = -14.0  # as in the app (VoiceLoudness.kt)
BETWEEN = 0.4  # seconds between two ayat
SURAHS = {1: "Al-Faatiha", 2: "Al-Baqara", 67: "Al-Mulk", 93: "Ad-Dhuhaa", 112: "Al-Ikhlaas"}  # spelled as in the app

STYLE = """
:root{color-scheme:light dark;--paper:#faf6ec;--ink:#1d2421;--soft:#5f665f;--line:#ded5c0;--green:#0f5c4a;--on:#fff}
@media(prefers-color-scheme:dark){:root{--paper:#101917;--ink:#ece6d8;--soft:#a3aaa2;--line:#2c3a35;--green:#4fb79a;--on:#08110f}}
*{box-sizing:border-box}body{margin:0;background:var(--paper);color:var(--ink);font:17px/1.55 system-ui,sans-serif}main{max-width:680px;margin:0 auto;padding:40px 20px 72px}
h1,h2,h3{font-family:Georgia,serif;font-weight:500;line-height:1.25;text-wrap:balance}h1{font-size:34px;margin:0 0 8px}h2{font-size:23px;margin:56px 0 4px}h3{font-size:21px;margin:0}p{margin:0;color:var(--soft)}
section{padding:28px 0;border-top:1px solid var(--line)}h2+p{margin-bottom:24px}.passage{display:grid;grid-template-columns:9.5em 1fr;gap:4px 14px;align-items:center;margin-top:14px}audio{width:100%;height:40px}
fieldset{border:0;padding:0;margin:20px 0 0;display:flex;flex-wrap:wrap;gap:10px}legend{padding:0;margin-bottom:8px}label.pick{border:1px solid var(--line);border-radius:12px;padding:10px 16px;cursor:pointer}
label.pick:has(:checked){background:var(--green);border-color:var(--green);color:var(--on)}label.pick:has(:focus-visible){outline:3px solid var(--green);outline-offset:2px}.pick input{position:absolute;opacity:0}
input[type=text],textarea{width:100%;font:inherit;color:inherit;background:transparent;border:1px solid var(--line);border-radius:12px;padding:10px 14px;margin-top:12px}
button{font:inherit;background:var(--green);color:var(--on);border:0;border-radius:12px;padding:14px 22px;cursor:pointer}textarea{min-height:150px}
@media(max-width:520px){.passage{grid-template-columns:1fr}}
"""
SCRIPT = """
const players=[...document.querySelectorAll('audio')];players.forEach(p=>p.addEventListener('play',()=>players.forEach(o=>o!==p&&o.pause())));
const key=document.title,held=JSON.parse(localStorage.getItem(key)||'{}'),cards=[...document.querySelectorAll('section')];
cards.forEach(c=>{const had=held[c.id]||{pick:c.dataset.pick};c.querySelectorAll('input[type=radio]').forEach(r=>r.checked=r.value===had.pick);c.querySelector('input[type=text]').value=had.note||''});
const read=()=>Object.fromEntries(cards.map(c=>[c.id,{pick:c.querySelector(':checked')?.value||'',note:c.querySelector('input[type=text]').value}]));
document.addEventListener('input',()=>localStorage.setItem(key,JSON.stringify(read())));
document.querySelector('button').onclick=async e=>{const a=read(),t=key+'\\n'+cards.map(c=>c.dataset.name+': '+(a[c.id].pick||'no answer')+(a[c.id].note?' ('+a[c.id].note+')':'')).join('\\n'),box=document.querySelector('textarea');
box.value=t;box.hidden=false;box.select();try{await navigator.clipboard.writeText(t);e.target.textContent='Copied, now paste it into the chat'}catch{e.target.textContent='Please copy the text below'}};
"""


def fetched(voice, name):
    file = HELD / voice["id"] / f"{name}.mp3"
    if not file.exists():
        file.parent.mkdir(parents=True, exist_ok=True)
        ask = urllib.request.Request(voice["address"].format(a=name, s=name), headers={"User-Agent": "audio-check/1.0"})
        with urllib.request.urlopen(ask, timeout=60) as reply:
            file.write_bytes(reply.read())
    sound = sound_of(file)
    return sound if sound.shape[1] == 1 else sound.mean(axis=1, keepdims=True)


def passage(voice, asked):
    """Its title and its sound: "93:1-11" is joined from a file per ayah, "93" is the file of the whole surah."""
    surah, first, last = re.fullmatch(r"(\d+)(?::(\d+)-(\d+))?", asked).groups()
    title = f"{SURAHS[int(surah)]} {asked}".replace("255-255", "255")
    if not first:
        return title, fetched(voice, f"{int(surah):03}")
    parts = []
    for ayah in range(int(first), int(last) + 1):
        parts += [fetched(voice, f"{int(surah):03}{ayah:03}"), np.zeros((int(RATE * BETWEEN), 1))]
    return title, np.concatenate(parts[:-1])


def encoded(sound):
    # Into a file, not a pipe: only then ffmpeg can write the length into the head, and a player without it cannot jump.
    with tempfile.NamedTemporaryFile(suffix=".webm") as file:
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "1", "-i", "-", "-c:a", "libopus", "-b:a", "48k", file.name], input=sound.astype(np.float32).tobytes(), check=True)
        return base64.b64encode(Path(file.name).read_bytes()).decode()


def card(voice):
    passages = [passage(voice, asked) for asked in voice["passages"]]
    now = loudness(np.concatenate([sound for _, sound in passages]), RATE)
    rows = ""
    for title, sound in passages:
        ready, _ = leveled(sound, RATE, LEVEL - now)
        rows += f'<div class="passage"><span>{html.escape(title)}</span><audio controls preload="none" aria-label="{html.escape(voice["name"] + ", " + title)}" src="data:audio/webm;base64,{encoded(ready)}"></audio></div>'
    picks = "".join(f'<label class="pick"><input type="radio" name="{voice["id"]}" value="{pick}">{pick}</label>' for pick in ("Yes", "Maybe", "No"))
    print(f'{voice["name"]:36} {now:6.1f} LUFS, {sum(map(len, (s for _, s in passages))) / RATE:4.0f} s', flush=True)
    return (f'<section id="{voice["id"]}" data-name="{html.escape(voice["name"])}" data-pick="{voice.get("pick", "")}"><h3>{html.escape(voice["name"])}</h3><p>Translation: {html.escape(voice["reads"])}</p>{rows}'
            f'<fieldset><legend>Would you like to hear this voice in the app?</legend>{picks}</fieldset><input type="text" placeholder="What did you notice?" aria-label="Note on {html.escape(voice["name"])}"></section>')


def main():
    spec = Path(sys.argv[1])
    page = tomllib.loads(spec.read_text())
    with ThreadPoolExecutor(3) as pool:
        cards = {voice["id"]: pool.submit(card, voice) for group in page["group"] for voice in group["voice"]}
    body = "".join(f'<h2>{html.escape(group["title"])}</h2><p>{html.escape(group["note"])}</p>' + "".join(cards[voice["id"]].result() for voice in group["voice"]) for group in page["group"])
    out = ROOT / f"Scratch/Spoken_Translations/{spec.stem}_voices.html"
    out.write_text(f'<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>{html.escape(page["title"])}</title><style>{STYLE}</style><main>'
                   f'<h1>{html.escape(page["title"])}</h1><p>All voices play at the same loudness, so only the voice itself counts. Is it a person, is it clear, and would you like to listen to it for long?</p>{body}'
                   f'<button type="button">Copy my answers</button><textarea hidden readonly aria-label="Your answers"></textarea></main><script>{SCRIPT}</script></html>')
    print(out.relative_to(ROOT), f"{out.stat().st_size / 1e6:.1f} MB")


if __name__ == "__main__":
    main()
