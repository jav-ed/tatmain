"""Exercise only a dedicated synthetic bank on the existing Hindsight CPU service of the Unfair repository (Ludo when this was written)."""

import json
import time
import urllib.error
import urllib.request

from common import evaluate, fixtures, save

BASE = "http://127.0.0.1:18788"
BANK = "tatmain-synthetic-search-20261025"
PATH = f"/v1/default/banks/{BANK}"


def request(method, suffix, value=None):
    data = None if value is None else json.dumps(value, ensure_ascii=False).encode()
    req = urllib.request.Request(BASE + suffix, data, {"Content-Type": "application/json"}, method=method)
    try:
        with urllib.request.urlopen(req, timeout=90) as response:
            return json.load(response)
    except urllib.error.HTTPError as error:
        raise RuntimeError(f"Hindsight {method} {suffix}: {error.code}: {error.read().decode()}") from error


docs, _ = fixtures()
health = request("GET", "/health")
config = request("PUT", PATH, {"name": "Tatmain synthetic retrieval study", "retain_extraction_mode": "chunks", "enable_observations": False})
started = time.perf_counter()
retained = request("POST", PATH + "/memories", {"async": False, "items": [
    {"document_id": d["id"], "content": d["text"], "timestamp": "unset", "resolve_entities": False,
     "metadata": {"language": d["language"], "source": "synthetic:" + d["id"]},
     "tags": ["fixture:tatmain-search", "language:" + d["language"]]}
    for d in docs
]})
ingest_ms = (time.perf_counter() - started) * 1000
if retained.get("success") is not True:
    raise RuntimeError(f"Hindsight retain failed: {retained}")
save("hindsight_ingestion", {"health": health, "config": config, "retain": retained, "ingest_ms": ingest_ms})


def search(query):
    groups = [{"tags": ["fixture:tatmain-search"], "match": "any_strict"}]
    if query.get("exclude_language"):
        allowed = sorted({d["language"] for d in docs} - {query["exclude_language"]})
        groups.append({"tags": ["language:" + language for language in allowed], "match": "any_strict"})
    response = request("POST", PATH + "/memories/recall", {
        "query": query["text"], "budget": "low", "max_tokens": 4096, "tag_groups": groups,
    })
    return [{"id": h["document_id"], "text": h["text"]} for h in response["results"][:3]]


evaluate("hindsight", search, {"bank": BANK, "api": "0.10.2", "llm": "none", "extraction": "chunks",
    "embedding": "multilingual-e5-small ONNX", "reranker": "ms-marco-TinyBERT-L-2-v2", "ingest_ms": ingest_ms,
    "timing_scope": "loopback API including embedding, retrieval and reranking; warm service"})
