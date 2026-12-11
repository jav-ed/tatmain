"""Use the cached, original E5 ONNX artifact directly, without a memory service."""

import argparse
import time
from pathlib import Path

import numpy as np
import onnxruntime as ort
from common import evaluate, fixture_hash, fixtures, save
from Runtime.e5_model import Encoder

parser = argparse.ArgumentParser()
parser.add_argument("--model-dir", type=Path, required=True)
args = parser.parse_args()
started = time.perf_counter()
encoder = Encoder(args.model_dir)
load_ms = (time.perf_counter() - started) * 1000


docs, queries = fixtures()
started = time.perf_counter()
vectors = np.stack([encoder.encode("passage: " + d["text"]) for d in docs])
ingest_ms = (time.perf_counter() - started) * 1000
query_vectors, query_ms = {}, {}


def search(query):
    started = time.perf_counter()
    vector = encoder.encode("query: " + query["text"])
    query_ms[query["id"]] = (time.perf_counter() - started) * 1000
    query_vectors[query["id"]] = vector.tolist()
    scores = vectors @ vector
    selected = [i for i in np.argsort(-scores) if docs[i]["language"] != query.get("exclude_language")][:3]
    return [{"id": docs[i]["id"], "text": docs[i]["text"], "score": float(scores[i])} for i in selected]


evaluate("e5_direct", search, {"onnxruntime": ort.__version__, "model": "intfloat/multilingual-e5-small",
    "model_revision": args.model_dir.name, "providers": encoder.session.get_providers(), "dimension": vectors.shape[1],
    "prefixes": ["query: ", "passage: "], "pooling": "masked mean; unit L2", "load_ms": load_ms,
    "ingest_ms": ingest_ms, "timing_scope": "query tokenization + CPU encoding + exact cosine scan"})
save("e5_vectors", {"fixture_sha256": fixture_hash(), "documents": {d["id"]: vectors[i].tolist() for i, d in enumerate(docs)},
    "queries": query_vectors, "query_encoding_ms": query_ms,
    "model_revision": args.model_dir.name, "dimension": vectors.shape[1]})
