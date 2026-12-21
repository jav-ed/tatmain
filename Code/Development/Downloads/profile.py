#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Measure production recitation-catalogue construction and empty-install registration on the JVM.

Uses the shared memory/lock guard, with the emulator stopped. A new Scratch/Audit directory
keeps exact input/source fingerprints and JSONL samples. No network, Quran corpus or audio is used.
These JVM measurements do not establish Android startup time or installed-data behavior.
"""
import argparse
import hashlib
import json
from pathlib import Path
import statistics
import subprocess
import sys

REPO = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(REPO / ".agents/skills/app-skills/Code"))
from Build.bounded_gradle import run_gradle  # noqa: E402


def digest(path):
    with path.open("rb") as handle:
        return hashlib.file_digest(handle, "sha256").hexdigest()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--into", type=Path, required=True, help="new directory beneath this repository's Scratch/Audit")
    parser.add_argument("--samples", type=int, default=3)
    parser.add_argument("--wait-lock", type=float, default=0)
    parser.add_argument("--wait-ready", type=float, default=0, help="wait for room in the memory budget, at most 600 seconds")
    args = parser.parse_args()
    if not 1 <= args.samples <= 9:
        parser.error("Use 1–9 explicit profiling samples")
    output = args.into.resolve()
    audit = (REPO / "Scratch/Audit").resolve()
    if not output.is_relative_to(audit) or output == audit or args.into.is_symlink() or output.exists():
        parser.error("Profiling needs a new directory strictly beneath this repository's Scratch/Audit")
    metadata = REPO.parent / "02_Quran_Resources/Text/Tanzil/quran-data.xml"
    expected = json.loads((REPO.parent / "02_Quran_Resources/Manifest/assets_manifest.json").read_text())["files"]["Text/Tanzil/quran-data.xml"]["sha256"]
    if metadata.is_symlink() or digest(metadata) != expected:
        raise ValueError(f"Metadata original differs from its verified manifest identity: {metadata}")
    sources = [
        "shared/src/commonMain/kotlin/com/example/quran/core/data/QuranRepository.kt",
        "shared/src/commonMain/kotlin/com/example/quran/core/download/install/DownloadCenter.kt",
        "shared/src/commonMain/kotlin/com/example/quran/core/download/install/DownloadStore.kt",
        "shared/src/commonMain/kotlin/com/example/quran/core/download/install/store/SharedFiles.kt",
        "shared/src/commonMain/kotlin/com/example/quran/core/download/install/store/DownloadInventory.kt",
        "shared/src/commonMain/kotlin/com/example/quran/core/download/kinds/RecitationPacks.kt",
        "shared/src/commonMain/kotlin/com/example/quran/core/download/kinds/SurahRecitationPacks.kt",
        "shared/src/commonMain/kotlin/com/example/quran/core/download/kinds/JuzPacks.kt",
        "shared/src/commonMain/kotlin/com/example/quran/core/download/model/DownloadPack.kt",
        "shared/src/commonMain/kotlin/com/example/quran/core/audio/Reciter.kt",
        "desktopApp/src/main/kotlin/com/example/quran/downloads/CatalogueProfile.kt",
        "desktopApp/build.gradle.kts",
        "Code/Development/Downloads/profile.py",
        "Code/Development/Assets/Reciters/Catalogue/selection.json",
    ]
    state = {"git_head": subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=REPO, text=True).strip(),
             "sources": {path: digest(REPO / path) for path in sources}, "metadata_sha256": expected,
             "samples": args.samples, "scope": "JVM production catalogue plus synchronous empty-install registration; observers/workers disabled"}
    output.mkdir(parents=True)
    (output / "inputs.json").write_text(json.dumps(state, indent=2) + "\n")
    code = run_gradle([":desktopApp:profileRecitationCatalogue"], ["-q", f"-Pquran.downloadProfile.metadata={metadata}",
                      f"-Pquran.downloadProfile.output={output / 'samples.jsonl'}", f"-Pquran.downloadProfile.samples={args.samples}"],
                      lock_wait_seconds=args.wait_lock, ready_wait_seconds=args.wait_ready)
    if code:
        raise SystemExit(f"Catalogue profiling failed with exit {code}; retain {output} for diagnosis")
    if digest(metadata) != expected or any(digest(REPO / path) != sha for path, sha in state["sources"].items()):
        raise ValueError("A profiling input/source changed during the run; do not accept these measurements")
    rows = [json.loads(line) for line in (output / "samples.jsonl").read_text().splitlines()]
    if len(rows) != args.samples or [row["sample"] for row in rows] != list(range(args.samples)) or len({row["identity"] for row in rows}) != 1:
        raise ValueError("Profiling samples are missing, reordered or identify different catalogue bytes")
    catalogues = ["shared/build/generated/reciterCatalogue/resources/files/downloads/surah_recitations.txt",
                  "shared/build/generated/reciterCatalogue/kotlin/com/example/quran/core/audio/catalogue/ExpandedReciters.kt"]
    state["catalogues"] = {"Quran_Resources/Code/download_catalog_recitations.txt": digest(REPO.parent / "02_Quran_Resources/Code/download_catalog_recitations.txt"),
                           **{path: digest(REPO / path) for path in catalogues}}
    (output / "inputs.json").write_text(json.dumps(state, indent=2) + "\n")
    summary = {"samples": len(rows), "identity": rows[0]["identity"], "packs": rows[0]["packs"], "files": rows[0]["files"],
               "median_catalogue_ms": statistics.median(row["catalogue_ms"] for row in rows),
               "median_register_ms": statistics.median(row["register_ms"] for row in rows),
               "metadata_calls": [row["metadata_calls"] for row in rows], "list_calls": [row["list_calls"] for row in rows]}
    (output / "summary.json").write_text(json.dumps(summary, indent=2) + "\n")
    print(json.dumps(summary, indent=2))


if __name__ == "__main__":
    main()
