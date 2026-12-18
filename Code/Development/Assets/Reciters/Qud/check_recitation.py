# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Say whether the times of one QUD recitation fit one of our voices, from what we know of its recordings (no audio is downloaded).

Looks at: the address of each recording (theirs against ours), the ayat 1 to N once each and in order, no time outside the
recording, how long after the last ayah the recording ends, repeats. It does not listen: whether an ayah really begins
at its time is not shown by this.

QUD's data is under its own license and stays in Scratch: nothing of it is written into the repository, and the output is
counts and the numbers of surahs only.

    uv run Code/Development/Assets/Reciters/Qud/check_recitation.py --zip Scratch/Audit/Qud/Zip/NAME.zip --voice mp3quran.10914
"""
import argparse
import json
import sys
from collections import defaultdict
from pathlib import Path

from qud_zip import open_zip

REPO = Path(__file__).resolve().parents[5]
ASSETS = REPO.parent / "02_Quran_Resources"
# A recording that goes on longer than this after its last ayah is named.
LOOSE_END_SECONDS = 15


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--zip", type=Path, required=True)
    parser.add_argument("--voice", required=True, help="our recording id, for example mp3quran.10914")
    parser.add_argument("--assets", type=Path, default=ASSETS)
    args = parser.parse_args()

    sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
    import assets_library  # noqa: F401  (puts the tools of Quran_Resources on the import path)
    from fetch_audio import ayah_counts

    catalog, times = open_zip(args.zip)
    ours = json.loads((REPO / f"Code/Development/Assets/Reciters/Verified/{args.voice}.json").read_text())
    counts = dict(enumerate(ayah_counts(args.assets), 1))
    if sum(counts.values()) != 6236 or times["_meta"]["units"] != "ms" or times["_meta"]["riwayah"] != "hafs":
        sys.exit(f"Not a table this script knows: {times['_meta']}, ayat counted {sum(counts.values())}.")

    rows = defaultdict(list)
    for ref, start, end, canonical, silence in times["rows"]:
        surah, ayah = map(int, ref.split(":"))
        rows[surah].append((ayah, start, end, canonical))

    addresses = catalog["audio"]["chapter_urls"]
    faults = defaultdict(list)
    loose, repeats = [], 0
    for surah, count in counts.items():
        known = ours["surahs"].get(str(surah))
        if known is None:
            faults["we hold no recording"].append(surah)
            continue
        if addresses.get(str(surah)) != known["audio_url"]:
            faults["another recording address"].append(surah)
        table = rows.get(surah, [])
        canonical = [row for row in table if row[3]]
        repeats += len(table) - len(canonical)
        ayat = [row[0] for row in canonical]
        if sorted(ayat) != list(range(1, count + 1)):
            faults["not each ayah once"].append(surah)
        if ayat != sorted(ayat):
            faults["ayat not in order"].append(surah)
        if any(start >= end for _, start, end, _ in table):
            faults["an ayah ends before it starts"].append(surah)
        if any(b[1] < a[2] for a, b in zip(canonical, canonical[1:])):
            faults["two ayat overlap"].append(surah)
        length = known["seconds"] * 1000
        if not table:
            faults["no times"].append(surah)
            continue
        last = max(row[2] for row in table)
        if last > length + 500:
            faults["a time after the end of the recording"].append((surah, round((last - length) / 1000, 1)))
        if length - last > LOOSE_END_SECONDS * 1000:
            loose.append((surah, round((length - last) / 1000)))

    print(f"{args.voice} against {times['_meta']['slug']}, {len(times['rows'])} rows, {repeats} of them repeats")
    for fault, surahs in sorted(faults.items()):
        print(f"  {fault}: {len(surahs)} surahs {surahs[:20]}")
    if not faults:
        print("  no fault: every address is ours, every ayah once and in order, no overlap, no time outside a recording")
    print(f"  recording goes on more than {LOOSE_END_SECONDS} s after the last ayah: {len(loose)} surahs {loose[:20]} (surah, seconds)")


if __name__ == "__main__":
    main()
