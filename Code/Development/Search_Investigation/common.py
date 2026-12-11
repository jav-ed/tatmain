"""Shared measurement and source-fidelity contracts for the requested engine study."""

import hashlib
import json
import os
import resource
import statistics
import time
from pathlib import Path

from Runtime.processes import rss_tree

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
OUTPUT = ROOT / "Scratch/Investigation/Search"


def fixtures():
    value = json.loads((HERE / "fixtures.json").read_text())
    docs, queries = value["documents"], value["queries"]
    ids = {doc["id"] for doc in docs}
    if len(ids) != len(docs) or any(set(q["relevant"]) - ids for q in queries):
        raise ValueError("Fixture contract: duplicate document IDs or unknown relevance ID")
    return docs, queries


def save(name, value):
    OUTPUT.mkdir(parents=True, exist_ok=True)
    path = OUTPUT / f"{name}.json"
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n")
    return path


def fixture_hash():
    return hashlib.sha256((HERE / "fixtures.json").read_bytes()).hexdigest()


def load_vectors():
    value = json.loads((OUTPUT / "e5_vectors.json").read_text())
    if value["fixture_sha256"] != fixture_hash():
        raise ValueError("E5 vectors are stale: fixture hash differs; rerun e5_trial.py first")
    return value


def evaluate(name, search, details):
    docs, queries = fixtures()
    originals = {doc["id"]: doc for doc in docs}
    results = []
    for query in queries:
        started = time.perf_counter()
        hits = search(query)
        elapsed = (time.perf_counter() - started) * 1000
        for hit in hits:
            if hit["id"] not in originals:
                raise ValueError(f"{name}: unknown source ID {hit['id']}")
            if hit["text"] != originals[hit["id"]]["text"]:
                raise ValueError(f"{name}: source text changed for {hit['id']}")
        relevant = set(query["relevant"])
        ids = [hit["id"] for hit in hits]
        rank = next((i + 1 for i, id_ in enumerate(ids) if id_ in relevant), None)
        results.append({**query, "hits": hits, "ms": elapsed, "first_relevant_rank": rank})
    positive = [r for r in results if r["relevant"]]
    groups = sorted({r["kind"] for r in positive})
    summary = {}
    for group in ["all_positive", *groups]:
        rows = positive if group == "all_positive" else [r for r in positive if r["kind"] == group]
        summary[group] = {
            "count": len(rows),
            "hit_at_1": sum(r["first_relevant_rank"] == 1 for r in rows),
            "hit_at_3": sum(r["first_relevant_rank"] is not None and r["first_relevant_rank"] <= 3 for r in rows),
            "mrr_at_3": statistics.mean(1 / r["first_relevant_rank"] if r["first_relevant_rank"] and r["first_relevant_rank"] <= 3 else 0 for r in rows),
        }
    times = [r["ms"] for r in results]
    value = {
        "engine": name, "date": "2026-10-25", "details": details,
        "fixture_sha256": fixture_hash(),
        "summary": summary, "median_ms": statistics.median(times),
        "max_ms": max(times), "peak_process_rss_mib": resource.getrusage(resource.RUSAGE_SELF).ru_maxrss / 1024,
        "absent_with_results": sum(bool(r["hits"]) for r in results if not r["relevant"]),
        "source_fidelity": "all returned text equals fixture text exactly", "queries": results,
        "live_process_tree": rss_tree(os.getpid()),
    }
    save(name, value)
    print(json.dumps({k: v for k, v in value.items() if k not in ["queries", "details"]}, ensure_ascii=False))
    return value
