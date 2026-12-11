"""Pin downloadable Needle artifacts and measure CPU embedding retrieval only."""

import hashlib
import importlib.metadata
import math
import os
import time
import zipfile
from pathlib import Path

from common import OUTPUT, evaluate, fixtures, save

# Disable SDK analytics before importing; never call generation or execute tools.
os.environ.update(DO_NOT_TRACK="1", NEEDLE_TELEMETRY="0", HF_HUB_DISABLE_TELEMETRY="1")
os.environ["HF_HOME"] = str(OUTPUT / "Needle/HuggingFace")
from huggingface_hub import hf_hub_download
import needle
from needle.agent import fetch

repo = "Cactus-Compute/needle3"
revision = "d6c7d6a2e9655505e0f8e23339356dd1705900eb"
engine_version = fetch.engine_version(3)
wheel_name = fetch.engine_wheel(engine_version, fetch._platform_tag(), 3)
paths = {}
for filename in ["needle3.cact", wheel_name, "README.md"]:
    paths[filename] = hf_hub_download(repo, filename, revision=revision)
library = OUTPUT / "Needle/libneedle.so"
library.parent.mkdir(parents=True, exist_ok=True)
with zipfile.ZipFile(paths[wheel_name]) as archive:
    library.write_bytes(archive.read("needle/libneedle3.so"))
os.environ["NEEDLE3_LIB_PATH"] = str(library)
started = time.perf_counter()
model = needle.Needle(weights=paths["needle3.cact"], tools=[], auto_date=False, generation=3)
load_ms = (time.perf_counter() - started) * 1000


def unit(values):
    norm = math.sqrt(sum(x * x for x in values))
    if not norm or not math.isfinite(norm):
        raise ValueError("Needle embedding must have finite, nonzero norm")
    return [x / norm for x in values]


docs, _ = fixtures()
started = time.perf_counter()
vectors = [unit(model.embed(d["text"])) for d in docs]
ingest_ms = (time.perf_counter() - started) * 1000
dimension = len(vectors[0])
if any(len(vector) != dimension for vector in vectors):
    raise ValueError("Needle returned inconsistent embedding dimensions")
save("needle_artifacts", {"hub_revision": revision, "engine": engine_version,
    "artifacts": {name: {"bytes": Path(path).stat().st_size,
        "sha256": hashlib.sha256(Path(path).read_bytes()).hexdigest()} for name, path in paths.items()},
    "library_bytes": library.stat().st_size})


def search(query):
    vector = unit(model.embed(query["text"]))
    scores = [sum(a * b for a, b in zip(vector, v, strict=True)) for v in vectors]
    order = sorted(range(len(docs)), key=lambda i: -scores[i])
    selected = [i for i in order if docs[i]["language"] != query.get("exclude_language")][:3]
    return [{"id": docs[i]["id"], "text": docs[i]["text"], "score": scores[i]} for i in selected]


try:
    evaluate("needle", search, {"package": importlib.metadata.version("cactus-needle"),
        "engine": engine_version, "hub_revision": revision, "dimension": dimension,
        "load_ms": load_ms, "ingest_ms": ingest_ms, "telemetry": "disabled",
        "timing_scope": "embedding worker IPC + CPU encoding + Python exact cosine scan"})
finally:
    model.close()
