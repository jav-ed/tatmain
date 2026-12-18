"""Measure the compact backbone opened from disk with no graph-building work in the process."""

import argparse
import hashlib
import importlib
import json
import os
import resource
import statistics
import sys
import time
from pathlib import Path

import numpy as np

from benchmark import fixture_hash, fixtures, memory


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for flag in ("answer-repo", "model", "pack", "output"):
        parser.add_argument(f"--{flag}", type=Path, required=True)
    args = parser.parse_args()
    pieces = args.answer_repo / "Cache/Study/shallow11e/sentencepiece.model"
    pack = json.loads(args.pack.read_text())
    if pack["fixture_sha256"] != fixture_hash():
        raise ValueError("Runtime probe vector pack refers to a different fixture")
    for path, key in ((args.model, "model_sha256"), (pieces, "tokenizer_sha256")):
        with path.open("rb") as stream:
            if hashlib.file_digest(stream, "sha256").hexdigest() != pack[key]:
                raise ValueError(f"Runtime input does not match its recorded fingerprint: {path}")
    sys.path.insert(0, str(args.answer_repo / "Code/Build_Bundle"))
    encoder_class = importlib.import_module("encoder").Encoder
    before = memory(os.getpid())
    started = time.perf_counter()
    encoder = encoder_class(str(args.model), str(pieces))
    load_ms = (time.perf_counter() - started) * 1000
    _, queries = fixtures()
    largest_gap = 0.0
    timings = []
    for _ in range(3):
        for q in queries:
            started = time.perf_counter()
            vector = encoder.unit(q["text"])
            timings.append((time.perf_counter() - started) * 1000)
            expected = np.asarray(pack["queries"][q["id"]], dtype=np.float32)
            largest_gap = max(largest_gap, float(np.max(np.abs(vector - expected))))
    if largest_gap > 1e-5:
        raise ValueError(f"Fresh runtime vectors differ by {largest_gap}; limit is 1e-5")
    result = {
        "before_load_mib": before,
        "warm_mib": memory(os.getpid()),
        "peak_rss_mib": resource.getrusage(resource.RUSAGE_SELF).ru_maxrss / 1024,
        "load_ms": load_ms, "median_query_ms": statistics.median(timings),
        "samples": len(timings), "maximum_vector_error": largest_gap,
    }
    with args.output.open("x", encoding="utf-8") as stream:
        json.dump(result, stream, indent=2)
    print(json.dumps(result, indent=2), flush=True)


if __name__ == "__main__":
    main()
