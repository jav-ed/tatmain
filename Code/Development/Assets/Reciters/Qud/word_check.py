# /// script
# requires-python = ">=3.11"
# ///
"""Say, for each Arabic style of the app, in how many ayat our text counts as many words as QUD's word times do. Only counts are printed: QUD's data stays in Scratch.

A word is what the reader takes for one (WordLight.kt, wordRanges): what stands between two spaces and holds a letter. The Madani text carries the Bismillah in the first
ayah of a surah (not in 1 and 9), which QUD times on its own, so those four words are left out there. An ayah whose count differs keeps its ayah mark and lights no word.

    uv run Code/Development/Assets/Reciters/Qud/word_check.py                 # every zip in Scratch/Audit/Qud/Zip
    uv run Code/Development/Assets/Reciters/Qud/word_check.py --zips 3         # the first three, for a quick look
"""
import argparse
import gzip
import json
import sys
import zipfile
from pathlib import Path

REPO = Path(__file__).resolve().parents[5]
sys.path.insert(0, str(REPO / "Code/Development/Assets"))
import assets_library  # noqa: E402

TEXT = assets_library.ASSETS / "Text"


def words(text):
    return [token for token in text.split(" ") if any(char.isalpha() for char in token)]


def styles():
    """{style: {(surah, ayah): word count}} of the texts the app shows, read as the app imports them."""
    madani, indopak = {}, {}
    for line in (TEXT / "Tanzil/quran-uthmani.txt").read_text(encoding="utf-8").splitlines():
        parts = line.split("|")
        if len(parts) == 3 and parts[0].isdigit():
            surah, ayah = int(parts[0]), int(parts[1])
            skip = 4 if ayah == 1 and surah not in (1, 9) else 0
            madani[(surah, ayah)] = len(words(parts[2])) - skip
    for line in (TEXT / "QuranWBW/IP-M-ABA-WA.txt").read_text(encoding="utf-8").splitlines():
        ref, text = line.rstrip("\r").split("\t")
        surah, ayah = map(int, ref.split(":"))
        indopak[(surah, ayah)] = len(words(text))
    return {"Madani (Tanzil)": madani, "Indo-Pak signs (QuranWBW)": indopak}


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--zips", type=int, help="only the first N zips")
    args = parser.parse_args()
    zips = sorted((REPO / "Scratch/Audit/Qud/Zip").glob("*.zip"))[: args.zips]
    if not zips:
        sys.exit("No QUD zips in Scratch/Audit/Qud/Zip: fetch them first (see the readme of this folder).")
    counted = styles()
    differ = {name: set() for name in counted}
    ayat = 0
    for path in zips:
        with zipfile.ZipFile(path) as zipped:
            rows = json.loads(gzip.decompress(zipped.read("word_timestamps.json.gz")))["rows"]
        for ref, _, _, canonical, _, timed in rows:
            if not canonical:
                continue
            ayat += 1
            key = tuple(map(int, ref.split(":")))
            for name, counts in counted.items():
                if counts.get(key) != max(word for word, _, _ in timed):
                    differ[name].add(key)
    print(f"{len(zips)} voices, {ayat} timed ayat")
    for name, places in differ.items():
        print(f"{name}: {len(places)} ayat count other words than QUD: {', '.join(f'{s}:{a}' for s, a in sorted(places)[:20])}")


if __name__ == "__main__":
    main()
