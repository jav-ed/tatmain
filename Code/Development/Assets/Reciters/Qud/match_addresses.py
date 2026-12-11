# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Count for how many of our voices QUD's catalogue names exactly the recording addresses that we play (no audio, read-only).

Prints totals only: QUD's catalogue is under its license, stays in Scratch, and none of its contents go into the repository.

    uv run Code/Development/Assets/Reciters/Qud/match_addresses.py --catalog Scratch/Audit/Qud/Zip/catalog.json [--names]
"""
import argparse
import json
from collections import Counter, defaultdict
from pathlib import Path

REPO = Path(__file__).resolve().parents[5]
VERIFIED = REPO / "Code/Development/Assets/Reciters/Verified"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--catalog", type=Path, required=True)
    parser.add_argument("--names", action="store_true", help="name our voices that have no entry; on the screen only")
    args = parser.parse_args()

    recitations = json.loads(args.catalog.read_text())["recitations"]
    by_address = defaultdict(list)
    for recitation in recitations:
        for surah, address in recitation["audio"]["chapter_urls"].items():
            by_address[(int(surah), address)].append(recitation)

    selected = json.loads((REPO / "Code/Development/Assets/Reciters/Catalogue/selection.json").read_text())
    voices = sorted(path.stem for path in VERIFIED.glob("mp3quran.*.json") if path.stem in json.dumps(selected))
    matched, without, with_times, used, missing = Counter(), Counter(), Counter(), set(), []
    for voice in voices:
        evidence = json.loads((VERIFIED / f"{voice}.json").read_text())
        hits, quality = Counter(), {}
        for surah, recording in evidence["surahs"].items():
            for recitation in by_address[(int(surah), recording["audio_url"])]:
                hits[recitation["slug"]] += 1
                quality[recitation["slug"]] = recitation["quality"]
        best, number = hits.most_common(1)[0] if hits else (None, 0)
        kind = f"all addresses, {quality[best]}" if number == len(evidence["surahs"]) else f"some addresses, {quality[best]}" if number else "none"
        if number:
            used.add(best)
        else:
            missing.append(evidence["source"]["name"])
        rejected = sum(1 for recording in evidence["surahs"].values() if recording["timing_rejected"])
        matched[kind] += 1
        without[kind] += rejected
        with_times[kind] += len(evidence["surahs"]) - rejected

    print(f"{len(voices)} voices of ours, {len(recitations)} recitations of QUD")
    for kind, number in matched.most_common():
        print(f"  {kind}: {number} voices, {without[kind]} recordings without accepted times, {with_times[kind]} with")
    other = [r for r in recitations if r["channel"] == "mp3quran" and r["riwayah"].startswith("hafs") and r["slug"] not in used]
    whole = [r for r in other if len(r["audio"]["chapter_urls"]) == 114]
    print(f"  Hafs recitations of QUD from MP3Quran that match none of ours: {len(other)}, with 114 surahs {len(whole)}, of these verified {sum(r['quality'] == 'verified' for r in whole)}")
    if args.names:
        print("  none:", ", ".join(missing))


if __name__ == "__main__":
    main()
