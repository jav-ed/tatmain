#!/usr/bin/env python3
"""Make small offline gallery previews from the same verified portraits the app downloads."""
import hashlib
import json
import subprocess
from pathlib import Path

from import_into_app import REPO, sibling

OUT = REPO / "shared/src/commonMain/composeResources/files/background_previews"


def sources():
    resources = sibling("Quran_Resources")
    home = resources / "Images/Landscapes/Hosted/landscapes"
    records = json.loads((resources / "Code/Landscapes/selection.json").read_text())
    for name, entry in records["scenes"].items():
        # The unlit Moon painting is empty sky. Its published poster includes the shader's crescent.
        if name == "moon":
            wide = resources / "Images/Landscapes/Wide"
            poster = json.loads((wide / "wide.json").read_text())["previews"]["moon"]
            yield name, wide / "landscapes-wide" / poster, None
        elif name != "ebru":
            pin = entry["hosted"]["painting"]
            yield name, home / name / pin["file"], pin
    places = resources / "Images/Adhan/Hosted/adhan/backgrounds"
    for pin in json.loads((places / "manifest.json").read_text())["pictures"].values():
        if pin["frame"] == "portrait":
            yield pin["scene"], places / pin["file"], pin


def main():
    previews = {}
    for name, path, pin in sources():
        raw = path.read_bytes()
        digest = hashlib.sha256(raw).hexdigest()
        if name == "moon":
            if path.name != f"moon-preview-{digest[:12]}.webp":
                raise SystemExit(f"Moon poster fingerprint mismatch: {path}")
        elif len(raw) != pin["bytes"] or digest != pin["sha256"]:
            raise SystemExit(f"Gallery portrait {path} differs from its selection. Check the source before importing.")
        if name in previews:
            raise SystemExit(f"Two portraits claim the gallery key {name}")
        # Keep the horizon and foreground in the card even when the source has a tall empty sky.
        gravity = "Center" if name in {"moon", "makkah"} else "South"
        previews[name] = subprocess.check_output([
            "magick", "webp:-", "-resize", "180x264^", "-gravity", gravity, "-extent", "180x264+42+0" if name == "moon" else "180x264",
            "-strip", "-quality", "79", "webp:-",
        ], input=raw)
    OUT.mkdir(exist_ok=True, parents=True)
    for name, data in previews.items():
        (OUT / f"{name}.webp").write_bytes(data)
    print(f"{len(previews)} thumbnails, {sum(map(len, previews.values()))} bytes")


if __name__ == "__main__":
    main()
