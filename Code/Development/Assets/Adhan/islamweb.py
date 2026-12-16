# /// script
# requires-python = ">=3.11"
# dependencies = ["numpy"]
# ///
"""List the adhans Islamweb publishes (www.islamweb.net/en/adhan, each with its own download button), fetch them into Scratch and measure
each one: length, bitrate, and how many phrases its pauses cut it into. For choosing candidates only: nothing here goes into the app.

A clean adhan splits into 12 pieces by its pauses (14 at Fajr), since a muezzin calls each pair of Allahu Akbar in one breath; that count
says the pauses are clean enough for phrase times of our own. A count far from it says the phrases run into each other (an echo, a
mosque's reverb) or the file is not one whole adhan. The owner's ear decides.
Needs ffmpeg.

    uv run Code/Development/Assets/Adhan/islamweb.py              # list, fetch what is missing, measure, write the table
    uv run Code/Development/Assets/Adhan/islamweb.py --list-only  # only the list of the site
    uv run Code/Development/Assets/Adhan/islamweb.py --extra Scratch/Audit/Adhan_Islamweb/extra.tsv

The site's paging reaches only part of its list, and which part changes (101 of 117 on 2026-12-03); --extra adds items seen on its page once.
    uv run Code/Development/Assets/Adhan/islamweb.py --page Scratch/Audit/Adhan_Islamweb/listen.html  # the page for the owner's ear
"""
import argparse
import base64
import subprocess
import html
import re
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

REPO = Path(__file__).resolve().parents[4]
sys.path.insert(0, str(REPO / "Code/Development/Assets"))
import assets_library  # noqa: F401,E402  (puts the tools of Quran_Resources on the import path)
from Sound.probe import facts  # noqa: E402
from pauses import pieces as phrases  # noqa: E402

PAGES = "https://www.islamweb.net/en/adhan?page={n}"
FOLDER = REPO / "Scratch/Audit/Adhan_Islamweb"
ITEM = re.compile(r'<li class="sitems.*?<h2><a>(.*?)</a></h2>.*?id_data="(\d+)".*?data-file="([^"]+)"', re.S)


def site_list():
    """The site orders its list anew on each visit, so one pass over the pages misses some (101 of 117 on 2026-12-03). The pages are read
    again until a whole pass brings nothing new."""
    seen = {}
    for sweep in range(1, 11):
        before = len(seen)
        for n in range(1, 50):
            request = urllib.request.Request(PAGES.format(n=n), headers={"User-Agent": "Mozilla/5.0 (adhan candidate list)"})
            page = urllib.request.urlopen(request, timeout=60).read().decode("utf-8")
            found = [(html.unescape(name).strip(), int(i), url) for name, i, url in ITEM.findall(page)]
            if len(found) < 2:
                break
            for row in found:
                seen.setdefault(row[1], row)
            time.sleep(1)
        if sweep > 1 and len(seen) == before:
            break
    if not seen:
        raise SystemExit("Islamweb's adhan page lists nothing: its markup changed, look at the page and fix ITEM.")
    return list(seen.values())


def fetch(url, target):
    """Islamweb's CDN answers only a request from its own page (hotlink protection: without the referer it sends a web page, 2026-12-03).
    So this fetches as that page plays it, for listening here only. The app may not fetch from it without Islamweb's yes."""
    request = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0", "Referer": "https://www.islamweb.net/en/adhan"})
    with urllib.request.urlopen(request, timeout=120) as answer:
        kind = answer.headers.get("Content-Type", "")
        data = answer.read()
    if not kind.startswith("audio/"):
        raise SystemExit(f"{url} answered {kind!r}, not audio: the CDN's rule changed, look at it before going on.")
    target.write_bytes(data)


# Recordings of the Haram, Madinah, Al-Aqsa and the great reciters of Egypt: on the page even at 16 kbps, marked as such, because the owner may want them asked for anyway.
FAMOUS = {1, 2, 3, 122647, 122648, 6, 122646, 7, 8, 122665, 88639}
CLIP_S = 40


