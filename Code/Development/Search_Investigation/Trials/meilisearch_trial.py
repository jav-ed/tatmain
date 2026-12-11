"""An isolated CPU Meilisearch process, lexical and supplied-vector hybrid search."""

import argparse
import hashlib
import json
import os
import time
import urllib.error
import urllib.request
from pathlib import Path

from common import OUTPUT, evaluate, fixtures, load_vectors, save
from Runtime.processes import rss_tree, service

parser = argparse.ArgumentParser()
parser.add_argument("--binary", type=Path, required=True)
args = parser.parse_args()
docs, _ = fixtures()
vectors = load_vectors()
folder = OUTPUT / "Meilisearch" / str(time.time_ns())
folder.mkdir(parents=True)
url = "http://127.0.0.1:19543"


def request(method, suffix, value=None):
    payload = None if value is None else json.dumps(value, ensure_ascii=False).encode()
    req = urllib.request.Request(url + suffix, payload, {"Content-Type": "application/json"}, method=method)
    try:
        with urllib.request.urlopen(req, timeout=30) as response:
            return json.load(response)
    except urllib.error.HTTPError as error:
        raise RuntimeError(f"Meilisearch {method} {suffix}: {error.code}: {error.read().decode()}") from error


def task(value):
    deadline = time.monotonic() + 30
    while time.monotonic() < deadline:
        status = request("GET", f"/tasks/{value['taskUid']}")
        if status["status"] == "succeeded":
            return status
        if status["status"] in {"failed", "canceled"}:
            raise RuntimeError(f"Meilisearch task failed: {status}")
        time.sleep(0.05)
    raise TimeoutError(f"Meilisearch task {value['taskUid']} did not finish within 30s")


command = [str(args.binary), "--http-addr", "127.0.0.1:19543", "--env", "development", "--no-analytics",
    "--db-path", str(folder / "data.ms"), "--dump-dir", str(folder / "dumps"), "--snapshot-dir", str(folder / "snapshots"),
    "--max-indexing-memory", "256MiB", "--max-indexing-threads", "1"]
env = {k: v for k, v in os.environ.items() if not k.startswith("MEILI_")}
with service(command, 19543, folder / "server.log", env=env) as server:
    task(request("POST", "/indexes", {"uid": "synthetic", "primaryKey": "id"}))
    task(request("PATCH", "/indexes/synthetic/settings", {"searchableAttributes": ["text"], "filterableAttributes": ["language"],
        "embedders": {"e5": {"source": "userProvided", "dimensions": 384}}}))
    started = time.perf_counter()
    task(request("POST", "/indexes/synthetic/documents", [
        {**d, "_vectors": {"e5": vectors["documents"][d["id"]]}} for d in docs]))
    ingest_ms = (time.perf_counter() - started) * 1000

    def search(query, hybrid):
        body = {"q": query["text"], "limit": 3, "attributesToRetrieve": ["id", "text"], "showRankingScore": True}
        if query.get("exclude_language"):
            body["filter"] = "language != '" + query["exclude_language"] + "'"
        if hybrid:
            body.update(vector=vectors["queries"][query["id"]], hybrid={"semanticRatio": 0.5, "embedder": "e5"})
        response = request("POST", "/indexes/synthetic/search", body)
        return [{"id": h["id"], "text": h["text"], "score": h["_rankingScore"]} for h in response["hits"]]

    with args.binary.open("rb") as binary:
        digest = hashlib.file_digest(binary, "sha256").hexdigest()
    for hybrid in [False, True]:
        evaluate("meilisearch_hybrid" if hybrid else "meilisearch_lexical", lambda q: search(q, hybrid), {
            "version": request("GET", "/version"), "binary_sha256": digest,
            "ingest_ms": ingest_ms, "server_processes": rss_tree(server.pid),
            "embedding": "real precomputed CPU E5; userProvided" if hybrid else "none",
            "semantic_ratio": 0.5 if hybrid else 0,
            "timing_scope": "loopback API; hybrid query encoding excluded, measured separately in e5_direct"})
    save("meilisearch_resources", {"server_processes": rss_tree(server.pid),
        "disk_bytes": sum(p.stat().st_size for p in folder.rglob("*") if p.is_file())})
