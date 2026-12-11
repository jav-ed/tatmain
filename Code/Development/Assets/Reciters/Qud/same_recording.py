# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Say whether QUD's recitation is the same recording as one of our voices, by the length of every surah (no audio is downloaded).

For each surah the rest is measured: the length of our file (evidence) minus the end of QUD's last ayah. Over all surahs:
  SAME       the rest stays small and does not grow with the length: the same recording at the same speed
  SPEED      it grows evenly with the length: the same recitation at another speed, QUD's times do not fit our file
  DIFFERENT  it goes its own way: another recording
The limits were set on two voices whose addresses are the same (Alqarafi, Al-Minshawi: up to 0.12%). Says nothing about the start
of the file: a copy with a longer opening ends alike and still needs a check on the sound. A shift cannot be longer than the rest,
so the surahs with a longer rest are printed: check the start on one of those (start_offset.py), never on one whose rest is near 0.

    uv run Code/Development/Assets/Reciters/Qud/same_recording.py mp3quran.9=Scratch/Audit/Qud/Zip/ahmed_nuayna_qdc.zip ...
    --sizes  also asks the servers for the sizes of some files (no download), to see whether it is the same file
"""
import argparse
import json
import urllib.request
from collections import defaultdict
from pathlib import Path
from statistics import median

from qud_zip import open_zip

REPO = Path(__file__).resolve().parents[5]
NORMAL_REST = (-0.6, 15.0)
SAME_DRIFT, SPEED_SCATTER = 0.002, 2.5
SAMPLE = (1, 2, 12, 36, 55, 67, 78, 90, 112, 114)


def size(address):
    request = urllib.request.Request(address, method="HEAD", headers={"User-Agent": "Mozilla/5.0"})
    try:
        return int(urllib.request.urlopen(request, timeout=20).headers["Content-Length"])
    except (OSError, TypeError):
        return None


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("pairs", nargs="+", help="voice=zip, for example mp3quran.9=Scratch/Audit/Qud/Zip/ahmed_nuayna_qdc.zip")
    parser.add_argument("--sizes", action="store_true")
    args = parser.parse_args()

    for pair in args.pairs:
        voice, path = pair.split("=")
        catalog, times = open_zip(path)
        rows = times["rows"]
        evidence = json.loads((REPO / f"Code/Development/Assets/Reciters/Verified/{voice}.json").read_text())
        ours = {int(s): v for s, v in evidence["surahs"].items()}
        last = defaultdict(int)
        for ref, _, end, *_ in rows:
            last[int(ref.split(":")[0])] = max(last[int(ref.split(":")[0])], end)
        surahs = [s for s in sorted(last) if s in ours]
        length = {s: ours[s]["seconds"] for s in surahs}
        rest = {s: length[s] - last[s] / 1000 for s in surahs}

        # A straight line through the rests: its slope is the speed, what lies beside it is the scatter. One odd surah must not turn it.
        kept = surahs
        for _ in range(3):
            mean_x, mean_y = sum(length[s] for s in kept) / len(kept), sum(rest[s] for s in kept) / len(kept)
            slope = sum((length[s] - mean_x) * (rest[s] - mean_y) for s in kept) / sum((length[s] - mean_x) ** 2 for s in kept)
            base = mean_y - slope * mean_x
            off = {s: abs(rest[s] - base - slope * length[s]) for s in surahs}
            kept = [s for s in surahs if off[s] <= max(8, 4 * median(off.values()))] or surahs
        alike = [s for s in surahs if NORMAL_REST[0] <= rest[s] <= NORMAL_REST[1]]
        odd = [s for s in surahs if s not in alike]
        scatter = median(off.values())
        if len(alike) >= 0.95 * len(surahs):
            verdict = "SAME"
        elif abs(slope) > SAME_DRIFT and scatter <= SPEED_SCATTER and len(kept) >= 0.9 * len(surahs):
            verdict = "SPEED"
        else:
            verdict = "DIFFERENT"
        print(f"{verdict:9} {evidence['source']['name']} ({voice}) ~ {Path(path).stem}, {catalog['quality']}: {len(alike)} of {len(surahs)} surahs end alike, "
              f"drift {slope * 100:+.2f}%, base {base:.1f} s, scatter {scatter:.1f} s, apart: {odd if len(odd) <= 8 else len(odd)}")
        long = [s for s in alike if rest[s] > 2]
        print(f"          rest: median {median(rest.values()):.1f} s, under 1 s in {sum(abs(r) < 1 for r in rest.values())} surahs, over 2 s in {len(long)}: {long}")
        if args.sizes:
            found = {s: size(catalog["audio"]["chapter_urls"][str(s)]) for s in SAMPLE if str(s) in catalog["audio"]["chapter_urls"] and s in ours}
            print("          bytes, theirs against ours:", {s: "?" if b is None else f"{b - ours[s]['bytes']:+d}" for s, b in found.items()},
                  "our bit rates", sorted({v["bitrate"] // 1000 for v in ours.values()}), "theirs", catalog["audio"].get("bitrate_kbps_nominal"))


if __name__ == "__main__":
    main()
