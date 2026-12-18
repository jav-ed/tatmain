# /// script
# requires-python = ">=3.11"
# dependencies = ["numpy"]
# ///
"""Find by how much QUD's times are shifted on our recordings, by the pauses in the sound: some surahs of each voice.

QUD's ends of ayat are moved from -15 to +15 seconds in steps of 0.1; where the sound is quietest at them, the times sit best.
The shift is said for the whole surah and for its halves (quarters from 80 ayat on): alike says that the seconds lie at the opening,
unlike that the recording differs in between or drifts. A right fit is found a little below 0 (the pause is looked for in the 0.4 s after an end),
see the controls on the page. Missing files are downloaded from MP3Quran into Scratch/Audit/Qud/Audio (delete it when done) and
compared with the evidence (size and SHA-256), so a changed file stops the check. Needs ffmpeg. Totals only, no time of QUD.

    uv run Code/Development/Assets/Reciters/Qud/start_offset.py mp3quran.53=Scratch/Audit/Qud/Zip/NAME.zip ... --surahs 37 70 85
"""
import argparse
import hashlib
import json
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

REPO = Path(__file__).resolve().parents[5]
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
import assets_library  # noqa: F401,E402  (puts the tools of Quran_Resources on the import path)
import numpy as np  # noqa: E402
from Acquisition.transfer import download  # noqa: E402
from check_timings import HOP, loudness  # noqa: E402
from qud_zip import canonical, open_zip  # noqa: E402

RANGE, STEP = 15.0, 0.1
SHIFTS = np.arange(-RANGE, RANGE + STEP / 2, STEP)
WINDOW = int(0.4 / HOP)
AUDIO = REPO / "Scratch/Audit/Qud/Audio"
SURAHS = (15, 20, 26, 37, 44, 54, 56, 69, 70, 75, 78, 79, 83, 85, 88)


def fetch(voice, surah, known):
    path = AUDIO / voice / f"{surah:03d}.mp3"
    if not path.exists():
        download(known["audio_url"], path)
    data = path.read_bytes()
    if len(data) != known["bytes"] or hashlib.sha256(data).hexdigest() != known["sha256"]:
        sys.exit(f"{path} is not the file of the evidence ({len(data)} bytes, expected {known['bytes']}): look at it first.")
    return path


def quietness(envelope, ends):
    """For each shift the median loudness at the ends of the ayat as a share of the usual; the quiet place is looked for in 0.4 s."""
    typical = np.median(envelope)
    lowest = np.lib.stride_tricks.sliding_window_view(envelope, WINDOW).min(axis=1)
    curve = np.full(len(SHIFTS), np.nan)
    for index, shift in enumerate(SHIFTS):
        places = ((ends + shift) / HOP).astype(int)
        places = places[(places > 5) & (places < len(lowest))]
        if len(places) >= 0.7 * len(ends):
            curve[index] = np.median(lowest[places]) / typical
    return curve


def best(curve):
    """The middle of the stretch of good shifts around the best one, and how deep it is against the other shifts (0 none, 1 full)."""
    lowest, usual = np.nanmin(curve), np.nanmedian(curve)
    good = curve <= lowest + 0.25 * (usual - lowest)
    first = last = int(np.nanargmin(curve))
    while first > 0 and good[first - 1]:
        first -= 1
    while last < len(curve) - 1 and good[last + 1]:
        last += 1
    return (SHIFTS[first] + SHIFTS[last]) / 2, 1 - lowest / usual


def check(voice, zipped_path, surahs):
    evidence = json.loads((REPO / f"Code/Development/Assets/Reciters/Verified/{voice}.json").read_text())
    rows = canonical(open_zip(zipped_path)[1])
    with ThreadPoolExecutor(3) as pool:
        files = list(pool.map(lambda s: fetch(voice, s, evidence["surahs"][str(s)]), surahs))
    print(f"{evidence['source']['name']} ({voice}) ~ {Path(zipped_path).stem}", flush=True)
    for surah, path in zip(surahs, files):
        ends = np.array([end for _, _, end in rows[surah]]) / 1000
        if len(ends) < 12:
            print(f"  {surah:3d}: only {len(ends)} ayat with times, not judged")
            continue
        rest, ends = evidence["surahs"][str(surah)]["seconds"] - ends.max(), np.sort(ends)[:-1]
        if rest < -RANGE:
            print(f"  {surah:3d}: the times go {-rest:.0f} s beyond the end of the file, not the same recording")
            continue
        envelope = loudness(path)
        whole, depth = best(quietness(envelope, ends))
        parts = [f"{best(quietness(envelope, part))[0]:+.1f}" for part in np.array_split(ends, 4 if len(ends) >= 80 else 2)]
        print(f"  {surah:3d}: shift {whole:+5.1f} s ({' '.join(parts)} in order), depth {depth:.2f}, rest at the end {rest:5.1f} s, {len(ends)} ends", flush=True)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("pairs", nargs="+", help="voice=zip, for example mp3quran.9=Scratch/Audit/Qud/Zip/ahmed_nuayna_qdc.zip")
    parser.add_argument("--surahs", type=int, nargs="+", default=SURAHS)
    args = parser.parse_args()
    for pair in args.pairs:
        voice, path = pair.split("=")
        check(voice, path, args.surahs)


if __name__ == "__main__":
    main()
