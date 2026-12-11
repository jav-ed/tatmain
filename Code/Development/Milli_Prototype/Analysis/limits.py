#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Inspect derived-key exposure to milli facet truncation; never print keys, queries or source text."""
import argparse
import json
from pathlib import Path
import re
import sys

HERE = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(HERE / "Tools"))
from environment import REPO, ROOT, REVISION, sha, verify_reference  # noqa: E402
from prepare import verify  # noqa: E402


def inspect(folder, limit):
    verify(folder)
    documents = {row["id"]: row["key"] for row in map(json.loads, (folder / "documents.jsonl").read_text().splitlines())}
    lengths = sorted(len(key.encode()) for key in documents.values())
    queries = [json.loads(line) for line in (folder / "queries.jsonl").read_text().splitlines()]
    exposed = 0
    for query in queries:
        target = query.get("target")
        if target is None:
            continue
        encoded = documents[target].encode()
        end = 0
        for char in documents[target]:
            width = len(char.encode())
            if end + width > limit:
                break
            end += width
        prefix = encoded[:end].decode("utf-8")
        # This is a structural risk count before milli normalization, not a simulated filter result.
        if query["key"] in documents[target] and query["key"] not in prefix:
            exposed += 1
    return {"corpus_sha256": sha(folder / "documents.jsonl"), "queries_sha256": sha(folder / "queries.jsonl"),
            "documents": len(documents), "cases": len(queries), "source_count": len(json.loads((folder / "metadata.json").read_text())["source_ids"]),
            "derived_key_bytes_before_facet_normalization": {"p50": lengths[len(lengths) // 2],
                "p95": lengths[int((len(lengths) - 1) * .95)], "max": lengths[-1], "above_facet_limit": sum(size > limit for size in lengths)},
            "target_queries_absent_from_first_limit_bytes_before_normalization": exposed,
            "engine_filter_executed": False}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--corpus", type=Path, action="append", help="verified existing comparison output; may repeat")
    parser.add_argument("--report", type=Path, default=ROOT / "Limits/facet-exposure.json")
    args = parser.parse_args()
    verify_reference()
    upstream = REPO / "Repos/meilisearch/crates/milli/src"
    text = (upstream / "lib.rs").read_text()
    maximum = int(re.search(r"const MAX_LMDB_KEY_LENGTH: usize = (\d+);", text).group(1))
    margin = int(re.search(r"pub const MAX_FACET_VALUE_LENGTH: usize = MAX_LMDB_KEY_LENGTH - (\d+);", text).group(1))
    limit = maximum - margin
    paths = [upstream / name for name in ("lib.rs", "search/facet/filter/index_filter.rs", "update/new/extract/faceted/extract_facets.rs")]
    report = {"date": "2026-10-27", "engine_revision": REVISION, "facet_value_limit_bytes": limit,
              "corpora": [inspect(folder, limit) for folder in args.corpus or [ROOT / "Bundled", ROOT / "Eight"]],
              "source_sha256": {str(path.relative_to(REPO)): sha(path) for path in [Path(__file__), *paths]},
              "boundary": "Structural exposure in Kotlin-derived keys before facet normalization; no filter/relevance/performance claim"}
    args.report.parent.mkdir(parents=True, exist_ok=True)
    args.report.write_text(json.dumps(report, indent=2) + "\n")
    print(json.dumps({"facet_limit_bytes": limit, "corpora": report["corpora"]}, indent=2))


if __name__ == "__main__":
    main()
