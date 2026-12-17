#!/usr/bin/env python3
# /// script
# requires-python = ">=3.11"
# ///
"""Brings the website's adhan scenes into the app: shaders and geometry, never retyped.

    uv run Code/Development/Design/Web_Scenes/import_into_app.py

export.ts reads Tatmain_Web's own modules (the website is only read) and writes one JSON file per scene into the
app's bundled files. Run it again whenever the website's scenes change, then build. The paintings are not copied:
the app downloads them like every background. Al-Aqsa's reference cloth frames go to the test's resources, since
only AqsaClothTest reads them and the app should not carry them. Investigation/Ui_Assets/Animation/Web_Scenes has the why.
"""
import json
import re
import subprocess
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[3]
REPO_PATHS = REPO / "Project_Manag/Docs/Setup/internal_Repo_Paths.md"
OUT = REPO / "shared/src/commonMain/composeResources/files/web_scenes"
REFERENCE = REPO / "shared/src/jvmTest/resources/web_scenes/aqsa_reference.json"
SCENES = {"makkah", "madinah", "java", "sahel", "andalusia", "dusk", "fjord", "aqsa"}


def sibling(shortcut: str) -> Path:
    # Sibling repositories are named by shortcut and resolved in one table, never by a path written here.
    match = re.search(rf"^\| `{shortcut}` \| `([^`]+)` \|", REPO_PATHS.read_text(), re.M)
    if not match:
        raise SystemExit(f"import_into_app: {REPO_PATHS} has no row for `{shortcut}`.")
    return Path(match[1])


def main() -> None:
    web = sibling("Tatmain_Web")
    OUT.mkdir(parents=True, exist_ok=True)
    for old in OUT.glob("*.json"):
        old.unlink()
    subprocess.run(["bun", str(HERE / "export.ts"), str(web), str(OUT), "app"], check=True)
    written = {path.stem for path in OUT.glob("*.json")}
    if written != SCENES:
        raise SystemExit(f"import_into_app: expected the scenes {sorted(SCENES)}, export.ts wrote {sorted(written)}.")
    aqsa = OUT / "aqsa.json"
    scene = json.loads(aqsa.read_text())
    if "reference" not in scene:
        raise SystemExit("import_into_app: export.ts wrote aqsa.json without its reference cloth frames, which AqsaClothTest needs.")
    REFERENCE.parent.mkdir(parents=True, exist_ok=True)
    REFERENCE.write_text(json.dumps(scene.pop("reference"), separators=(",", ":")))
    aqsa.write_text(json.dumps(scene, separators=(",", ":")))
    for path in sorted(OUT.glob("*.json")) + [REFERENCE]:
        json.loads(path.read_text())
        print(f"{path.name}: {path.stat().st_size // 1024} KiB")


if __name__ == "__main__":
    main()
