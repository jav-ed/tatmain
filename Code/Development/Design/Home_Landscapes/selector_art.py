"""Bundle the small, fingerprinted wide paintings for offline quick ayah selection."""
import hashlib
import json

from import_into_app import REPO, sibling


def main():
    wide = sibling("Quran_Resources") / "Images/Landscapes/Wide"
    previews = json.loads((wide / "wide.json").read_text())["previews"]
    target = REPO / "shared/src/commonMain/composeResources/drawable"
    for name in ("dunes", "coast"):
        picture = wide / "landscapes-wide" / previews[name]
        data = picture.read_bytes()
        digest = hashlib.sha256(data).hexdigest()
        if picture.name != f"{name}-preview-{digest[:12]}.webp":
            raise SystemExit(f"Unexpected fingerprint for the quick selector painting {picture}")
        (target / f"selector_{name}.webp").write_bytes(data)


if __name__ == "__main__":
    main()
