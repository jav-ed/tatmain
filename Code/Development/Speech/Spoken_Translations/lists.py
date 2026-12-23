#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Writes the lists of the spoken translations the app ships (composeResources/files/spoken/<voice>.txt, read by SpokenList.kt): sizes for a reading per ayah, cuts for a reading per surah. Numbers only, no text.

    lists.py --sizes DIR            the answers of sizes.py: <voice>.txt per voice
    lists.py --quranenc DIR         the answers of quranenc_files.py: <key>.txt per reading that the app has (QURAN_ENC)
    lists.py --times DIR --mp3 DIR --ours DIR   the times of align.py and the files they belong to: de.radhan. --ours is the folder Audio/Recitation/Hosted
                                    of Quran_Resources: the ayat the published files lack, hosted by us
"""
import argparse, json, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]
sys.path.insert(0, str(ROOT / "Code/Development/Assets"))
import assets_library  # noqa: E402, F401  (puts Quran_Resources' Code/ on the path)
from Sound.voice_gaps import left_out  # noqa: E402

# Ayat whose recording lacks words are written as absent (0), and the app only recites them: half a meaning misleads. Which they are stands in one place only, the records in Quran_Resources,
# Code/Sound/Voice_Gaps; a change there and a new run of this script is how an ayah leaves or comes back.
OUT = ROOT / "shared/src/commonMain/composeResources/files/spoken"
TEXT = ROOT / "shared/build/generated/appResources/files/quran/translations/en.sahih.txt"  # only for how many ayat a surah has
AYAT = 6236
SMALLEST = 2_000  # bytes; a smaller file holds no spoken sentence
# The readings of QuranEnc in the app: its key there and the id of the voice here.
QURAN_ENC = {
    "english_rwwad": "en.rwwad", "azeri_musayev": "az.musayev", "dutch_center": "nl.center", "tagalog_rwwad": "tl.rwwad", "french_rashid": "fr.rashid", "portuguese_nasr": "pt.nasr",
    "persian_ih": "fa.ih", "chinese_suliman": "zh.suliman", "vietnamese_rwwad": "vi.rwwad", "somali_yacob": "so.yacob", "sinhalese_mahir": "si.mahir", "assamese_rafeeq": "as.rafeeq", "tamil_omar_brief": "ta.omar",
}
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
        n, lines, gaps = 0, [], left_out(file.stem)
        for surah, count in enumerate(counts(), 1):
            lines.append(f"{surah}|" + " ".join("0" if (surah, a) in gaps else rows[n + a][1] for a in range(1, count + 1)))
            n += count
        write(file.stem, lines)


def quranenc(folder: Path) -> None:
    for key, voice in QURAN_ENC.items():
        rows = {name: (status, int(size)) for _, name, status, size, *_ in (line.split("|") for line in (folder / f"{key}.txt").read_text().splitlines())}
        lines, gaps = [], left_out(voice)
        for surah, count in enumerate(counts(), 1):
            sizes = []
            for ayah in range(1, count + 1):
                status, size = rows.get(f"{surah:03}{ayah:03}", ("", 0))
                if status != "206" or size < SMALLEST:
                    raise SystemExit(f"{key}: {surah}:{ayah} is missing or too small. Nothing written.")
                sizes.append("0" if (surah, ayah) in gaps else str(size))
            lines.append(f"{surah}|" + " ".join(sizes))
        write(voice, lines)


def times(folder: Path, mp3: Path, ours: Path) -> None:
    lines, gaps = [], left_out("de.radhan")
    for surah, count in enumerate(counts(), 1):
        made = json.loads((folder / f"{surah:03}.json").read_text())
        ayat = made["ayat"]
        if [a["ayah"] for a in ayat] != list(range(1, len(ayat) + 1)) or len(ayat) != count - made.get("absent", 0):
            raise SystemExit(f"Surah {surah}: the times are for {len(ayat)} ayat, the surah has {count}")
        size, first, run = (mp3 / f"{surah:03}.mp3").stat().st_size, 1, []
        # A line holds ayat without a gap, so an ayah that is left out ends one line and the next begins behind it.
        for ayah, cut in enumerate([*cuts(ayat, made["length"]), None], 1):
            if cut is not None and (surah, ayah) not in gaps:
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
    ask.add_argument("--quranenc", type=Path)
    ask.add_argument("--times", type=Path)
    ask.add_argument("--mp3", type=Path)
    ask.add_argument("--ours", type=Path)
    chosen = ask.parse_args()
    if chosen.sizes:
        sizes(chosen.sizes)
    if chosen.quranenc:
        quranenc(chosen.quranenc)
    if chosen.times:
        if not (chosen.mp3 and chosen.ours and (chosen.ours / READER).is_dir()):
            raise SystemExit(f"--times needs --mp3 and --ours, and --ours must hold {READER}")
        times(chosen.times, chosen.mp3, chosen.ours)
