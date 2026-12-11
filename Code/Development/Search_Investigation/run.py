"""Repeat the local study sequentially and retain compact evidence outside Scratch."""

import argparse
import hashlib
import importlib.metadata
import json
import os
import platform
import subprocess
import sys
import urllib.request
from pathlib import Path

from common import HERE, OUTPUT, ROOT, fixture_hash, save
from Runtime.processes import rss_tree

E5_REVISION = "614241f622f53c4eeff9890bdc4f31cfecc418b3"
NEEDLE_REVISION = "d6c7d6a2e9655505e0f8e23339356dd1705900eb"
parser = argparse.ArgumentParser()
parser.add_argument("--unfair-code", type=Path, required=True)  # Unfair repo root: holds Local_State/Hindsight_Trial
parser.add_argument("--sources", type=Path, required=True)  # folder with the openviking, cactus and hindsight clones (Installations Repos/Search)
parser.add_argument("--meili-binary", type=Path, required=True)
parser.add_argument("--caddy-binary", type=Path, required=True)
parser.add_argument("--only", nargs="+", choices=["lexical", "e5", "hindsight", "needle", "openviking_vector", "openviking_api", "meilisearch", "caddy"])
args = parser.parse_args()
runtime = OUTPUT / "Runtime/bin/python"
if Path(sys.prefix).resolve() != runtime.parent.parent.resolve():
    raise RuntimeError(f"Use the investigation interpreter through uv run --python {runtime}; no global package changes")
state = args.unfair_code / "Local_State/Hindsight_Trial"
model = state / "Models/HuggingFace/hub/models--intfloat--multilingual-e5-small/snapshots" / E5_REVISION
if not (model / "onnx/model.onnx").is_file():
    raise FileNotFoundError(f"Expected the existing, pinned Hindsight-trial E5 artifact at {model}; no automatic model substitution")
if args.only is None or "hindsight" in args.only:
    receipt = json.loads((state / "Runtime/service.json").read_text())
    fields = Path(f"/proc/{receipt['pid']}/stat").read_text().rsplit(") ", 1)[1].split()
    if fields[19] != receipt["start_ticks"]:
        raise RuntimeError("Hindsight launch receipt refers to a reused PID; start the maintained Ludo service first")
    settings = json.loads((state / "Runtime/settings.json").read_text())
    for key, expected in {"HINDSIGHT_API_LLM_PROVIDER": "none", "HINDSIGHT_API_RETAIN_EXTRACTION_MODE": "chunks",
        "HINDSIGHT_API_ENABLE_OBSERVATIONS": "false", "HINDSIGHT_API_EMBEDDINGS_ONNX_MODEL_ID": "intfloat/multilingual-e5-small"}.items():
        if settings[key] != expected:
            raise RuntimeError(f"Hindsight profile contract: {key} must be {expected}; do not change a colleague's service")


def trial(module, arguments=()):
    path = OUTPUT / (module + ".log")
    with path.open("w") as log:
        result = subprocess.run(["uv", "run", "--no-project", "--python", str(runtime), "--module", "Trials." + module,
            *map(str, arguments)], cwd=HERE, stdout=log, stderr=subprocess.STDOUT)
    if result.returncode:
        raise RuntimeError(f"{module} failed ({result.returncode}); inspect {path}")
    print(module + " completed", flush=True)


phases = {
    "lexical": ("lexical_trial", []), "e5": ("e5_trial", ["--model-dir", model]),
    "hindsight": ("hindsight_trial", []), "needle": ("needle_trial", []), "openviking_vector": ("openviking_trial", []),
    "openviking_api": ("openviking_api_trial", ["--model-dir", model, "--e5-python", runtime]),
    "meilisearch": ("meilisearch_trial", ["--binary", args.meili_binary]), "caddy": ("caddy_trial", ["--binary", args.caddy_binary]),
}
for phase, (module, arguments) in phases.items():
    if args.only is None or phase in args.only:
        trial(module, arguments)
if args.only is not None:
    print("Selected phases completed; full-run durable evidence was not replaced")
    raise SystemExit(0)

engines = ["literal", "sqlite_fts5", "e5_direct", "hindsight", "needle", "openviking_vector", "openviking_api", "meilisearch_lexical", "meilisearch_hybrid"]
reports = {name: json.loads((OUTPUT / (name + ".json")).read_text()) for name in engines}
for name, report in reports.items():
    if report["fixture_sha256"] != fixture_hash():
        raise RuntimeError(f"{name}: stale fixture report; refusing to combine incomparable runs")
    # Text is owned once in fixtures.json; retain result IDs, ranks and scores for review.
    for query in report["queries"]:
        for hit in query["hits"]:
            del hit["text"]


def revision(directory):
    return subprocess.check_output(["git", "-C", str(directory), "rev-parse", "HEAD"], text=True).strip()


artifacts = {}
for filename in ["onnx/model.onnx", "tokenizer.json", "tokenizer_config.json"]:
    path = model / filename
    with path.open("rb") as stream:
        digest = hashlib.file_digest(stream, "sha256").hexdigest()
    artifacts[filename] = {"bytes": path.stat().st_size, "sha256": digest}
platforms = {}
for target in ["android-arm64", "ios-arm64"]:
    url = f"https://huggingface.co/api/models/Cactus-Compute/needle3/tree/{NEEDLE_REVISION}/{target}"
    with urllib.request.urlopen(url, timeout=30) as response:
        platforms[target] = [{"path": item["path"], "bytes": item["size"]} for item in json.load(response)]

environment = {"host": platform.node(), "kernel": platform.release(), "python": platform.python_version(),
    "cpu": next(line.split(":", 1)[1].strip() for line in Path('/proc/cpuinfo').read_text().splitlines() if line.startswith('model name')),
    "packages": {d.metadata["Name"]: d.version for d in importlib.metadata.distributions()},
    "source_revisions": {"openviking": revision(args.sources / "openviking"), "needle": revision(args.sources / "cactus"),
        "hindsight": revision(args.sources / "hindsight")},
    "e5_revision": E5_REVISION, "e5_artifacts": artifacts, "hindsight_api_processes": rss_tree(receipt["pid"]),
    "needle_mobile_artifacts": platforms,
    "caddy_version": subprocess.check_output([str(args.caddy_binary), "version"], text=True).strip()}
save("environment", environment)
extras = {name: json.loads((OUTPUT / (name + ".json")).read_text()) for name in
    ["needle_artifacts", "openviking_persistence", "openviking_api_ingestion", "meilisearch_resources", "caddy"]}
evidence = {"date": "2026-10-25", "fixture_sha256": fixture_hash(), "environment": environment, "engines": reports, **extras}
destination = ROOT / "Project_Manag/Docs/Investigation/Search/local_Evidence_20261025.json"
destination.write_text(json.dumps(evidence, ensure_ascii=False, indent=2) + "\n")
print("Evidence: " + str(destination))
for name, report in reports.items():
    score = report["summary"]["all_positive"]
    print(f"{name}: top1={score['hit_at_1']}/23 top3={score['hit_at_3']}/23 median={report['median_ms']:.2f}ms")
