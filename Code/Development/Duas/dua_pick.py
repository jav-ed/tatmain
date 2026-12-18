#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Find the duas of the held file that a picture of the dua page needs, and print the route line of the offscreen driver for each (read-only: ids, titles and references; no word of the Quran is read).

The cases the pictures of the page of one dua owe (Project_Manag/Docs/Dua/Redesign/blocks_And_Decisions.md): a dua of one passage, of 15 and of 22 passages, and the one with the longest passage.
    uv run Code/Development/Duas/dua_pick.py                 the four cases
    uv run Code/Development/Duas/dua_pick.py --passages 6    every dua with exactly 6 passages
"""
import argparse
import json
import re
from pathlib import Path

# The held assets live beside this repository (the same rule as dua_facts.py).
HELD_FILE = Path(__file__).resolve().parents[3].parent / "02_Quran_Resources" / "Duas" / "duas.json"
SUPPORTED_VERSION = 2
# The cases that the pictures of the page of one dua owe.
CASES = (1, 15, 22)


def ayat_of(ref: str) -> int:
    """'2:127-128' -> 2; '2:201' -> 1."""
    match = re.fullmatch(r"(\d+):(\d+)(?:-(\d+))?", ref)
    if match is None:
        raise ValueError(f"A place that is not 'surah:ayah' or 'surah:first-last': {ref!r}")
    return int(match[3] or match[2]) - int(match[2]) + 1


def row(dua: dict) -> str:
    refs = dua["quran"]
    longest = max(ayat_of(ref) for ref in refs)
    return f'{len(refs):>3} passages, {sum(ayat_of(ref) for ref in refs):>3} ayat, longest {longest:>2}   route: duas:{dua["category"]}:{dua["id"]}   {dua["title"]}'


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("file", nargs="?", type=Path, default=HELD_FILE, help=f"the duas file (default: {HELD_FILE})")
    parser.add_argument("--passages", type=int, help="list every dua with exactly this many passages")
    args = parser.parse_args()
    data = json.loads(args.file.read_text(encoding="utf-8"))
    if data.get("version") != SUPPORTED_VERSION:
        raise SystemExit(f"{args.file} is format version {data.get('version')!r}, this script reads version {SUPPORTED_VERSION}.")
    duas = [dua for dua in data["duas"] if "quran" in dua]
    if args.passages is not None:
        found = [dua for dua in duas if len(dua["quran"]) == args.passages]
        if not found:
            raise SystemExit(f"No dua with exactly {args.passages} passages in {args.file}")
        print("\n".join(row(dua) for dua in found))
        return
    for count in CASES:
        found = [dua for dua in duas if len(dua["quran"]) == count]
        if not found:
            raise SystemExit(f"No dua with exactly {count} passages in {args.file}: the cases of the pictures changed, teach this script the new ones")
        print(f"{count} passages:\n  " + "\n  ".join(row(dua) for dua in found[:3]))
    longest = max(duas, key=lambda dua: max(ayat_of(ref) for ref in dua["quran"]))
    print("the longest passage:\n  " + row(longest))


if __name__ == "__main__":
    main()
