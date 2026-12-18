"""Desktop query cost, labelled results and numeric inputs for the Android CPU probe."""
import argparse
import json
import os
import resource
import sys
import time
from pathlib import Path
import numpy as np
from encoders import Encoder, PINS, check_files, quantized, units

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from common import fixtures, fixture_hash
from Shared_Index.benchmark import memory, scores


def rank(docs, queries, matrix, requests):
    results = []
    ranks = {}
    for q, vector in zip(queries, requests, strict=True):
        order = np.argsort(-(matrix @ vector))
        hits = [docs[i]["id"] for i in order if docs[i]["language"] != q.get("exclude_language")][:3]
        results.append((q, hits))
        ranks[q["id"]] = hits
    return {**scores(results), "ranks": ranks}


def measure(name, model, tokenizer, folder):
    check_files(name, model, tokenizer)
    docs, queries = fixtures()
    before = memory(os.getpid())
    start = time.perf_counter()
    encoder = Encoder(name, model, tokenizer)
    load_ms = (time.perf_counter() - start) * 1000
    matrix = np.stack([encoder.vector(encoder.ids(x["text"], False)) for x in docs])
    ids = [encoder.ids(q["text"], True) for q in queries]
    requests = np.stack([encoder.vector(seq) for seq in ids])
    # Numeric IDs of synthetic help queries only. No source material enters this file.
    with (folder / f"{name}.bin").open("xb") as stream:
        for seq, vector in zip(ids, requests, strict=True):
            stream.write(np.asarray([len(seq), *seq], dtype="<i8").tobytes())
            stream.write(vector.astype("<f4").tobytes())
    times = []
    for _ in range(6):
        for q in queries:
            start = time.perf_counter()
            encoder.vector(encoder.ids(q["text"], True))
            times.append((time.perf_counter() - start) * 1000)
    report = {"fixture": fixture_hash(), "sha256": PINS[name], "model_bytes": Path(model).stat().st_size,
              "tokenizer_bytes": Path(tokenizer).stat().st_size, "load_ms": load_ms, "samples": len(times),
              "median_ms": float(np.median(times)), "p95_ms": float(np.percentile(times, 95)),
              "before": before, "warm": memory(os.getpid()),
              "peak_rss_mib": resource.getrusage(resource.RUSAGE_SELF).ru_maxrss / 1024}
    for size in ([384, 128] if name == "bekko" else [384]):
        rows, vectors = units(matrix[:, :size]), units(requests[:, :size])
        report[f"float{size}"] = rank(docs, queries, rows, vectors)
        report[f"int8_{size}"] = rank(docs, queries, quantized(rows), vectors)
    print(name, {k: v for k, v in report.items() if not isinstance(v, dict)}, flush=True)
    with (folder / f"{name}.json").open("x") as stream:
        json.dump(report, stream, indent=2, allow_nan=False)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("inputs", type=Path)
    parser.add_argument("name", choices=PINS)
    parser.add_argument("folder", type=Path)
    args = parser.parse_args()
    model, tokenizer = json.loads(args.inputs.read_bytes())[args.name]
    measure(args.name, model, tokenizer, args.folder)
