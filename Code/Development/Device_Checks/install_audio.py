#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.10"
# dependencies = []
# ///
"""Put the recitations where the app looks for them: on a phone or emulator, or for the desktop tool.

The audio is not inside the app package (about 0.9 to 1.2 GB per reciter would be pushed again with every code change,
and a store build could not carry it). The app reads it from its own folder on shared storage, one subfolder per
reciter, which this script fills from the provider copies folder that Code/fetch_audio.py of Quran_Resources filled:

    install_audio.py ar.alafasy-64kbps                     # a ready device, the whole reciter
    install_audio.py ar.alafasy-64kbps --surahs 1,2,18     # only these surahs, a quick start
    install_audio.py ar.alafasy-64kbps --desktop           # links the folder for the desktop tool, no device needed
    install_audio.py raad-kurdi-r1 --surahs 1,36,67        # a recitation in one file per surah, with its ayah times

The reciter folders are the ones in `<provider copies>/Audio/AlQuranCloud/` (one file per ayah, filled by fetch_audio.py) and
`<provider copies>/Audio/MP3Quran/` (one file per surah, filled by fetch_mp3quran.py, which also has a `<folder>-timings` folder
of ayah times that goes along). Where the app looks: AudioLibrary.kt and QuranApplication.kt (Android), main.kt (desktop).
Background: Quran_Resources: Project_Manag/Docs/Descr/inventory.md
"""
import argparse
import os
import subprocess
import sys
from pathlib import Path

# The generic phone tools stay in the app-skills skill; this check is the app's own.
SKILL_CODE = Path(__file__).resolve().parents[3] / ".agents/skills/app-skills/Code"
sys.path.extend([str(SKILL_CODE), str(SKILL_CODE / "Device")])
from adb_tools import adb, pick_serial  # noqa: E402
from machine import ADB, REPO, app, run  # noqa: E402

APP_ID = app("android", "package")
DEVICE_AUDIO = f"/sdcard/Android/data/{APP_ID}/files/Audio"
DESKTOP_AUDIO = Path.home() / ".local/share/quran-app/Audio"


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("reciter_folder", help="a folder of <provider copies>/Audio/AlQuranCloud or <provider copies>/Audio/MP3Quran, such as ar.alafasy-64kbps or raad-kurdi-r1")
    parser.add_argument("--provider-copies", type=Path, default=REPO.parent / "04_Quran_Provider_Copies", help="the provider copies folder, where the recitations are")
    parser.add_argument("--surahs", help="comma separated surah numbers, default all")
    parser.add_argument("--desktop", action="store_true", help="link the folder for the desktop tool instead of pushing")
    parser.add_argument("--device", help="adb serial, when more than one device is connected")
    args = parser.parse_args()

    # A reciter has one or two folders: the audio, and for a recitation per surah the ayah times beside it.
    folders = None
    for provider in ("AlQuranCloud", "MP3Quran"):
        audio = args.provider_copies / "Audio" / provider / args.reciter_folder
        if audio.is_dir():
            times = args.provider_copies / "Audio" / provider / f"{args.reciter_folder}-timings"
            folders = [(args.reciter_folder, audio, "mp3")] + ([(f"{args.reciter_folder}-timings", times, "json")] if times.is_dir() else [])
            break
    if folders is None:
        sys.exit(f"{args.reciter_folder} is in neither <provider copies>/Audio/AlQuranCloud nor <provider copies>/Audio/MP3Quran. Fetch it first with Code/fetch_audio.py or Code/fetch_mp3quran.py of Quran_Resources.")

    if args.desktop:
        DESKTOP_AUDIO.mkdir(parents=True, exist_ok=True)
        for name, source, _ in folders:
            link = DESKTOP_AUDIO / name
            if link.is_symlink() or link.exists():
                link.unlink()
            os.symlink(source, link)
            print(f"Linked {link} -> {source}")
        return

    serial = pick_serial(args.device)
    adb(serial, "shell", "mkdir", "-p", DEVICE_AUDIO)
    # ADB owns these fixture directories as shell. The app needs directory writes for its own downloads;
    # the package's private parent keeps access scoped, and the original audio file modes stay unchanged.
    subprocess.run([ADB, "-s", serial, "shell", "chmod", "a+rwx", DEVICE_AUDIO], check=True)
    for name, source, extension in folders:
        target = f"{DEVICE_AUDIO}/{name}"
        adb(serial, "shell", "mkdir", "-p", target)
        if args.surahs:
            # `<SSS>*` matches a surah's file (001.mp3) and all of its ayah files (001001.mp3, 001002.mp3, ...).
            files = [str(path) for number in args.surahs.split(",") for path in sorted(source.glob(f"{int(number):03d}*.{extension}"))]
            if not files:
                sys.exit(f"No files for surahs {args.surahs} in {source}")
            print(adb(serial, "push", *files, target + "/")[-300:])
        else:
            # The trailing /. pushes the content of the folder, not the folder itself.
            print(run([ADB, "-s", serial, "push", f"{source}/.", target + "/"])[-300:])
        subprocess.run([ADB, "-s", serial, "shell", "chmod", "-R", "a+rX", target], check=True)
        subprocess.run([ADB, "-s", serial, "shell", "chmod", "a+rwx", target], check=True)
        count = adb(serial, "shell", f"ls {target} | wc -l")
        print(f"{count} files in {target} on {serial}")


if __name__ == "__main__":
    main()
