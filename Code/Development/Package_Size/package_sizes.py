#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.10"
# dependencies = []
# ///
"""Measure packaged resource costs in an existing APK, without printing or modifying asset content.

Reports file and ZIP-compressed bytes per kind, compiled DEX bytes, largest font/image entries, APK hash and timestamp.
An older APK is only a dated baseline; build the intended release variant before claiming a current size or a saving.
Workflow: Project_Manag/Docs/Setup/asset_Hosting.md.
"""
import argparse
import hashlib
import json
from datetime import datetime, timezone
from pathlib import Path
from zipfile import ZipFile


def sha256_stream(handle):
    digest = hashlib.sha256()
    for chunk in iter(lambda: handle.read(1 << 20), b""):
        digest.update(chunk)
    return digest.hexdigest()


def category(name):
    suffix = Path(name).suffix.lower()
    if suffix in {".ttf", ".otf", ".woff", ".woff2"}:
        return "fonts"
    if suffix in {".webp", ".png", ".jpg", ".jpeg", ".avif"}:
        return "images"
    if name.startswith("assets/"):
        return "other_assets"
    return "code_and_other"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path, help="existing APK, ideally the release variant being assessed")
    parser.add_argument("--json", type=Path, help="optional machine-readable audit output")
    parser.add_argument("--compare", type=Path, help="a previous JSON measurement of the same APK variant; report net savings")
    parser.add_argument("--font-root", type=Path, help="verify the app's packaged font set and bytes against this generated font directory")
    args = parser.parse_args()
    if args.json and args.json.resolve() == args.apk.resolve():
        parser.error("The measurement output must not overwrite the APK being inspected")
    totals = {}
    largest = []
    with ZipFile(args.apk) as apk:
        # Keep the existing group totals comparable with old reports. DEX is a subset of code_and_other.
        dex = [entry for entry in apk.infolist() if entry.filename.startswith("classes")
               and entry.filename.endswith(".dex") and "/" not in entry.filename]
        if args.font_root:
            expected = {file.relative_to(args.font_root).as_posix(): file for file in args.font_root.rglob("*") if file.is_file()}
            if not expected:
                parser.error("The generated font directory must contain the selected offline fonts")
            prefix = "assets/composeResources/com.example.quran.resources/font/"
            entries = [entry for entry in apk.infolist() if entry.filename.startswith(prefix) and not entry.is_dir()]
            present = [entry.filename.removeprefix(prefix) for entry in entries]
            if len(set(present)) != len(present) or set(present) != set(expected):
                parser.error(f"Packaged fonts differ from the import: missing={sorted(set(expected) - set(present))}, unexpected={sorted(set(present) - set(expected))}")
            for entry in entries:
                with apk.open(entry) as packaged, expected[entry.filename.removeprefix(prefix)].open("rb") as generated:
                    if sha256_stream(packaged) != sha256_stream(generated):
                        parser.error(f"Packaged font bytes differ from the verified import: {entry.filename}")
        for entry in apk.infolist():
            if entry.is_dir():
                continue
            kind = category(entry.filename)
            row = totals.setdefault(kind, {"files": 0, "bytes": 0, "zip_bytes": 0})
            row["files"] += 1
            row["bytes"] += entry.file_size
            row["zip_bytes"] += entry.compress_size
            if kind in {"fonts", "images"}:
                largest.append({"path": entry.filename, "bytes": entry.file_size, "zip_bytes": entry.compress_size})
    with args.apk.open("rb") as handle:
        digest = sha256_stream(handle)
    record = {"apk": str(args.apk.resolve()), "apk_bytes": args.apk.stat().st_size, "sha256": digest,
              "modified_utc": datetime.fromtimestamp(args.apk.stat().st_mtime, timezone.utc).isoformat(),
              "dex": {"files": len(dex), "bytes": sum(item.file_size for item in dex),
                      "zip_bytes": sum(item.compress_size for item in dex)},
              "groups": totals, "largest_fonts_images": sorted(largest, key=lambda row: row["zip_bytes"], reverse=True)[:15]}
    if args.compare:
        previous = json.loads(args.compare.read_text(encoding="utf-8"))
        saved = previous["apk_bytes"] - record["apk_bytes"]
        record["comparison"] = {"before_sha256": previous["sha256"], "before_modified_utc": previous["modified_utc"],
                                "apk_bytes_saved": saved, "apk_percent_saved": round(100 * saved / previous["apk_bytes"], 3),
                                "compressed_font_bytes_saved": previous["groups"]["fonts"]["zip_bytes"] - totals["fonts"]["zip_bytes"]}
        if "dex" in previous:
            record["comparison"].update(
                dex_bytes_saved=previous["dex"]["bytes"] - record["dex"]["bytes"],
                compressed_dex_bytes_saved=previous["dex"]["zip_bytes"] - record["dex"]["zip_bytes"],
            )
    print(json.dumps(record, indent=2))
    if args.json:
        args.json.parent.mkdir(parents=True, exist_ok=True)
        args.json.write_text(json.dumps(record, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
