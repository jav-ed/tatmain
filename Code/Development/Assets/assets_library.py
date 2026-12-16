"""The tools and records of Quran_Resources, for the scripts of this folder that read or use them.

The fetch, verify and intake tools and the records of the media live in the Quran_Resources repo beside this one. Importing this module puts that repo's
Code/ on the import path: `import assets_library` first, then `from assets_manifest import ...` or `from Acquisition.transfer import ...` work.
"""
import sys
from pathlib import Path

ASSETS = Path(__file__).resolve().parents[3].parent / "02_Quran_Resources"
ASSETS_CODE = ASSETS / "Code"
MANIFEST_DIR = ASSETS / "Manifest"
if not ASSETS_CODE.is_dir():
    raise FileNotFoundError(f"The Quran_Resources repo is expected beside this one at {ASSETS}: its tools are imported from {ASSETS_CODE}")
sys.path.insert(0, str(ASSETS_CODE))
