# /// script
# requires-python = ">=3.11"
# dependencies = ["numpy"]
# ///
"""Say whether an Islamic Network voice (one file per ayah) is the same recording as an MP3Quran set (one file per surah), on the sound.

For each surah asked, the MP3Quran file and the ayah files are downloaded into --folder (Scratch), decoded to 8 kHz mono, and each ayah file
is looked for inside the surah file. The same recording finds every ayah with a match near 1, in order; another recording finds none
(a match under about 0.5). Also prints the bitrate of both and how far the first ayah sits from the start of the surah file.
Islamic Network is asked at most four times a second, well below its limit (Decisions/audio_Route.md). The sound helpers are Quran_Resources' Code/Sound.

    uv run Code/Development/Assets/Reciters/ayah_files_vs_surah.py ar.abdulsamad/64=53 ar.ibrahimakhbar/32=1 --surahs 1 103 112
"""
import argparse
import json
import sys
import time
from pathlib import Path

REPO = Path(__file__).resolve().parents[4]
sys.path.insert(0, str(REPO / "Code/Development/Assets"))
import assets_library  # noqa: F401,E402  (puts the tools of Quran_Resources on the import path)
from Acquisition.transfer import download  # noqa: E402
from Sound.decode import RATE, samples  # noqa: E402
from Sound.match import find, verdict  # noqa: E402
from Sound.probe import facts  # noqa: E402
from assets_manifest import REPO as ASSETS  # noqa: E402
from fetch_audio import ayah_counts  # noqa: E402


def fetch(url, target):
    """A file kept from an earlier run is used again. The Islamic Network is asked at most four times a second."""
    if not target.exists():
        download(url, target)
        if "islamic.network" in url:
            time.sleep(0.25)
    return target


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("pairs", nargs="+", help="edition/kbps=MP3Quran set, for example ar.abdulsamad/64=53")
    parser.add_argument("--surahs", nargs="+", type=int, required=True)
    parser.add_argument("--folder", type=Path, default=REPO / "Scratch/Audit/Ayah_Files")
    args = parser.parse_args()

    counts = list(ayah_counts(ASSETS))
    if sum(counts) != 6236:
        sys.exit(f"The tables count {sum(counts)} ayat instead of 6236.")
    first = [sum(counts[:i]) + 1 for i in range(114)]
    sets = {m["id"]: m["server"] for r in json.loads((REPO / "Code/Development/Assets/Reciters/Sources/20261026/mp3quran.json").read_text())["reciters"] for m in r["moshaf"]}

    for pair in args.pairs:
        edition, theirs = pair.split("=")
        name, kbps = edition.split("/")
        server = sets[int(theirs)]
        print(f"{name} at {kbps} kbps against MP3Quran set {theirs}")
        for surah in args.surahs:
            surah_file = fetch(f"{server}{surah:03d}.mp3", args.folder / f"mp3quran-{theirs}/{surah:03d}.mp3")
            whole = samples(surah_file)
            found, total = [], 0
            for ayah in range(1, counts[surah - 1] + 1):
                number = first[surah - 1] + ayah - 1
                part_file = fetch(f"https://cdn.islamic.network/quran/audio/{kbps}/{name}/{number}.mp3", args.folder / f"{name}-{kbps}/{number}.mp3")
                part = samples(part_file)
                total += len(part)
                found.append(find(whole, part, RATE))
            matches = [m for _, m in found]
            print(f"  surah {surah:3d}: {verdict(found):7} match {min(matches):.2f} to {max(matches):.2f}, first ayah at {found[0][0]:.1f} s, "
                  f"bitrate {facts(surah_file)['kbps']} kbps against {facts(part_file)['kbps']} kbps, length {len(whole) / RATE:.0f} s against {total / RATE:.0f} s")


if __name__ == "__main__":
    main()
