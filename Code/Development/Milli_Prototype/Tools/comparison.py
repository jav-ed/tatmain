"""Archive numeric evidence and surface matching/ranking differences; never archive source text or derived keys."""
import json
from statistics import median


def records(path):
    rows = [json.loads(line) for line in path.read_text().splitlines() if line.startswith('{')]
    if not rows or rows[-1]["kind"] != "complete":
        raise RuntimeError(f"Incomplete benchmark: {path}")
    return rows


def compare(output, runtime="desktop"):
    environment = json.loads((output / f"{runtime}-environment.json").read_text())
    # Inspect identity metadata and disposable keys locally; neither is emitted as document text.
    documents = {row["id"]: row for row in (json.loads(line) for line in (output / "documents.jsonl").read_text().splitlines())}
    evidence = {"runtime": runtime, "environment": environment, "metadata": json.loads((output / "metadata.json").read_text()), "runs": {}, "differences": []}
    for entry in environment["runs"]:
        data = records(output / f"{entry['name']}.jsonl")
        evidence["runs"][entry["name"]] = data
        for case in [row for row in data if row["kind"] == "case"]:
            ids = [hit["id"] for hit in case["hits"]]
            if len(ids) != len(set(ids)):
                raise RuntimeError(f"Duplicate source/reference: {entry['name']}, {case['id']}")
            for hit in case["hits"]:
                if documents[hit["id"]]["plain_sha256"] != hit["plain_sha256"]:
                    raise RuntimeError(f"Source identity changed: {entry['name']}, {case['id']}")
    rounds = environment["rounds"]
    for round_no in range(rounds):
        baseline = {row["id"]: row for row in evidence["runs"][f"{runtime}-{round_no}-kotlin"] if row["kind"] == "case"}
        for backend in ("strict", "ranked"):
            candidate = {row["id"]: row for row in evidence["runs"][f"{runtime}-{round_no}-{backend}"] if row["kind"] == "case"}
            if baseline.keys() != candidate.keys():
                raise RuntimeError("Query sets differ")
            for name, before in baseline.items():
                after = candidate[name]
                if before["query_sha256"] != after["query_sha256"]:
                    raise RuntimeError(f"Query identity differs for {name}")
                old = {hit["id"]: hit for hit in before["hits"]}
                new = {hit["id"]: hit for hit in after["hits"]}
                common = old.keys() & new.keys()
                difference = {"round": round_no, "backend": backend, "id": name, "category": before["category"],
                              "kotlin_total": before["total"], "milli_total": after["total"], "same_fingerprint": before["fingerprint"] == after["fingerprint"],
                              "shared_top50": len(common), "lost_kotlin_top50": len(old.keys() - new.keys()),
                              "extra_milli_top50": len(new.keys() - old.keys()),
                              "different_ranges_for_shared": sum(old[at]["ranges"] != new[at]["ranges"] for at in common),
                              "kotlin_median_ms": before["median_ms"], "milli_bridge_median_ms": after["median_ms"], "milli_core_median_ms": after["core_median_ms"]}
                if "target" in after:
                    difference["native_target_candidate"] = after["native_target_candidate"]
                if name in ("typo_0", "typo_1"):
                    anchor = {"typo_0": "mercy", "typo_1": "patient"}[name]
                    difference["typo_hits_containing_expected_token"] = sum(anchor in documents[at]["key"] for at in new)
                evidence["differences"].append(difference)
    summary = {}
    for backend in ("kotlin", "strict", "ranked"):
        runs = [data for name, data in evidence["runs"].items() if name.endswith('-' + backend)]
        cases = [row for data in runs for row in data if row["kind"] == "case" and row["category"] == "literal"]
        memory = [row for data in runs for row in data if row["kind"] == "memory"]
        first = [row for data in runs for row in data if row["kind"] == "first_query"]
        result = {"runtime": runtime, "backend": backend, "ordinary_median_of_case_medians_ms": median(row["median_ms"] for row in cases),
                  "native_core_median_ms": median(row["core_median_ms"] for row in cases) if backend != "kotlin" else None,
                  "ordinary_median_jvm_allocated_bytes": median(row["median_jvm_allocated_bytes"] for row in cases),
                  "process_rss_kib": [row["process_rss_kib"] for row in memory], "process_peak_rss_kib": [row["process_peak_rss_kib"] for row in memory]}
        result["first_query_ms"] = [row["elapsed_ms"] for row in first]
        if backend != "kotlin":
            result["native_open_ms"] = [row["native_open_ms"] for row in first]
        if backend != "kotlin":
            differences = [row for row in evidence["differences"] if row["backend"] == backend and row["round"] == 0]
            result["matching_cases"] = sum(row["same_fingerprint"] for row in differences)
            result["case_count"] = len(differences)
            equivalent = [row for row in evidence["differences"] if row["backend"] == backend and row["same_fingerprint"] and row["kotlin_total"] > 0]
            result["equivalent_positive_case_ids"] = sorted({row["id"] for row in equivalent})
            if equivalent:
                result["equivalent_positive_kotlin_ms"] = median(row["kotlin_median_ms"] for row in equivalent)
                result["equivalent_positive_milli_ms"] = median(row["milli_bridge_median_ms"] for row in equivalent)
            result["ordinary_equal_positive_example"] = [{key: row[key] for key in ("round", "kotlin_median_ms", "milli_bridge_median_ms", "milli_core_median_ms")} for row in evidence["differences"] if row["backend"] == backend and row["id"] == "literal_0" and row["same_fingerprint"]]
            result["lost_target_candidates"] = [row["id"] for row in differences if row.get("native_target_candidate") is False]
            result["ordinary_total_differences"] = [{key: row[key] for key in ("id", "kotlin_total", "milli_total", "lost_kotlin_top50", "different_ranges_for_shared")} for row in differences if row["category"] == "literal"]
            result["typo_cases"] = [{key: row[key] for key in ("id", "kotlin_total", "milli_total", "typo_hits_containing_expected_token")} for row in differences if row["category"] == "typo"]
        summary[backend] = result
        print(json.dumps(result))
    evidence["summary"] = summary
    path = output / f"comparison-{runtime}.json"
    path.write_text(json.dumps(evidence, indent=2) + "\n")
    print(f"Saved numeric evidence to {path}")
    return evidence
