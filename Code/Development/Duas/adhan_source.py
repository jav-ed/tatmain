#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Import the Arabic of the adhan's phrases from the published text of Sunan Abu Dawud, cut by word position, so that no agent types it.

The owner chose this route (2026-12-03, in the design session): a verified published text, imported by script with the source named, and checked by the owner once.
The text is the open hadith-api (fawazahmed0/hadith-api, Unlicense), pinned to one commit, the same Abu Dawud as on sunnah.com, which answers scripts with a challenge.

    uv run Code/Development/Duas/adhan_source.py [--dry-run]      fetch, cut, check and write the rows as drafts (the file of ours, its register)

Each phrase is cut from the hadith's own characters, from the first letter of its first word to the last letter of its last word, nothing normalised. The adhan says most
phrases twice, so each cut is compared with its second saying in the same hadith: a word position that slipped gives two different cuts and stops the import. Our lines
(transliteration, meaning) come from the template of the paste sheet. A row is checked only by ours_import.py --kind adhan --approve, on the owner's word.
"""
import argparse
import hashlib
import json
import re
import sys
import urllib.request

import ours_file as of
import ours_import as oi

COMMIT = "df57907be35291c91ad6a6691180e22ca9920784"  # the branch "1" of hadith-api on 2026-12-03; a new commit is taken on purpose, never by itself
URL = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@" + COMMIT + "/editions/ara-abudawud/{number}.json"
# The SHA-256 of each file as fetched on 2026-12-03: the text under the cuts below. A file that differs stops the import.
FILES = {
    499: "b04a267e44dcd4bdff611e72197298b4112cc818fc9f7c9543523f007c2f1c97",
    501: "df5d3347d4b2b467d3cd5b1408fb66bd1e5775b5921b69462ba819226f68ed3b",
}
# Word positions (counted from 0, a word is a run without spaces) of each phrase and of its second saying in the same hadith.
# 499: the adhan as taught to Abdullah ibn Zayd in his dream; La ilaha illallah is said once there, so its twin is the same words in the iqamah of 499.
# 501: Abu Mahdhurah's adhan with "prayer is better than sleep" in the first adhan of the morning (graded Sahih by Al-Albani; 500 is graded weak by Al-Arnaut).
CUTS = {
    "allahu-akbar": (499, (94, 95), (96, 97)),
    "shahada-tawhid": (499, (102, 107), (108, 113)),
    "shahada-risalah": (499, (114, 118), (119, 123)),
    "hayya-salah": (499, (124, 126), (127, 129)),
    "hayya-falah": (499, (130, 132), (133, 135)),
    "salatu-khayr": (501, (39, 42), (43, 46)),
    "la-ilaha": (499, (140, 143), (187, 190)),
}
WORD = re.compile(r"\S+")


def fetch(number: int) -> dict:
    with urllib.request.urlopen(URL.format(number=number), timeout=60) as answer:
        data = answer.read()
    found = hashlib.sha256(data).hexdigest()
    if found != FILES[number]:
        raise SystemExit(
            f"Abu Dawud {number} from hadith-api has the SHA-256 {found}, not {FILES[number]}: the pinned file changed. Do not adjust the cuts to it; tell the owner."
        )
    hadiths = json.loads(data)["hadiths"]
    if len(hadiths) != 1 or hadiths[0]["hadithnumber"] != number:
        raise SystemExit(f"Abu Dawud {number} from hadith-api does not hold exactly that one hadith")
    return hadiths[0]


def cut(text: str, first: int, last: int) -> str:
    """The characters of the hadith from the start of word `first` to the end of word `last`, exactly as they stand."""
    words = list(WORD.finditer(text))
    if last >= len(words):
        raise SystemExit(f"The hadith has {len(words)} words, the cut asks for word {last}")
    return text[words[first].start():words[last].end()]


def grading(hadith: dict) -> str:
    grades = {g["name"]: g["grade"] for g in hadith["grades"]}
    if "Al-Albani" not in grades:
        raise SystemExit(f"Abu Dawud {hadith['hadithnumber']} has no grading by Al-Albani in hadith-api: {grades}")
    return f"{grades['Al-Albani']} (Al-Albani)"


def rows() -> tuple[list[dict], list[str]]:
    blocks, problems = oi.parse_sheet(of.TEMPLATE.read_text(encoding="utf-8"))
    if problems:
        raise SystemExit("The template of the paste sheet does not follow its form:\n  " + "\n  ".join(problems))
    lines = {block.id: block.fields for block in blocks}
    if set(lines) != set(CUTS):
        raise SystemExit(f"The template names {sorted(lines)}, the cuts {sorted(CUTS)}: they must be the same phrases")
    hadiths = {number: fetch(number) for number in FILES}
    out = []
    for id_, (number, (a, b), (c, d)) in CUTS.items():
        text = hadiths[number]["text"]
        arabic, twin = cut(text, a, b), cut(text, c, d)
        if arabic != twin:
            raise SystemExit(f"{id_}: words {a}-{b} and {c}-{d} of Abu Dawud {number} should be the same phrase said twice, and they differ: a position slipped")
        trouble = of.paste_problems(arabic)
        if trouble:
            raise SystemExit(f"{id_}: the cut " + "; ".join(trouble))
        fields = lines[id_]
        if fields["hadith"] != f"Abu Dawud {number}":
            raise SystemExit(f"{id_}: the template names {fields['hadith']}, the cut comes from Abu Dawud {number}")
        source = {"collection": "Abu Dawud", "number": str(number), "grading": grading(hadiths[number]), "text": URL.format(number=number), "words": f"{a}-{b}"}
        ours = {"title": fields["title"], "meaning": fields["meaning"]}
        out.append({"id": id_, "status": of.DRAFT, "ours": ours, "wording": {"arabic": arabic, "from": source, "supplied_by": of.SOURCE}})
    return out, [block.id for block in blocks]


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--dry-run", action="store_true", help="say what the import would do and write nothing")
    args = parser.parse_args()
    of.select("adhan")
    new, order = rows()
    data, report = oi.merge(of.load(), new, order)
    oi.finish(data, report, args.dry_run)
    return 0


if __name__ == "__main__":
    sys.exit(main())
