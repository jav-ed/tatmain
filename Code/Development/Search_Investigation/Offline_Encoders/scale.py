"""Generate reproducible synthetic load for the EdgeVDB native comparison."""
import argparse
import hashlib
import json
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from common import fixture_hash, fixtures
from Shared_Index.benchmark import scaled_rows


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("pack", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    pack = json.loads(args.pack.read_bytes())
    if pack["fixture_sha256"] != fixture_hash() or pack["dimensions"] != 384:
        raise ValueError(f"{args.pack}: expected current help fixture and 384 dimensions")
    docs, queries = fixtures()
    args.output.mkdir(parents=True, exist_ok=False)
    # Match the two batches of four sources from November. No text is serialized.
    with (args.output / "rows.f32").open("xb") as stream:
        for first in (0, 4):
            for row in scaled_rows(docs, pack, first, 4, True, 6236):
                stream.write(np.asarray(row["_vectors"]["e5"], dtype="<f4").tobytes())
    original = np.array([pack["queries"][q["id"]] for q in queries], dtype="<f4")
    if original.shape != (25, 384):
        raise ValueError(f"Expected 25 query seeds of width 384, got {original.shape}")
    # The 475 perturbations exercise graph navigation only, never relevance.
    rng = np.random.default_rng(20261213)
    noisy = np.tile(original, (19, 1)) + rng.normal(0, 0.02, (475, 384)).astype("<f4")
    noisy /= np.linalg.norm(noisy, axis=1, keepdims=True)
    np.vstack((original, noisy)).tofile(args.output / "queries.f32")
    hashes = {}
    for file in sorted(args.output.glob("*.f32")):
        with file.open("rb") as stream:
            hashes[file.name] = hashlib.file_digest(stream, "sha256").hexdigest()
    print(json.dumps({"sha256": hashes, "encoder": pack["model_sha256"]}))


if __name__ == "__main__":
    main()
