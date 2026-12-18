"""Measure extra index memory on a disposable instance with the g12 resource settings."""

import argparse
import contextlib
import http.client
import json
import os
import statistics
import sys
import threading
import time
from pathlib import Path
from typing import Any

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from common import fixture_hash, fixtures  # noqa: E402
from Runtime.processes import service  # noqa: E402

PORT = 19614
PASSAGES_PER_SOURCE = 6236
BATCH = 2048
DIMS = 384


class Meili:
    def __init__(self):
        self.http = http.client.HTTPConnection("127.0.0.1", PORT, timeout=90)

    def request(self, method, path, payload=None):
        body = None if payload is None else json.dumps(payload, ensure_ascii=False, allow_nan=False).encode()
        self.http.request(method, path, body=body, headers={"Content-Type": "application/json"})
        response = self.http.getresponse()
        data = json.load(response)
        if not 200 <= response.status < 300:
            raise RuntimeError(f"Meilisearch {method} {path} returned {response.status}: {data}")
        return data

    def submit(self, method, path, payload):
        uid = self.request(method, path, payload)["taskUid"]
        deadline = time.monotonic() + 180
        while time.monotonic() < deadline:
            task = self.request("GET", f"/tasks/{uid}")
            if task["status"] == "succeeded":
                return
            if task["status"] in ("failed", "canceled"):
                raise RuntimeError(f"Meilisearch task {uid} {task['status']}: {task.get('error')}")
            time.sleep(0.05)
        raise TimeoutError(f"Meilisearch task {uid} did not complete within 180 seconds")

    def index(self, name, dimensions=None):
        self.submit("POST", "/indexes", {"uid": name, "primaryKey": "id"})
        settings: dict[str, Any] = {"searchableAttributes": ["text"], "filterableAttributes": ["source", "language"]}
        if dimensions:
            settings["embedders"] = {"e5": {"source": "userProvided", "dimensions": dimensions}}
        self.submit("PATCH", f"/indexes/{name}/settings", settings)

    def add(self, name, rows):
        self.submit("POST", f"/indexes/{name}/documents", rows)

    def search(self, name, query, vector=None, ratio=None):
        payload = {"q": query["text"], "limit": 3, "attributesToRetrieve": ["id"]}
        if language := query.get("exclude_language"):
            payload["filter"] = f'language != "{language}"'
        if vector is not None:
            payload.update(vector=vector, hybrid={"semanticRatio": ratio, "embedder": "e5"})
        return [hit["id"] for hit in self.request("POST", f"/indexes/{name}/search", payload)["hits"]]


@contextlib.contextmanager
def instance(binary, folder):
    folder.mkdir(exist_ok=True)
    env = {key: value for key, value in os.environ.items() if not key.startswith("MEILI_")}
    log = folder / f"server-{time.time_ns()}.log"
    command = [
        str(binary), "--http-addr", f"127.0.0.1:{PORT}", "--env", "development", "--no-analytics",
        "--db-path", str(folder / "data.ms"), "--dump-dir", str(folder / "dumps"),
        "--snapshot-dir", str(folder / "snapshots"), "--max-indexing-memory", "256MiB",
        "--max-indexing-threads", "1",
    ]
    with service(command, PORT, log, env=env) as process:
        client = Meili()
        try:
            yield client, process.pid
        finally:
            client.http.close()


def memory(pid):
    rollup = Path(f"/proc/{pid}/smaps_rollup").read_text()
    wanted = {"Pss", "Pss_Anon", "Pss_File", "Rss"}
    return {
        key: int(value.split()[0]) / 1024
        for line in rollup.splitlines() if ":" in line
        for key, value in [line.split(":", 1)] if key in wanted
    }


@contextlib.contextmanager
def sample_memory(pid):
    done = threading.Event()
    rows = [memory(pid)]

    def collect():
        while not done.wait(0.05):
            rows.append(memory(pid))

    sampler = threading.Thread(target=collect)
    sampler.start()
    try:
        yield rows
    finally:
        done.set()
        sampler.join()
        rows.append(memory(pid))


def snapshot(rows, select):
    return {key: round(select(row[key] for row in rows), 2) for key in rows[0]}


def allocated(folder):
    return sum(path.stat().st_blocks * 512 for path in folder.rglob("*") if path.is_file())


def scores(rows):
    positives = [(query, hits) for query, hits in rows if query["relevant"]]
    return {
        "positive": len(positives),
        "hit_at_1": sum(bool(set(hits[:1]) & set(q["relevant"])) for q, hits in positives),
        "hit_at_3": sum(bool(set(hits[:3]) & set(q["relevant"])) for q, hits in positives),
        "unrelated_with_hits": sum(bool(hits) for q, hits in rows if not q["relevant"]),
    }


def quality(client, docs, queries, models):
    report: dict[str, Any] = {}
    for name, pack in models.items():
        uid = f"fixture_{name}"
        client.index(uid, pack["dimensions"])
        client.add(uid, [
            {**doc, "_vectors": {"e5": pack["documents"][doc["id"]]}} for doc in docs
        ])
        matrix = np.array([pack["documents"][doc["id"]] for doc in docs], dtype=np.float32)
        direct = []
        for q in queries:
            vector = np.array(pack["queries"][q["id"]], dtype=np.float32)
            order = np.argsort(-(matrix @ vector))
            hits = [docs[i]["id"] for i in order if docs[i]["language"] != q.get("exclude_language")][:3]
            direct.append((q, hits))
        report[name] = {"direct": scores(direct)}
        for ratio in (0.0, 0.2, 0.5, 1.0):
            rows = [
                (q, client.search(uid, q) if ratio == 0 else client.search(uid, q, pack["queries"][q["id"]], ratio))
                for q in queries
            ]
            report[name][str(ratio)] = {
                **scores(rows), "ranking_differences_vs_direct": sum(a[1] != b[1] for a, b in zip(rows, direct)),
                "ranks": {q["id"]: hits for q, hits in rows},
            }
    return report


