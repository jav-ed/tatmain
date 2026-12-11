"""Run normal OpenViking HTTP ingestion/find with vectors_only and a real local encoder."""

import argparse
import json
import os
import sys
import time
import urllib.error
import urllib.request
import zipfile
from pathlib import Path

import httpx

from common import HERE, OUTPUT, evaluate, fixtures, save
from Runtime.processes import rss_tree, service

parser = argparse.ArgumentParser()
parser.add_argument("--e5-python", type=Path, required=True)
parser.add_argument("--model-dir", type=Path, required=True)
args = parser.parse_args()
docs, _ = fixtures()
run_dir = OUTPUT / "OpenVikingAPI" / str(time.time_ns())
source = run_dir / "Fixtures"
source.mkdir(parents=True)
for doc in docs:
    (source / (doc["id"] + ".txt")).write_text(doc["text"])
config = {
    "storage": {"workspace": str(run_dir / "Data"), "agfs": {"backend": "local"}, "vectordb": {"backend": "local"}},
    "embedding": {"dense": {"provider": "openai", "model": "multilingual-e5-small", "dimension": 384,
        "api_base": "http://127.0.0.1:19541/v1", "api_key": "local-synthetic-no-secret",
        "query_param": "query", "document_param": "passage", "encoding_format": "float"}},
    "vlm": {}, "retrieval": {"enable_intent": False}, "telemetry": {"tracer": {"enabled": False}},
    "server": {"host": "127.0.0.1", "port": 19542, "usage_reporter": {"enabled": False}},
}
config_path = run_dir / "ov.conf"
config_path.write_text(json.dumps(config))
env = {k: v for k, v in os.environ.items() if not k.startswith(("OPENVIKING_", "OPENAI_", "ANTHROPIC_", "CODEX_", "OV_"))}
env.update(DO_NOT_TRACK="1", HF_HUB_DISABLE_TELEMETRY="1", OMP_NUM_THREADS="2", OPENBLAS_NUM_THREADS="2")


def request(method, suffix, value=None):
    payload = None if value is None else json.dumps(value, ensure_ascii=False).encode()
    req = urllib.request.Request("http://127.0.0.1:19542" + suffix, payload, {"Content-Type": "application/json"}, method=method)
    try:
        with urllib.request.urlopen(req, timeout=90) as response:
            return json.load(response)
    except urllib.error.HTTPError as error:
        raise RuntimeError(f"OpenViking {method} {suffix}: {error.code}: {error.read().decode()}") from error


with service([str(args.e5_python), "-m", "Runtime.e5_server", "--model-dir", str(args.model_dir)],
    19541, run_dir / "embedding.log", env=env) as embedding:
    with service([str(Path(sys.executable).parent / "openviking-server"), "--config", str(config_path)],
        19542, run_dir / "server.log", env=env) as server:
        started = time.perf_counter()
        archive_path = run_dir / "fixtures.zip"
        with zipfile.ZipFile(archive_path, "w") as archive:
            for file in source.iterdir():
                archive.write(file, file.name)
        # The HTTP API intentionally refuses direct host paths; upload a snapshot instead.
        with archive_path.open("rb") as payload:
            upload = httpx.post("http://127.0.0.1:19542/api/v1/resources/temp_upload",
                files={"file": ("fixtures.zip", payload, "application/zip")}, timeout=30)
        upload.raise_for_status()
        uploaded = upload.json()
        save("openviking_api_upload", uploaded)
        ingested = request("POST", "/api/v1/resources", {"temp_file_id": uploaded["result"]["temp_file_id"],
            "to": "viking://resources/tatmain_synthetic", "processing_mode": "vectors_only", "wait": True})
        ingest_ms = (time.perf_counter() - started) * 1000
        save("openviking_api_ingestion", {"response": ingested, "ingest_ms": ingest_ms})
        language = {doc["id"]: doc["language"] for doc in docs}

        def search(query):
            result = request("POST", "/api/v1/search/find", {"query": query["text"],
                "target_uri": "viking://resources/tatmain_synthetic", "limit": len(docs),
                "score_threshold": 0, "read_content": True})
            save("openviking_api_last_response", result)
            hits = []
            for hit in result["result"]["resources"]:
                id_ = Path(hit["uri"]).stem
                if id_ not in language:
                    raise ValueError(f"Unexpected indexed node without a fixture source: {hit}")
                if language[id_] != query.get("exclude_language"):
                    hits.append({"id": id_, "text": hit["content"], "score": hit["score"]})
            return hits[:3]

        evaluate("openviking_api", search, {"package": "0.5.2", "scope": "HTTP add_resource vectors_only + find read_content",
            "llm": "not configured; embedding-only bridge", "ingest_ms": ingest_ms,
            "server_processes": rss_tree(server.pid), "embedding_processes": rss_tree(embedding.pid),
            "timing_scope": "full loopback HTTP API including CPU query encoding and source reads"})
