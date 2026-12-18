"""Measure reference retrieval only. Save counts and reference IDs, never the wording of a source."""
import argparse
import json
import sqlite3
import sys
from pathlib import Path

import numpy as np
from matrices import encode, load_model
from judgments import REVISION, fingerprints, load, prompts

ROOT = Path(__file__).resolve().parents[1]
sys.path[:0] = [str(ROOT), str(ROOT / "Offline_Encoders")]
from Offline_Encoders.alignment import SOURCES, read_source
from Offline_Encoders.encoders import PINS, quantized

from ranking import lexical, ranked, fuse
from topic_labels import routing


def assess(ids, ranks, spans):
    outcomes, complete, reciprocal, hit = [], 0, 0., []
    for key, order in zip(ids, ranks, strict=True):
        if key not in spans:
            continue
        direct = set.union(*spans[key])
        rank = next((i for i, row in enumerate(order[:10], 1) if row in direct), 0)
        outcomes.append(rank)
        reciprocal += 1/rank if rank else 0
        complete += any(group.issubset(order[:10]) for group in spans[key])
        if 1 <= rank <= 3:
            hit.append(key)
    return {"positive": len(outcomes), "top1": outcomes.count(1),
            "top3": len(hit), "top10": sum(x>0 for x in outcomes), "complete_at10": complete,
            "mrr10": round(reciprocal / len(outcomes), 5), "hit3_ids": hit,
            "negative_with_hits": sum(bool(r) for k, r in zip(ids, ranks, strict=True) if k not in spans)}


def gates(ids, scores, ranks, spans, split):
    # Allow at most one hit on the 30 train/dev negatives. Keep the 51 judged test prompts separate.
    development = [i for i, k in enumerate(ids) if split[k] != "test" and k not in spans]
    test = [i for i, k in enumerate(ids) if split[k] == "test"]
    if len(development) != 30 or len(test) != 51:
        raise ValueError("Expected 30 calibration negatives and 51 judged test queries")
    values = np.max(scores, axis=1)
    threshold = sorted(values[development], reverse=True)[1]
    result: dict[str, object] = {"threshold_exclusive": float(threshold)}
    for setting in ("raw", "threshold"):
        selected = [ranks[i] if setting == "raw" or values[i] > threshold else [] for i in test]
        s = assess([ids[i] for i in test], selected, spans)
        s["positive_withheld"] = sum(ids[i] in spans and not rows for i, rows in zip(test, selected, strict=True))
        result[setting] = s
    return result


def trials(model, vectors, queries, keys, spans, split, texts=None):
    ids = list(queries)
    if not set(ids).issubset(split):
        raise ValueError("Unexpected query IDs outside the benchmark")
    query_vectors = encode(model, queries.values())
    similarities = {src: query_vectors @ matrix.T for src, matrix in vectors.items()}
    similarities["mean"] = np.mean(list(similarities.values()), axis=0)
    similarities["maximum"] = np.maximum.reduce([similarities[src] for src in SOURCES])
    rankings = {name: ranked(scores) for name, scores in similarities.items()}
    directory = {}
    if texts is not None:
        src, collection = texts
        rankings["keyword"] = lexical(collection, queries.values())
        rankings["hybrid"] = fuse(rankings["keyword"], rankings[src])
        rankings["hybrid_mean"] = fuse(rankings["keyword"], rankings["mean"])
        rankings["int8"] = ranked(query_vectors @ quantized(vectors[src]).T)
        for pos, k in enumerate(ids):
            if k not in spans:
                continue
            directory[k] = {}
            for method in ("keyword", src, "hybrid", "mean"):
                directory[k][method] = [f"{keys[row][0]}:{keys[row][1]}" for row in rankings[method][pos][:3]]
    report = {"metrics": {name: assess(ids, ranks, spans) for name, ranks in rankings.items()}}
    if texts is None:
        report["gates"] = {name: gates(ids, matrix, rankings[name], spans, split)
                           for name, matrix in similarities.items()}
    else:
        report["top3_refs"] = directory
    return report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("work", "assets", "ram", "output"):
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    model = load_model(args.work)
    sources = {src: read_source(args.assets, src) for src in SOURCES}
    keys = list(sources[SOURCES[0]])
    vectors = {}
    for src, rows in sources.items():
        matrix = np.load(args.ram / f"{src}.npy", allow_pickle=False)
        if (list(rows) != keys or matrix.shape != (6236, 384) or matrix.dtype != np.float32
                or not np.allclose(np.linalg.norm(matrix, axis=1), 1, atol=1e-5)):
            raise ValueError(f"{src}: incomplete or invalid matrix")
        # Guard against swapped or stale source files without retaining a fingerprint of a translation.
        for i in range(0, len(keys), 257):
            if not np.allclose(matrix[i], model.vector(model.ids(rows[keys[i]], False)), atol=1e-5):
                raise ValueError(f"{src}: vector mismatch at reference {keys[i]}")
        vectors[src] = matrix
    arabic, split, spans = load(args.work, keys)
    report = {"benchmark_revision": REVISION, "inputs": fingerprints(args.work), "bekko": PINS["bekko"],
              "sqlite": sqlite3.sqlite_version, "numpy": np.__version__, "unjudged": [504],
              "runs": {"ar": trials(model, vectors, arabic, keys, spans, split)}}
    for lang, src in zip(("en","de","ur","everyday"), (*SOURCES,SOURCES[0]), strict=True):
        queries = prompts("everyday.tsv","en") if lang == "everyday" else prompts("topics.tsv", lang)
        report["runs"][lang] = trials(model, vectors, queries, keys, spans, split, (src, sources[src].values()))
    for src in SOURCES:
        read_source(args.assets, src)
    report["routing"] = routing(model, arabic, spans, split)
    with args.output.open("x") as stream:
        json.dump(report, stream, indent=1, allow_nan=False)
        stream.write("\n")


if __name__ == "__main__":
    main()
