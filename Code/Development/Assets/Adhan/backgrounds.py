"""Refuse an APK that ships the listening paintings or the CDN catalogue."""
import argparse
from hashlib import sha256
import json
from pathlib import Path
import sys
from zipfile import ZipFile

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from assets_library import ASSETS_CODE


def check_apk(path: Path) -> None:
    root = ASSETS_CODE.parent / "Images/Adhan"
    manifest = (root / "Hosted/adhan/backgrounds/manifest.json").read_bytes()
    pictures = json.loads(manifest)["pictures"]
    digests = {item["sha256"] for item in pictures.values()} | {sha256(manifest).hexdigest()}
    legacy = root / "dusk.webp"
    if legacy.exists():
        digests.add(sha256(legacy.read_bytes()).hexdigest())
    forbidden = {"adhan_dusk.webp"} | {item["file"] for item in pictures.values()}
    with ZipFile(path) as archive:
        for entry in archive.infolist():
            if Path(entry.filename).name in forbidden or sha256(archive.read(entry)).hexdigest() in digests:
                raise SystemExit(f"{path}: bundled adhan background resource {entry.filename} ({entry.compress_size} bytes)")
    print(f"{path.stat().st_size} APK bytes. No bundled Dusk, background manifest or hosted paintings ({len(pictures)} checked).")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    check_apk(parser.parse_args().apk)
