"""Reconstruct only the production source bytes recorded by the original profile, without changing the checkout."""
import hashlib
import json
from pathlib import Path
import subprocess

# This revision's production bytes were checked against every original-profile source fingerprint.
BASELINE_REF = "d56b3695e4e39971432612c6cb73000de8556697"


def freeze_sources(repo: Path, output: Path, sources: list[Path]) -> list[Path]:
    evidence = repo / "Project_Manag/Docs/Research/search_Profiling_2026-10-26.json"
    recorded = json.loads(evidence.read_text())["exact_bundled_four_sources"]["provenance"]["source_sha256"]
    frozen = []
    for source in sources:
        relative = str(source.relative_to(repo))
        if relative not in recorded:
            raise RuntimeError(f"No original profile fingerprint for baseline source: {relative}")
        result = subprocess.run(["git", "show", f"{BASELINE_REF}:{relative}"], cwd=repo, capture_output=True, check=True)
        if hashlib.sha256(result.stdout).hexdigest() != recorded[relative]:
            raise RuntimeError(f"Pinned source differs from recorded baseline: {relative}; cannot reconstruct this comparison")
        target = output / "baseline_sources" / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(result.stdout)
        frozen.append(target)
    return frozen
