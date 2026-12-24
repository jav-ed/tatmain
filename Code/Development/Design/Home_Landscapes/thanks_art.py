"""Bundle the painted olive tree for the thanks page, so the page is whole on its first visit without a connection: uv run Code/Development/Design/Home_Landscapes/thanks_art.py"""
import subprocess

from import_into_app import REPO, sibling


def main():
    painting = sibling("Quran_Resources") / "Images/Landscapes/Masters/olive/painting.png"
    if not painting.is_file():
        raise SystemExit(f"thanks_art: the master of the olive tree is not at {painting}. It is kept in Quran_Resources, Images/Landscapes/Masters.")
    target = REPO / "shared/src/commonMain/composeResources/drawable/thanks_olive_tree.webp"
    # Its own pixels at a lower quality: the leaves hide what is lost, and the app grows by about 137 KB (the owner agreed to about 140, 2026-12-24).
    subprocess.run(["magick", str(painting), "-strip", "-define", "webp:method=6", "-quality", "62", str(target)], check=True)
    print(f"{target.relative_to(REPO)}: {target.stat().st_size} bytes")


if __name__ == "__main__":
    main()
