"""Read only explicitly selected complete recording evidence, shared by reporting and package verification."""
import hashlib
import json
from pathlib import Path
import re

HERE = Path(__file__).resolve().parent
SELECTION = HERE / "selection.json"


def sha256(path):
    with path.open("rb") as source:
        return hashlib.file_digest(source, "sha256").hexdigest()


def selected_records(selection=None):
    value = json.loads(SELECTION.read_bytes()) if selection is None else selection
    if value["schema"] != 1 or value["purpose"] != "verified-reciter-catalogue":
        raise ValueError("Expected an explicit verified-reciter-catalogue selection")
    seen = set()
    for item in value["recordings"]:
        if not re.fullmatch(r"mp3quran\.\d+\.json", item["file"]) or item["file"] in seen:
            raise ValueError(f"Invalid/duplicate selected evidence name: {item['file']}")
        seen.add(item["file"])
        path = HERE.parent / "Verified" / item["file"]
        if path.is_symlink() or sha256(path) != item["sha256"]:
            raise ValueError(f"Selected recording evidence changed: {path}")
        record = json.loads(path.read_bytes())
        if record["status"] != "complete-remote-verification" or set(record["surahs"]) != set(map(str, range(1, 115))):
            raise ValueError(f"Selected recording has not completed all 114 files: {path}")
        if len({row["sha256"] for row in record["surahs"].values()}) != 114:
            raise ValueError(f"Selected recording repeats an original audio hash: {path}")
        yield record
