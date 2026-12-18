"""Encode the synthetic search fixture with Answer Lookup's checked artifacts."""

import argparse
import hashlib
import importlib
import json
import resource
import statistics
import sys
import time
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from common import fixture_hash, fixtures, load_vectors  # noqa: E402


def encode_fixture(builder: Path, study: Path, bundle: Path, mode: str, backbone_output: Path | None) -> dict:
    # Import the sibling's pinned loader and its exact pooling and normalization path.
    sys.path.insert(0, str(builder))
    backbone = importlib.import_module("backbone")
    original = importlib.import_module("encoder")

    class PassageEncoder(original.Encoder):
        prefix = "query: "

        def ids(self, text: str) -> list[int]:
            if self.prefix == "query: ":
                return super().ids(text)
            if not text.strip():
                raise ValueError("Synthetic passage cannot be blank")
            pieces = self.pieces.encode(self.prefix + text.strip(), out_type=int)[: original.MAX_LENGTH - 2]
            return [original.BOS, *[original.UNK if piece == 0 else piece + 1 for piece in pieces], original.EOS]

    started = time.perf_counter()
    if mode == "compact":
        onnx = importlib.import_module("onnx")
        model, pieces = study / "onnx/model.onnx", study / "sentencepiece.model"
        backbone.check_inputs(model, pieces)
        raw_model = backbone.strip_head(onnx.load(model)).SerializeToString()
        if backbone_output is not None:
            with backbone_output.open("xb") as stream:
                stream.write(raw_model)
        encoder = PassageEncoder(raw_model, str(pieces))
        dimension = 384
        encoder.prefix = "passage: "
        artifact_hash = hashlib.sha256(raw_model).hexdigest()
        model_bytes = len(raw_model)
    else:
        manifest = json.loads((bundle / "bundle.json").read_text())
        model, pieces = bundle / "model.onnx", bundle / "sentencepiece.model"
        for artifact in (model, pieces):
            with artifact.open("rb") as stream:
                actual = hashlib.file_digest(stream, "sha256").hexdigest()
            if actual != manifest["sha256"][artifact.name]:
                raise ValueError(f"Answer Lookup artifact differs from its bundle manifest: {artifact}")
        encoder = PassageEncoder(str(model), str(pieces))
        dimension = manifest["dimensions"]
        artifact_hash = manifest["sha256"]["model.onnx"]
        model_bytes = model.stat().st_size
    load_ms = (time.perf_counter() - started) * 1000
    docs, model_queries = fixtures()
    doc_vectors = {d["id"]: encoder.unit(d["text"]) for d in docs}
    encoder.prefix = "query: "
    query_vectors, latencies = {}, []
    for query in model_queries:
        started = time.perf_counter()
        query_vectors[query["id"]] = encoder.unit(query["text"])
        latencies.append((time.perf_counter() - started) * 1000)
    for vector in [*doc_vectors.values(), *query_vectors.values()]:
        if vector.shape != (dimension,) or not np.isclose(np.linalg.norm(vector), 1, atol=1e-5):
            raise ValueError(f"{mode} produced an invalid unit vector for {dimension} dimensions")
    with model.open("rb") as stream:
        model_hash = hashlib.file_digest(stream, "sha256").hexdigest()
    with pieces.open("rb") as stream:
        pieces_hash = hashlib.file_digest(stream, "sha256").hexdigest()
    return {
        "fixture_sha256": fixture_hash(), "dimensions": dimension, "model_sha256": artifact_hash,
        "source_model_sha256": model_hash,
        "tokenizer_sha256": pieces_hash, "model_bytes": model_bytes, "tokenizer_bytes": pieces.stat().st_size,
        "load_ms": load_ms, "median_query_ms": statistics.median(latencies),
        "process_high_water_mib": resource.getrusage(resource.RUSAGE_SELF).ru_maxrss / 1024,
        "documents": {key: value.tolist() for key, value in doc_vectors.items()},
        "queries": {key: value.tolist() for key, value in query_vectors.items()},
    }


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--answer-repo", type=Path, required=True)
    parser.add_argument("--mode", choices=("compact", "fitted", "original"), required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--save-backbone", type=Path, help="Save the verified stripped model for a fresh runtime probe")
    args = parser.parse_args()
    if args.save_backbone and args.mode != "compact":
        raise ValueError("--save-backbone requires --mode compact")
    if args.mode == "original":
        result = load_vectors()
        result["dimensions"] = result["dimension"]
    else:
        result = encode_fixture(
            args.answer_repo / "Code/Build_Bundle",
            args.answer_repo / "Cache/Study/shallow11e",
            args.answer_repo / "Cache/Bundle/site_20261126_b", args.mode, args.save_backbone,
        )
    args.output.parent.mkdir(parents=True, exist_ok=True)
    with args.output.open("x", encoding="utf-8") as stream:
        json.dump(result, stream, allow_nan=False)
    print(f"{args.mode}: {result['dimensions']} dimensions, saved to {args.output}", flush=True)


if __name__ == "__main__":
    main()