def clip(path):
    """The first seconds of a recording as a small MP3 in the page itself, so the page opens on a phone too. For listening only."""
    done = subprocess.run(["ffmpeg", "-v", "error", "-i", str(path), "-t", str(CLIP_S), "-ac", "1", "-b:a", "64k", "-f", "mp3", "-"], capture_output=True)
    if done.returncode:
        raise SystemExit(f"ffmpeg could not cut {path}: {done.stderr.decode()[:500]}")
    return base64.b64encode(done.stdout).decode()


def page(out):
    """One card per candidate: good sound (at least 59 kbps) with clean pauses (10 to 15 phrases), then the famous ones whatever their sound."""
    rows = [line.split("\t") for line in (FOLDER / "measured.tsv").read_text().splitlines()[1:]]
    rows = [r for r in rows if not r[2].startswith("gone")]
    good = [r for r in rows if int(r[3]) >= 59 and 10 <= int(r[4]) <= 15]
    famous = [r for r in rows if int(r[0]) in FAMOUS and r not in good]
    cards = []
    for number, r in enumerate(good + famous, start=1):
        note = f"{r[2]} s, {r[3]} kbps, {r[4]} phrases by its pauses" + (" · <b>low quality (16 kbps)</b>" if int(r[3]) < 32 else "")
        cards.append(f'<section><h3>{number}. {html.escape(r[1])}</h3><p>{note} · Islamweb id {r[0]}</p>'
                     f'<audio controls preload="none" src="data:audio/mpeg;base64,{clip(FOLDER / (r[0] + ".mp3"))}"></audio></section>')
    head = (f"<h1>Adhans of Islamweb, for choosing</h1><p>The first {CLIP_S} seconds of each. 1 to {len(good)}: good sound with clean pauses. "
            f"{len(good) + 1} to {len(good) + len(famous)}: the Haram, Madinah, Al-Aqsa and the reciters of Egypt, mostly in poor copies. Tell the numbers you like.</p>")
    style = "<style>body{font-family:sans-serif;max-width:720px;margin:auto;padding:16px}section{border-bottom:1px solid #ddd;padding:8px 0}audio{width:100%}</style>"
    out.write_text(f"<!doctype html><meta charset=utf-8><meta name=viewport content='width=device-width'>{style}{head}{''.join(cards)}")
    print(f"{out}: {len(cards)} cards, {out.stat().st_size / 1e6:.1f} MB")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--list-only", action="store_true")
    parser.add_argument("--page", type=Path, help="write the listening page from the measured table, nothing fetched")
    parser.add_argument("--extra", type=Path, help="id, name, address of the site's own page, one per line with tabs: items the paging no longer reaches")
    args = parser.parse_args()
    FOLDER.mkdir(parents=True, exist_ok=True)
    if args.page:
        page(args.page)
        return
    rows = site_list()
    if args.extra:
        known = {i for _, i, _ in rows}
        for line in args.extra.read_text().splitlines():
            i, name, url = line.split("\t")
            if int(i) not in known:
                rows.append((name, int(i), url))
    (FOLDER / "list.tsv").write_text("".join(f"{i}\t{name}\t{url}\n" for name, i, url in rows))
    print(f"{len(rows)} adhans listed in {FOLDER / 'list.tsv'}")
    if args.list_only:
        return
    table = ["id\tname\tseconds\tkbps\tphrases\tfirst sound s"]
    for name, i, url in rows:
        target = FOLDER / f"{i}.mp3"
        if not target.exists():
            try:
                fetch(url, target)
            except urllib.error.HTTPError as error:
                # A file the site still lists but no longer holds: written into the table as such, so nobody chooses it.
                table.append(f"{i}\t{name}\tgone at the source ({error.code})\t-\t-\t-")
                print(table[-1])
                continue
            time.sleep(0.5)
        info = facts(target)
        pieces = phrases(target)
        first = round(pieces[0][0], 1) if pieces else "-"
        table.append(f"{i}\t{name}\t{info['seconds']:.0f}\t{info.get('kbps', '-')}\t{len(pieces)}\t{first}")
        print(table[-1])
    (FOLDER / "measured.tsv").write_text("\n".join(table) + "\n")
    print(f"Table: {FOLDER / 'measured.tsv'}")


if __name__ == "__main__":
    main()
