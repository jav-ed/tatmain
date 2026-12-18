#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Print the facts of the held duas file that the design of the duas pages rests on (read-only: counts, titles and references; no word of the Quran is read or printed).

The numbers are quoted in Project_Manag/Docs/Dua/Redesign/ratings.md. Run this again when a new list is imported and correct the page where a number moved.
"""
import argparse
import collections
import json
import re
import statistics
from pathlib import Path

# The held assets live beside this repository (the same rule as assets_library.py in Code/Development/Assets).
HELD_FILE = Path(__file__).resolve().parents[3].parent / "02_Quran_Resources" / "Duas" / "duas.json"
SUPPORTED_VERSION = 2
# A topic with more duas than this gets a search field in the redesign (Redesign/pages.md).
SEARCH_ABOVE = 8
# A title longer than this wraps to a second line in a row of a phone at the normal text size.
LONG_TITLE = 40


def place(ref: str) -> tuple[int, int, int]:
    """'2:127-128' -> (2, 127, 128); '2:201' -> (2, 201, 201)."""
    match = re.fullmatch(r"(\d+):(\d+)(?:-(\d+))?", ref)
    if match is None:
        raise ValueError(f"A place that is not 'surah:ayah' or 'surah:first-last': {ref!r}")
    surah, first, last = int(match[1]), int(match[2]), int(match[3] or match[2])
    return surah, first, last


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("file", nargs="?", type=Path, default=HELD_FILE, help=f"the duas file (default: {HELD_FILE})")
    args = parser.parse_args()
    data = json.loads(args.file.read_text(encoding="utf-8"))
    if data.get("version") != SUPPORTED_VERSION:
        raise SystemExit(f"{args.file} is format version {data.get('version')!r}, this script reads version {SUPPORTED_VERSION}. Teach it the new shape before trusting any number.")
    topics = {c["id"]: c["title"] for c in data["categories"]}
    duas = data["duas"]
    unknown = {d["category"] for d in duas} - topics.keys()
    if unknown:
        raise SystemExit(f"Duas name topics that the file does not list: {sorted(unknown)}")
    if any("quran" not in d for d in duas):
        raise SystemExit("A dua of another kind than the Quran is in the file; this script counts passages and has to learn that kind first.")

    passages = [len(d["quran"]) for d in duas]
    ayat = [sum(last - first + 1 for _, first, last in map(place, d["quran"])) for d in duas]
    places = [r for d in duas for r in d["quran"]]
    lengths = {r: place(r)[2] - place(r)[1] + 1 for r in set(places)}
    shared = collections.Counter(places)
    per_topic = collections.Counter(d["category"] for d in duas)
    titles = [len(d["title"]) for d in duas]

    print(f"file: {args.file}  (format version {data['version']})")
    print(f"topics {len(topics)}, duas {len(duas)}, places {len(places)}, ayat {sum(ayat)}")
    several = sum(1 for n in passages if n > 1)
    print(f"duas with several passages {several} of {len(duas)}, with one passage {len(duas) - several}")
    print(f"passages per dua: median {statistics.median(passages)}, most {max(passages)}, over 3: {sum(n > 3 for n in passages)}, over 8: {sum(n > 8 for n in passages)}, over 12: {sum(n > 12 for n in passages)}")
    print(f"ayat per dua: median {statistics.median(ayat)}, most {max(ayat)}")
    longest = max(lengths, key=lengths.get)
    print(f"one place: {sum(1 for r in places if lengths[r] == 1)} of {len(places)} are a single ayah, the longest is {longest} with {lengths[longest]} ayat")
    print(f"different places {len(shared)}, the most shared is {shared.most_common(1)[0][0]} in {shared.most_common(1)[0][1]} duas")
    print(f"duas per topic: smallest {min(per_topic.values())}, biggest {max(per_topic.values())}, topics over {SEARCH_ABOVE}: {sum(n > SEARCH_ABOVE for n in per_topic.values())}, up to {SEARCH_ABOVE}: {sum(n <= SEARCH_ABOVE for n in per_topic.values())}")
    for topic_id, title in topics.items():
        print(f"  {topic_id}: {title}, {per_topic[topic_id]} duas")
    print(f"title length: median {statistics.median(titles)}, longest {max(titles)}, over {LONG_TITLE}: {sum(n > LONG_TITLE for n in titles)}")
    print(f"titles: {sum(d['title'].startswith('Duas for') for d in duas)} start with 'Duas for', "
          f"{sum('Quran' in d['title'] for d in duas)} say 'Quran', {sum(bool(re.search(r'\bVerses?\b', d['title'])) for d in duas)} say 'Verse' or 'Verses'")
    promised = [d["id"] for d in duas if "translit" in d["title"].lower()]
    print(f"titles that promise a transliteration the app does not have: {promised}")


if __name__ == "__main__":
    main()
