#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Say, for the selected voices, which surahs have no usable ayah times and why (read-only; the evidence files are the only input).

A surah without an accepted MP3Quran table and without QUD's times plays whole from its start in the app (`Reciter.startsAtAyah` is false for it), so this is the list of
what a listener cannot start at an ayah. The causes come from the wording of `timing_rejected` in the evidence (see `verify.py`).
The audio column is what a new look at a cause would fetch: the end and the pauses of a recording can only be checked on its file.
"""
import argparse
import re
from collections import Counter, defaultdict

from records import selected_records
from report import qud_taken

CAUSES = ("accepted", "no table at the source", "table has one row too many", "table lists another count of ayat",
          "pause check says no match", "table ends far from the end of the file")
# The wording check_times of Quran_Resources gives for a table whose rows are not the ayat 1 to N: how many rows, how many ayat.
COUNT = re.compile(r"lists (\d+) ayahs, the surah has (\d+)")
# The pause gate needs 8 boundaries to judge at all (MIN_BOUNDARIES in check_timings.py), and a recitation that pauses often says little over a few: a proof takes a surah of about 20 ayat.
PROOF_LEAST_AYAT = 20


def cause_of(reason):
    if reason is None:
        return CAUSES[0]
    if reason.startswith("No exact timing source"):
        return CAUSES[1]
    count = COUNT.match(reason)
    if count:
        return CAUSES[2] if int(count[1]) == int(count[2]) + 1 else CAUSES[3]
    if reason.startswith("Published timing boundaries do not match"):
        return CAUSES[4]
    if reason.startswith("Last timing does not fit recording length"):
        return CAUSES[5]
    raise ValueError(f"A rejection reason this script does not know, teach it here: {reason}")


def print_proof_set():
    """Per voice with a table of one row too many: its smallest recording of at least PROOF_LEAST_AYAT ayat, which is what a proof of the lead-in reading would fetch (with the owner's yes)."""
    audio = tables = 0
    print(f"proof set: the smallest recording of at least {PROOF_LEAST_AYAT} ayat of each voice with a table of one row too many")
    for record in selected_records():
        options = []
        for surah, row in record["surahs"].items():
            match = COUNT.match(row["timing_rejected"] or "")
            if match and cause_of(row["timing_rejected"]) == CAUSES[2] and int(match[2]) >= PROOF_LEAST_AYAT:
                options.append((row["bytes"], int(surah), int(match[2]), row))
        if options:
            size, surah, ayat, row = min(options, key=lambda option: option[:2])
            audio += size
            tables += row["timing_bytes"]
            print(f"  {record['source']['id']} {record['source']['name']}: surah {surah}, {ayat} ayat, {size:,} bytes of audio, {row['timing_bytes']:,} of table, {row['audio_url']}")
    print(f"  together {audio:,} bytes of audio and {tables:,} bytes of tables")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--voices", action="store_true", help="also print one line per voice with its count for each cause")
    parser.add_argument("--proof-set", action="store_true", help=f"also list the recordings a proof of the lead-in reading would fetch: per voice with a table of one row too many, its smallest of at least {PROOF_LEAST_AYAT} ayat")
    args = parser.parse_args()
    totals, per_voice, names, audio = Counter(), defaultdict(Counter), {}, Counter()
    loose = Counter()
    # A surah MP3Quran gives no usable table for may still follow along on QUD's times (the app takes them first, Qud/selection.json).
    qud, rescued = qud_taken(), Counter()
    for record in selected_records():
        voice = record["source"]["id"]
        names[voice] = record["source"]["name"]
        for surah, row in record["surahs"].items():
            if "bytes" not in row:
                raise ValueError(f"The evidence of {voice} has no audio size ('bytes') for surah {surah}, so a new look at it cannot be counted")
            cause = cause_of(row["timing_rejected"])
            totals[cause] += 1
            audio[cause] += row["bytes"]
            per_voice[voice][cause] += 1
            if cause != CAUSES[0] and int(surah) in qud.get(voice, set()):
                rescued[voice] += 1
            fit = row["timing_fit"]
            if cause == CAUSES[0] and fit and fit["verdict"] in ("weak", "too few"):
                loose[fit["verdict"]] += 1
    rows = sum(totals.values())
    print(f"{len(per_voice)} selected voices, {rows:,} surah recordings (the held Raad set is not in these numbers)")
    for cause in CAUSES:
        print(f"  {cause:38} {totals[cause]:6,}  {100 * totals[cause] / rows:5.1f}%  {audio[cause] / 1e6:9,.0f} MB of audio")
    print(f"  of the accepted: {loose['weak']:,} fit the pauses only weakly, {loose['too few']:,} have too few ayat to judge the pauses")
    without = rows - totals[CAUSES[0]]
    print(f"Of the {without:,} without an accepted table, {sum(rescued.values()):,} follow along on QUD's times and {without - sum(rescued.values()):,} play whole.")
    none = sorted(v for v, c in per_voice.items() if c[CAUSES[0]] == 0)
    print(f"{len(none)} voices have no accepted list at all:")
    for voice in none:
        why = ", ".join(f"{c} {n}" for n, c in per_voice[voice].items())
        print(f"  {voice} {names[voice]}: {why}" + (f"; QUD's times for {rescued[voice]}" if rescued[voice] else ""))
    if args.voices:
        print("per voice (accepted / rejected by cause):")
        for voice in sorted(per_voice, key=lambda v: per_voice[v][CAUSES[0]]):
            print(f"  {voice} {names[voice]}: " + ", ".join(f"{n} {c}" for n, c in per_voice[voice].items()))
    if args.proof_set:
        print_proof_set()


if __name__ == "__main__":
    main()
