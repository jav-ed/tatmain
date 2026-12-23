# /// script
# dependencies = ["numpy", "scipy"]
# ///
"""The loudness of every voice of the app, reciters and readings of a translation: measures what is not measured yet and writes the numbers the app uses.

uv run Code/Development/Speech/Loudness/measure.py                  # every voice that has no record yet
uv run Code/Development/Speech/Loudness/measure.py --again [id ...] # measure although there is a record

The measuring and the record of each voice belong to Quran_Resources (`Code/Sound/voice_loudness.py`, `Code/Sound/Voice_Loudness/`). From the records this script writes `MeasuredVoices.kt`.
"""
import argparse
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]
sys.path.insert(0, str(ROOT / "Code/Development/Assets"))
import assets_library  # noqa: E402, F401  (puts Quran_Resources' Code/ on the path)
from Sound.voice_loudness import SURAHS, Voice, measure  # noqa: E402

CORE = ROOT / "shared/src/commonMain/kotlin/com/example/quran/core/audio"
OUT = CORE / "loudness/MeasuredVoices.kt"
AYAT = {36: 3705, 67: 5241, 78: 5672}  # the number of the ayah before each surah, for the files named by the ayah of the whole Quran
PER_SURAH = 20  # ayat, for a voice with a file per ayah


def sources():
    """Every voice of the app, read from the code and the verified catalogue, so this list is never kept by hand."""
    code, spoken = (CORE / "Reciter.kt").read_text(), (CORE / "spoken/TranslationVoices.kt").read_text()
    ayat = lambda address: {s: [address.replace("{n}", str(AYAT[s] + a)).replace("{surah}", f"{s:03}").replace("{ayah}", f"{a:03}") for a in range(1, PER_SURAH + 1)] for s in SURAHS}
    whole = lambda address: {s: [address.replace("{surah}", f"{s:03}")] for s in SURAHS}
    found = []
    for file in sorted((ROOT / "Code/Development/Assets/Reciters/Verified").glob("mp3quran.*.json")):
        voice = json.loads(file.read_text())["source"]
        found.append(Voice(voice["id"], voice["name"], "Recitations/MP3Quran", whole(voice["server"] + "{surah}.mp3")))
    for voice, name, folder in re.findall(r'= Reciter\(\s*id = "([^"]+)",\s*name = "([^"]+)",\s*folder = "([^"]+)"', code):
        if voice.startswith("ar."):
            found.append(Voice(voice, name, "Recitations/Islamic_Network", ayat(f"https://cdn.islamic.network/quran/audio/{re.search(r'-([0-9]+)kbps$', folder)[1]}/{voice}/{{n}}.mp3")))
        else:
            found.append(Voice(voice, name, "Recitations/MP3Quran", whole(f"https://cdn.mp3quran.net/audio/{folder.replace('-r1', '/r1')}/{{surah}}.mp3")))
    for voice, name, shape, address in re.findall(r'TranslationVoice\(\s*"([^"]+)", (?:"([^"]+)"|null),.*?SpokenShape\.(PerAyah|PerSurah)\("([^"]+)"', spoken, re.S):
        found.append(Voice(voice, name or f"not named ({voice})", "Translations", whole(address) if shape == "PerSurah" else ayat(address)))
    return found


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("voices", nargs="*", help="ids; without one every voice")
    parser.add_argument("--again", action="store_true", help="measure although there is a record")
    asked = parser.parse_args()
    every = sources()
    unknown = set(asked.voices) - {voice.id for voice in every}
    if unknown:
        sys.exit(f"Not a voice of the app: {', '.join(sorted(unknown))}")
    wanted = [voice for voice in every if (not asked.voices or voice.id in asked.voices) and (asked.again or not voice.record.exists())]
    failed = measure(wanted, ROOT / "Scratch/Research/Loudness/voices")

    records = {voice.id: json.loads(voice.record.read_text())["loudness"] for voice in every if voice.record.exists()}
    rows = "\n".join(f'    "{voice}" to {records[voice]},' for voice in sorted(records))
    OUT.write_text(f"""package com.example.quran.core.audio.loudness

// Written by Code/Development/Speech/Loudness/measure.py from the records in Quran_Resources, never by hand: the loudness of every voice in LUFS, by its id.
internal val MEASURED_VOICES: Map<String, Double> = mapOf(
{rows}
)
""")
    print(f"{len(wanted) - len(failed)} measured now, {len(records)} of {len(every)} voices have a record")
    if failed:
        sys.exit("Not measured:\n" + "\n".join(failed))


if __name__ == "__main__":
    main()
