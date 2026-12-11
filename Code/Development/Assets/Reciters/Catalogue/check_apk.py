#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Check an explicitly rebuilt APK against selected original evidence, without downloading or copying Quran text.

Only recording metadata, byte identities and timing hashes are read. Optional audio must never enter the APK.
"""
import argparse
import json
from pathlib import Path
import sys
from zipfile import ZipFile

from records import selected_records, sha256

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parents[1]))
from assets_library import MANIFEST_DIR


def expected_rows():
    # Raad's held set predates remote verification. Keep its two reviewed timing exclusions explicit.
    held = json.loads((MANIFEST_DIR / "audio_manifest.json").read_bytes())["sets"]
    audio = held["Audio/MP3Quran/raad-kurdi-r1"]
    timing = held["Audio/MP3Quran/raad-kurdi-r1-timings"]
    rows = ["surah-reciter|mp3quran.221|raad-kurdi-r1"]
    for number in range(1, 115):
        name = f"{number:03d}"
        audio_size = audio["files"][name + ".mp3"]
        timing_size = timing["files"][name + ".json"]
        rows.append(["surah", str(number), str(audio_size), audio["source"].replace("<SSS>", name),
                     str(timing_size) if number not in (23, 100) else "0",
                     timing["source"].replace("<surah>", str(number)) if number not in (23, 100) else ""])
    for record in selected_records():
        source = record["source"]
        rows.append(f"surah-reciter|{source['id']}|{source['folder']}")
        for number in range(1, 115):
            item = record["surahs"][str(number)]
            accepted = item["timing_rejected"] is None
            rows.append(["surah", str(number), str(item["bytes"]), item["audio_url"],
                         str(item["timing_bytes"]) if accepted else "0", item["timing_url"] if accepted else ""])
    return "\n".join(row if isinstance(row, str) else "|".join(row) for row in rows) + "\n"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path, help="Explicit APK from a completed build; never chooses an older variant automatically")
    args = parser.parse_args()
    if args.apk.is_symlink() or not args.apk.is_file():
        parser.error(f"Expected a regular rebuilt APK: {args.apk}")
    wanted = expected_rows().encode()
    with ZipFile(args.apk) as apk:
        names = apk.namelist()
        catalogues = [name for name in names if name.endswith("/files/downloads/surah_recitations.txt")]
        if len(catalogues) != 1 or apk.read(catalogues[0]) != wanted:
            parser.error(f"Packaged surah catalogue differs from selected original identities or accepted timings: {catalogues}")
        audio = [name for name in names if Path(name).suffix.lower() in (".mp3", ".ogg", ".oga", ".wav", ".flac", ".m4a", ".opus", ".webm")]
        if audio:
            parser.error(f"Optional audio was bundled in the APK: {audio}")
    sets = sum(line.startswith("surah-reciter|") for line in wanted.decode().splitlines())
    print(json.dumps({"apk": str(args.apk.resolve()), "sha256": sha256(args.apk), "bytes": args.apk.stat().st_size,
                      "whole_surah_sets": sets, "surah_packs": sets * 114, "bundled_audio": 0}, indent=2))


if __name__ == "__main__":
    main()
