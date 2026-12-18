"""Time direct cosine scans over the same synthetic vectors as the index benchmark."""

import argparse
import json
import os
import statistics
import time
from pathlib import Path

import numpy as np

from benchmark import DIMS, PASSAGES_PER_SOURCE, fixture_hash, fixtures, scaled_rows


def measure(matrix, languages, queries, pack):
    # A single worker matches the intended low-cost encoder and avoids oversubscribing the host.
    inputs = [(np.array(pack["queries"][q["id"]], dtype=np.float32),
               languages != q["exclude_language"] if q.get("exclude_language") else None) for q in queries]

    def search(vector, accepted):
        scores = matrix @ vector
        if accepted is not None:
            scores[~accepted] = -np.inf
        best = np.argpartition(scores, -3)[-3:]
        return best[np.argsort(-scores[best])]

    for vector, accepted in inputs:
        search(vector, accepted)
    samples = []
    for _ in range(12):
        for vector, accepted in inputs:
            started = time.perf_counter()
            search(vector, accepted)
            samples.append((time.perf_counter() - started) * 1000)
    return {
        "matrix_bytes": matrix.nbytes,
        "median_ms": round(statistics.median(samples), 3),
        "p95_ms": round(float(np.percentile(samples, 95)), 3),
        "samples": len(samples),
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--pack", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    if os.environ.get("OPENBLAS_NUM_THREADS") != "1":
        raise ValueError("Set OPENBLAS_NUM_THREADS=1 before launching the exact scan benchmark")
    pack = json.loads(args.pack.read_text())
    if pack["fixture_sha256"] != fixture_hash() or pack["dimensions"] != DIMS:
        raise ValueError("Exact scan requires the compact 384-dimensional fixture pack")
    docs, queries = fixtures()
    matrix = np.empty((8 * PASSAGES_PER_SOURCE, DIMS), dtype=np.float32)
    languages = np.empty(matrix.shape[0], dtype=np.dtype("U8"))
    for first in (0, 4):
        start_idx = first * PASSAGES_PER_SOURCE
        for idx, row in enumerate(scaled_rows(docs, pack, first, 4, True, PASSAGES_PER_SOURCE), start_idx):
            matrix[idx] = row["_vectors"]["e5"]
            languages[idx] = row["language"]
    result = {str(n): measure(matrix[:n], languages[:n], queries, pack)
              for n in (4 * PASSAGES_PER_SOURCE, 8 * PASSAGES_PER_SOURCE)}
    with args.output.open("x", encoding="utf-8") as stream:
        json.dump(result, stream, indent=2)
    print(json.dumps(result, indent=2), flush=True)


if __name__ == "__main__":
    main()
