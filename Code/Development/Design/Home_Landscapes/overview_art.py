"""Bundle the wide Dusk scene for Overview, including the first offline visit."""
import hashlib
import json
import subprocess

from import_into_app import REPO, sibling


def main():
    root = sibling("Quran_Resources") / "Images/Adhan/Hosted/adhan/backgrounds"
    pictures = json.loads((root / "manifest.json").read_text())["pictures"]
    pin, = (p for p in pictures.values() if p["scene"] == "dusk" and p["frame"] == "wide")
    raw = (root / pin["file"]).read_bytes()
    if len(raw) != pin["bytes"] or hashlib.sha256(raw).hexdigest() != pin["sha256"]:
        raise SystemExit(f"Overview artwork differs from the published Dusk selection in {root}")
    target = REPO / "shared/src/commonMain/composeResources/drawable/overview_dusk.webp"
    target.write_bytes(subprocess.check_output([
        "magick", "webp:-", "-resize", "1152x", "-strip", "-quality", "88", "webp:-",
    ], input=raw))


if __name__ == "__main__":
    main()
