# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Decide for which surahs of which of our voices the app takes QUD's times, and write selection.json (the build reads it).

A voice is taken when QUD names exactly the 114 addresses that we play, or when its copy was measured on the sound to fit (MEASURED,
from Project_Manag/Docs/Investigation/Recitation_Sources/same_Recording.md). A surah of it is taken when every ayah has times once, in order,
without overlap and inside our recording: the same conditions the app checks again on what it fetches. Every other surah keeps
MP3Quran's own times or plays whole, as before. QUD's data stays in Scratch. selection.json names QUD's recitation (the name in its
download link), the hash of its recordings' address, and the surahs that are not taken, a finding without any time.

The zips (about 0.7 MB each) are fetched from QUD's newest release into --folder when they are not there.

    uv run Code/Development/Assets/Reciters/Qud/select_voices.py --folder Scratch/Audit/Qud/Zip [--write]
"""
import argparse
import hashlib
import json
import sys
import urllib.error
import urllib.request
from collections import Counter, defaultdict
from pathlib import Path

from qud_zip import open_zip

REPO = Path(__file__).resolve().parents[5]
RECITERS = REPO / "Code/Development/Assets/Reciters"
LINK = "https://github.com/QUD-Technologies/quranic-universal-audio/releases/latest/download/"
ALL = set(range(1, 115))
MISSING = "an ayah without times"

# Another copy of the same recording, and the surahs in which its times fit our file: no shift on the sound, or too short for a measure
# and as long as the copy. Left out: Abdulbasit and Ahmed Amer (shifted), Soufi (drifts in long surahs, has MP3Quran's times).
MEASURED = {
    "mp3quran.9": ("ahmed_nuayna_qdc", ALL),
    "mp3quran.10": ("akram_al_alaqmi_qdc", ALL),
    "mp3quran.60": ("abdullah_basfar_qdc", ALL - {14}),
    "mp3quran.77": ("ali_hajjaj_al_souasi_qdc", ALL),
    "mp3quran.92": ("yasser_al_dosari_tarteel", set(range(79, 115))),
    "mp3quran.193": ("yusuf_bin_noah_ahmed_tvquran", ALL - {1, 3, 4, 114}),
    "mp3quran.219": ("wadie_al_yamani_tvquran", ALL),
    "mp3quran.267": ("abdullah_kamel_way2quran", {1, 4, 9, 12, 23, 24, 26, 27, 31, 32, 35, 50, 56, 58, 70, 74, 75, 76, 82, 89, 112}),
}


def fetch(folder, slug):
    path = folder / f"{slug}.zip"
    if not path.exists():
        request = urllib.request.Request(f"{LINK}{slug}.zip", headers={"User-Agent": "Mozilla/5.0"})
        try:
            path.write_bytes(urllib.request.urlopen(request, timeout=120).read())
        except urllib.error.HTTPError as error:
            sys.exit(f"{request.full_url} answered {error.code}. What was fetched stays; run it again to go on.")
    return path


def folder_of(slug, addresses):
    """The address of the folder that holds all recordings. The app compares its hash, so times made for another recording are refused."""
    folders = {address.removesuffix(f"/{int(surah):03d}.mp3") for surah, address in addresses.items()}
    if len(folders) != 1:
        sys.exit(f"The recordings of {slug} lie in {len(folders)} places: {sorted(folders)[:3]}")
    return folders.pop()


# Ayat QUD left out that the owner heard in our recording, where they sit between the end of the ayah before and the start of the one after (2026-12-01,
# Project_Manag/Docs/Investigation/Recitation_Sources/without_Islamic_Network.md). Only these are filled, a missing ayah is never filled unheard. The app fills them the same way (QudTimesParser).
HEARD = {
    "mp3quran.102": {(4, 92)},  # Maher Al-Muaiqly
    "mp3quran.118": {(11, 7)},  # Mahmoud Khalil Al-Husary, for the day his MP3Quran set is taken up
}


def fault(table, count, length, heard=frozenset()):
    """Why a surah is not taken, or None. [heard] are the ayat of this surah that may be missing because the owner heard them. The app's parser asks the same of the rows (QudTimesParser)."""
    canonical = [row for row in table if row[3]]
    listed = [row[0] for row in canonical]
    if heard and set(listed) | heard == set(range(1, count + 1)) and not set(listed) & heard and sorted(listed) == listed:
        if any(ayah - 1 not in listed or ayah + 1 not in listed for ayah in heard):
            return "a heard ayah without its neighbours"
    elif listed != list(range(1, count + 1)):
        return MISSING if len(canonical) < count else "ayat not in order"
    if any(start < 0 or start >= end for _, start, end, _ in canonical):
        return "an ayah ends before it starts"
    if any(later[1] < earlier[2] for earlier, later in zip(canonical, canonical[1:])):
        return "two ayat overlap"
    if canonical[-1][2] > length + 500:
        return "a time after the end of the recording"
    return None


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--folder", type=Path, required=True)
    parser.add_argument("--write", action="store_true")
    args = parser.parse_args()
    sys.path.insert(0, str(RECITERS.parent))
    import assets_library  # noqa: F401  (puts the tools of Quran_Resources on the import path)
    from assets_manifest import REPO as ASSETS
    from fetch_audio import ayah_counts

    counts = dict(enumerate(ayah_counts(ASSETS), 1))
    if sum(counts.values()) != 6236:
        sys.exit(f"The tables count {sum(counts.values())} ayat instead of 6236.")
    by_address = defaultdict(set)
    for recitation in json.loads((args.folder / "catalog.json").read_text())["recitations"]:
        for surah, address in recitation["audio"]["chapter_urls"].items():
            by_address[(surah, address)].add(recitation["slug"])
    chosen = json.loads((RECITERS / "Catalogue/selection.json").read_text())["recordings"]
    voices, faults, gained, lost = {}, Counter(), 0, 0
    for voice in (entry["file"].removesuffix(".json") for entry in chosen):
        evidence = json.loads((RECITERS / f"Verified/{voice}.json").read_text())["surahs"]
        names = set.intersection(*(by_address[(s, recording["audio_url"])] for s, recording in evidence.items()))
        if len(names) > 1:
            sys.exit(f"{voice} matches several recitations of QUD: {sorted(names)}. Choose one first.")
        if not names and voice not in MEASURED:
            continue
        slug, allowed = (names.pop(), ALL) if names else MEASURED[voice]
        catalog, times = open_zip(fetch(args.folder, slug))
        addresses = catalog["audio"]["chapter_urls"]
        meta = times["_meta"]
        if (meta["slug"], meta["units"], meta["riwayah"], meta["schema_version"]) != (slug, "ms", "hafs", 3):
            sys.exit(f"Not a table this script knows: {slug}: {meta}")
        rows = defaultdict(list)
        for ref, start, end, canonical, _ in times["rows"]:
            surah, ayah = map(int, ref.split(":"))
            rows[surah].append((ayah, start, end, canonical))
        left_out = {}
        for surah, count in counts.items():
            heard = {ayah for s, ayah in HEARD.get(voice, set()) if s == surah}
            why = "not the same file" if surah not in allowed else fault(rows[surah], count, evidence[str(surah)]["seconds"] * 1000, heard)
            rejected = evidence[str(surah)]["timing_rejected"] is not None
            if why:
                left_out[surah] = why
                faults[why] += 1
                lost += rejected
            else:
                gained += rejected
        voices[voice] = {
            "recitation": slug, "addresses": hashlib.sha256(folder_of(slug, addresses).encode()).hexdigest(), "not_taken": sorted(left_out),
            "faulty": sorted(s for s, why in left_out.items() if why == MISSING),
            # Only the places, never a time: the app fills them from QUD's own times on the phone.
            "heard": sorted(f"{s}:{a}" for s, a in HEARD.get(voice, set()) if s not in left_out),
        }
    print(f"{len(voices)} voices, {114 * len(voices) - sum(faults.values())} surahs taken; surahs without MP3Quran's times that get times: {gained}, that stay without in these voices: {lost}")
    for why, number in faults.most_common():
        print(f"  not taken: {number} surahs, {why}")
    if args.write:
        record = {"schema": 2, "purpose": "qud-times-of-our-voices", "voices": voices}
        (RECITERS / "Qud/selection.json").write_text(json.dumps(record, indent=1) + "\n")
        print(f"written: {RECITERS / 'Qud/selection.json'}")


if __name__ == "__main__":
    main()
