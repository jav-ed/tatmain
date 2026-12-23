#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Writes the lists of the spoken translations the app ships (composeResources/files/spoken/<voice>.txt, read by SpokenList.kt): sizes for a reading per ayah, cuts for a reading per surah. Numbers only, no text.

    lists.py --sizes DIR            the answers of sizes.py: <voice>.txt per voice
    lists.py --times DIR --mp3 DIR --ours DIR   the times of align.py and the files they belong to: de.radhan. --ours is the folder Audio/Recitation/Hosted
                                    of Quran_Resources: the ayat the published files lack, hosted by us
"""
import argparse, json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]
OUT = ROOT / "shared/src/commonMain/composeResources/files/spoken"
TEXT = ROOT / "shared/build/generated/appResources/files/quran/translations/en.sahih.txt"  # only for how many ayat a surah has
AYAT = 6236
SMALLEST = 2_000  # bytes; a smaller file holds no spoken sentence
# Recordings that break off in the middle of the ayah, heard and compared at both sources (2026-12-22). Half a meaning misleads, so they are written as absent (0) and the app only recites the ayah.
BROKEN_OFF = {"ur.khan": {5160}}  # 60:10
# The same in a reading per surah, as (surah, ayah): words are missing inside the recording, heard with a second model (2026-12-22).
WORDS_MISSING = {(15, 40), (18, 20), (18, 26), (21, 18), (23, 45), (30, 11), (59, 3)}
# Where the files of --ours are served, and the folder of this reader (Quran_Resources, Code/Static_Hosting/recitation.py).
OURS, READER = "https://assets.tatmain.javedab.com", "recitation/translation/de/neil-bin-radhan"
# A cut leaves the natural pause after an ayah and never clips the first sound of the next one.
TAIL, HEAD = 500, 120


def counts() -> list[int]:
    found: dict[int, int] = {}
    for line in TEXT.read_text().splitlines():
        parts = line.split("|", 2)
        if len(parts) == 3 and parts[0].isdigit():
            found[int(parts[0])] = found.get(int(parts[0]), 0) + 1
    if len(found) != 114 or sum(found.values()) != AYAT:
        raise SystemExit(f"{TEXT} does not hold 114 surahs and {AYAT} ayat. Build the app once.")
    return [found[n] for n in range(1, 115)]


def sizes(folder: Path) -> None:
    for file in sorted(folder.glob("*.*.txt")):
        rows = {int(n): (status, size) for n, status, size, _ in (line.split("|", 3) for line in file.read_text().splitlines())}
        bad = [n for n in range(1, AYAT + 1) if rows.get(n, ("", ""))[0] != "200" or int(rows[n][1]) < SMALLEST]
        if bad:
            raise SystemExit(f"{file.stem}: {len(bad)} ayat are missing or too small, first {bad[:10]}. Nothing written.")
        n, lines = 0, []
        for surah, count in enumerate(counts(), 1):
            lines.append(f"{surah}|" + " ".join("0" if n + a in BROKEN_OFF.get(file.stem, ()) else rows[n + a][1] for a in range(1, count + 1)))
            n += count
        write(file.stem, lines)


def times(folder: Path, mp3: Path, ours: Path) -> None:
    lines = []
    for surah, count in enumerate(counts(), 1):
        made = json.loads((folder / f"{surah:03}.json").read_text())
        ayat = made["ayat"]
        if [a["ayah"] for a in ayat] != list(range(1, len(ayat) + 1)) or len(ayat) != count - made.get("absent", 0):
            raise SystemExit(f"Surah {surah}: the times are for {len(ayat)} ayat, the surah has {count}")
        size, first, run = (mp3 / f"{surah:03}.mp3").stat().st_size, 1, []
        # A line holds ayat without a gap, so an ayah that is left out ends one line and the next begins behind it.
        for ayah, cut in enumerate([*cuts(ayat, made["length"]), None], 1):
            if cut is not None and (surah, ayah) not in WORDS_MISSING:
                run.append(cut)
                continue
            if run:
                lines.append(f"{surah}|{first}|{size}||" + " ".join(run))
            first, run = ayah + 1, []
        # A file of ours holds the ayat from its first to its last: <surah>-<first>-<last>-<fingerprint>.webm, with times under the same name without the fingerprint.
        for file in sorted((ours / READER).glob(f"{surah:03}-*.webm")):
            name, _ = file.stem.rsplit("-", 1)
            start, end = map(int, name.split("-")[1:])
            made = json.loads((folder / f"{name}.json").read_text())
            if [a["ayah"] for a in made["ayat"]] != list(range(start, end + 1)):
                raise SystemExit(f"The times of {file.name} are for other ayat than its name says")
            lines.append(f"{surah}|{start}|{file.stat().st_size}|{OURS}/{READER}/{file.name}|" + " ".join(cuts(made["ayat"], made["length"])))
    write("de.radhan", lines)


def cuts(ayat: list[dict], length: int) -> list[str]:
    result, start = [], max(0, ayat[0]["start"] - HEAD)
    for now, then in zip(ayat, [*ayat[1:], {"start": length + HEAD}]):
        room = then["start"] - now["end"]
        head = min(HEAD, room // 3)
        end = now["end"] + min(TAIL, room - head)
        result.append(f"{start}-{end}")
        start = then["start"] - head
    return result


def write(voice: str, lines: list[str]) -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / f"{voice}.txt").write_text("\n".join(lines) + "\n")
    print(f"{voice}: {len(lines)} lines, {(OUT / f'{voice}.txt').stat().st_size // 1024} KB")


if __name__ == "__main__":
    ask = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ask.add_argument("--sizes", type=Path)
    ask.add_argument("--times", type=Path)
    ask.add_argument("--mp3", type=Path)
    ask.add_argument("--ours", type=Path)
    chosen = ask.parse_args()
    if chosen.sizes:
        sizes(chosen.sizes)
    if chosen.times:
        if not (chosen.mp3 and chosen.ours and (chosen.ours / READER).is_dir()):
            raise SystemExit(f"--times needs --mp3 and --ours, and --ours must hold {READER}")
        times(chosen.times, chosen.mp3, chosen.ours)