def scaled_rows(docs, pack, first_source, sources, with_vectors, per_source):
    # Distinct vectors near real synthetic help embeddings exercise index allocation without using translations.
    rng = np.random.default_rng(8164 + first_source)
    noise = np.random.default_rng(9237 + first_source)
    vectors = np.array([pack["documents"][doc["id"]] for doc in docs], dtype=np.float32)
    for source in range(first_source, first_source + sources):
        for offset in range(per_source):
            document = int(rng.integers(len(docs)))
            template = docs[document]
            row = {"id": f"{source}-{offset}", "source": source, "language": template["language"],
                   "text": f"{template['text']} Reference {int(rng.integers(8192)):04d}."}
            if with_vectors:
                candidate = vectors[document] + noise.normal(0, 0.035, DIMS).astype(np.float32)
                row["_vectors"] = {"e5": (candidate / np.linalg.norm(candidate)).tolist()}
            yield row


def add_scaled(client, name, docs, pack, first_source, sources, with_vectors, per_source):
    rows = []
    for row in scaled_rows(docs, pack, first_source, sources, with_vectors, per_source):
        rows.append(row)
        if len(rows) == BATCH:
            client.add(name, rows)
            rows.clear()
    if rows:
        client.add(name, rows)


def warm(client, pid, names, queries, pack):
    timings = {name: [] for name, _ in names}
    with sample_memory(pid) as search:
        for _ in range(3):
            for q in queries:
                for name, vectors in names:
                    start = time.perf_counter()
                    if vectors:
                        client.search(name, q, pack["queries"][q["id"]], 0.5)
                    else:
                        client.search(name, q)
                    timings[name].append((time.perf_counter() - start) * 1000)
    with sample_memory(pid) as steady:
        time.sleep(1)
    return {
        "warm_idle_mib": snapshot(steady, statistics.median),
        "warm_search_peak_mib": snapshot(search, max),
        "median_search_ms": {name: round(statistics.median(times), 2) for name, times in timings.items()},
    }


def measure(binary, folder, docs, queries, pack, vectors):
    baseline = [(f"background_{i}", False) for i in range(3)]
    names = baseline + [("tatmain", vectors)]
    with instance(binary, folder) as (client, _):
        for name, _ in baseline:
            client.index(name)
            add_scaled(client, name, docs, pack, 0, 1, False, 1411)
    report: dict[str, Any] = {}
    # Restart the throwaway process before each warm reading to exclude heap held by earlier indexing.
    with instance(binary, folder) as (client, pid):
        report["baseline"] = {**warm(client, pid, baseline, queries, pack),
                              "disk_allocated_bytes": allocated(folder)}
    for first in (0, 4):
        label = str((first + 4) * PASSAGES_PER_SOURCE)
        with instance(binary, folder) as (client, pid):
            warm(client, pid, baseline if first == 0 else names, queries, pack)
            start = time.monotonic()
            with sample_memory(pid) as indexing:
                if first == 0:
                    client.index("tatmain", DIMS if vectors else None)
                add_scaled(client, "tatmain", docs, pack, first, 4, vectors, PASSAGES_PER_SOURCE)
            count = client.request("GET", "/indexes/tatmain/stats")["numberOfDocuments"]
            if count != int(label):
                raise ValueError(f"Tatmain proxy index contains {count} documents, expected {label}")
            stage = {"index_elapsed_s": round(time.monotonic() - start, 2), "build_peak_mib": snapshot(indexing, max)}
            print(f"{folder.name}: indexed {count} in {stage['index_elapsed_s']} s", flush=True)
            stage["warm_idle_no_restart_mib"] = warm(client, pid, names, queries, pack)["warm_idle_mib"]
        with instance(binary, folder) as (client, pid):
            stage.update(warm(client, pid, names, queries, pack))
            stage["disk_allocated_bytes"] = allocated(folder)
        report[label] = stage
    return report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--binary", required=True, type=Path)
    parser.add_argument("--vector-dir", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--rounds", type=int, default=2)
    args = parser.parse_args()
    args.output.mkdir(parents=True)
    docs, queries = fixtures()
    models = {name: json.loads((args.vector_dir / f"{name}.json").read_text()) for name in ("original", "compact", "fitted")}
    if any(model["fixture_sha256"] != fixture_hash() for model in models.values()):
        raise ValueError("A vector pack was generated from a different fixture")
    with instance(args.binary.resolve(), args.output / "relevance") as (client, _):
        result = {"version": client.request("GET", "/version"), "quality": quality(client, docs, queries, models), "memory": {}}
    (args.output / "results.json").write_text(json.dumps(result, indent=2) + "\n")
    print("Fixture retrieval complete", flush=True)
    for round_ in range(1, args.rounds + 1):
        modes = ("hybrid", "lexical") if round_ % 2 else ("lexical", "hybrid")
        for mode in modes:
            label = f"{mode}_{round_}"
            result["memory"][label] = measure(
                args.binary.resolve(), args.output / label, docs, queries, models["compact"], vectors=mode == "hybrid"
            )
            (args.output / "results.json").write_text(json.dumps(result, indent=2) + "\n")
    print(f"Results: {args.output / 'results.json'}", flush=True)


if __name__ == "__main__":
    main()
