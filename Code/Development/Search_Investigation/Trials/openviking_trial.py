"""Real OpenViking embedded vector storage, using measured CPU E5 embeddings."""

import importlib.metadata
import json
import time
from pathlib import Path

from openviking.storage.vectordb.collection.local_collection import get_or_create_local_collection
from openviking.storage.vectordb.collection.result import FetchDataInCollectionResult

from common import OUTPUT, evaluate, fixtures, load_vectors, save

docs, _ = fixtures()
vectors = load_vectors()
dimension = vectors["dimension"]
path = OUTPUT / "OpenVikingVector" / str(time.time_ns())
meta = {"CollectionName": "tatmain_synthetic", "Fields": [
    {"FieldName": "id", "FieldType": "string", "IsPrimaryKey": True},
    {"FieldName": "vector", "FieldType": "vector", "Dim": dimension},
    {"FieldName": "language", "FieldType": "string"},
    {"FieldName": "text", "FieldType": "string"},
]}
started = time.perf_counter()
collection = get_or_create_local_collection(meta_data=meta, path=str(path))
inserted = collection.upsert_data([{**doc, "vector": vectors["documents"][doc["id"]]} for doc in docs])
if len(inserted.ids) != len(docs):
    raise RuntimeError(f"OpenViking inserted {len(inserted.ids)} records, expected {len(docs)}")
collection.create_index("cpu", {"IndexName": "cpu", "VectorIndex": {"IndexType": "flat", "Distance": "ip"}, "ScalarIndex": ["language"]})
ingest_ms = (time.perf_counter() - started) * 1000


def search(query):
    # Corpus is intentionally tiny: filter the complete result set before top-3 scoring.
    result = collection.search_by_vector("cpu", dense_vector=vectors["queries"][query["id"]],
        limit=len(docs), output_fields=["text", "language"])
    hits = []
    for hit in result.data:
        fields = hit.fields
        if fields is None:
            raise ValueError(f"OpenViking search contract: missing requested source fields for {hit.id}")
        if fields["language"] != query.get("exclude_language"):
            hits.append({"id": hit.id, "text": fields["text"], "score": hit.score})
        if len(hits) == 3:
            break
    return hits


try:
    evaluate("openviking_vector", search, {"package": importlib.metadata.version("openviking"),
        "scope": "embedded vector layer only; not L0/L1 generation or hierarchical find/search",
        "embedding": "precomputed real multilingual-e5-small CPU embeddings", "dimension": dimension,
        "index": "flat inner product of unit vectors", "ingest_ms": ingest_ms,
        "timing_scope": "vector lookup only; query embedding measured separately in e5_direct"})
finally:
    collection.close()

# Close and reopen to verify that exact text and source IDs survive disk persistence.
collection = get_or_create_local_collection(path=str(path))
try:
    fetched = collection.fetch_data([doc["id"] for doc in docs])
    if not isinstance(fetched, FetchDataInCollectionResult):
        raise TypeError(f"OpenViking fetch contract: expected FetchDataInCollectionResult, received {type(fetched).__name__}")
    actual = {}
    for item in fetched.items:
        if item.fields is None:
            raise ValueError(f"OpenViking persistence contract: source fields absent for {item.id}")
        actual[item.id] = item.fields["text"]
    if actual != {doc["id"]: doc["text"] for doc in docs}:
        raise RuntimeError("OpenViking persisted source contract failed after reopen")
    save("openviking_persistence", {"verified_records": len(actual), "exact_text": True,
        "disk_bytes": sum(p.stat().st_size for p in path.rglob("*") if p.is_file())})
finally:
    collection.close()
