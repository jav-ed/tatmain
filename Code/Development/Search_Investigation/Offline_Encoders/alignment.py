"""Local cross-language reference retrieval. Emit counts only, never source text or vectors."""
import argparse
import ctypes
import hashlib
import json
import re
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import numpy as np
from encoders import Encoder, check_files, units, quantized

SOURCES = ("en.sahih", "de.aburida", "ur.jalandhry")


def read_source(root, source):
    relative = f"Translations/Tanzil/{source}.txt"
    path = root / relative
    entry = json.loads((root / "Manifest/assets_manifest.json").read_bytes())["files"][relative]
    raw = path.read_bytes()
    if path.stat().st_mode & 0o222 or hashlib.sha256(raw).hexdigest() != entry["sha256"]:
        raise ValueError(f"{source}: file writable or differs from existing manifest")
    # Same field boundaries as TanzilTextParser. Keep the third field exactly as imported.
    lines = raw.decode("utf-8").split("\n")
    if b"\r" in raw or any(line and not line.startswith("#") for line in lines[6236:]):
        raise ValueError(f"{source}: unexpected line endings or records past 6236")
    if not any(re.fullmatch(r"#\s+ID:\s*" + re.escape(source), line) for line in lines[6236:]):
        raise ValueError(f"{source}: footer does not identify this source")
    rows = {}
    last = (0, 0)
    for i, line in enumerate(lines[:6236]):
        match = re.fullmatch(r"([0-9]+)\|([0-9]+)\|(.+)", line)
        if not match:
            raise ValueError(f"{source}: invalid fields at row {i+1}")
        key = int(match[1]), int(match[2])
        if key not in ((last[0], last[1]+1), (last[0]+1, 1)) or key[0] < 1:
            raise ValueError(f"{source}: reference order at row {i+1}")
        rows[key] = match[3]
        last = key
    if len(rows) != 6236 or last != (114, 6):
        raise ValueError(f"{source}: incomplete reference set")
    return rows


def compare(rows, probes, selected):
    output = {}
    for src in SOURCES:
        for dst in SOURCES:
            if src == dst:
                continue
            scores = probes[src] @ rows[dst].T
            # Repeated wording can produce tied vectors. Report both tie conventions.
            expected = scores[np.arange(len(selected)), selected, None]
            best = (scores > expected).sum(axis=1) + 1
            worst = (scores >= expected).sum(axis=1)
            output[f"{src} to {dst}"] = {
                "tied": int((best != worst).sum()),
                **{f"top{k}": int((worst <= k).sum()) for k in (1, 3, 10)},
                "possible_first": int((best == 1).sum()),
            }
    return output


def compare_graph(library, rows, probes, selected):
    """Keep transient embeddings in RAM and collect reference hits and exact-neighbour agreement."""
    run = ctypes.CDLL(str(library.resolve())).compare_index
    run.argtypes = [ctypes.c_int, ctypes.c_int] + [ctypes.c_void_p]*4
    run.restype = ctypes.c_int
    counts = {}
    labels = ["top1", "top3", "top10", "same_first", "overlap3", "overlap10"]
    for dst, matrix in rows.items():
        sources = [src for src in SOURCES if src != dst]
        queries = np.ascontiguousarray(np.vstack([probes[src] for src in sources]), dtype=np.float32)
        expected = np.tile(selected, 2).astype(np.int32)
        result = np.zeros((2, 4, 6), dtype=np.int32)
        if matrix.shape != (6236, 384) or queries.shape != (1000, 384) or matrix.dtype != np.float32 or not matrix.flags.c_contiguous:
            raise ValueError(f"{dst}: native graph expects complete contiguous float32 inputs")
        status = run(len(matrix), len(queries), matrix.ctypes.data, queries.ctypes.data,
                     expected.ctypes.data, result.ctypes.data)
        if status:
            raise RuntimeError(f"Native EdgeVDB failed for {dst}")
        for src, values in zip(sources, result, strict=True):
            counts[f"{src} to {dst}"] = {str(ef): dict(zip(labels, row.tolist(), strict=True))
                                         for ef, row in zip((0, 64, 128, 256), values, strict=True)}
    return counts


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("assets", type=Path)
    parser.add_argument("inputs", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("library", type=Path)
    args = parser.parse_args()
    sources = {key: read_source(args.assets, key) for key in SOURCES}
    keys = list(sources[SOURCES[0]])
    if any(list(src) != keys for src in sources.values()):
        raise ValueError("Reference order differs across languages")
    models = {}
    excluded = set()
    limits = {}
    for name, files in json.loads(args.inputs.read_bytes()).items():
        check_files(name, *files)
        model = Encoder(name, *files)
        models[name] = model
        limits[name] = {}
        for src, rows in sources.items():
            lengths = [max(len(model.ids(text, q)) for q in (True, False)) for text in rows.values()]
            over = {i for i, length in enumerate(lengths) if length > model.limit}
            limits[name][src] = {"too_long": len(over), "longest": max(lengths)}
            excluded.update(over)
    eligible = [key for i, key in enumerate(keys) if i not in excluded]
    selected = np.random.default_rng(20261213).choice(len(eligible), size=500, replace=False)
    print("Eligible", len(eligible), limits, flush=True)
    output = {"eligible": len(eligible), "lengths": limits, "sample": 500, "seed": 20261213, "rankings": {}}
    output["graphs"] = {}
    for name, model in models.items():
        rows, probes = {}, {}
        # One unpadded sequence per call keeps dynamic quantization independent of batch composition.
        with ThreadPoolExecutor(max_workers=8) as pool:
            for src, texts in sources.items():
                print(name, src, flush=True)
                rows[src] = np.stack(list(pool.map(model.vector, (model.ids(texts[k], False) for k in eligible))))
                probes[src] = rows[src][selected] if name == "bekko" else np.stack(list(pool.map(
                    model.vector, (model.ids(texts[eligible[i]], True) for i in selected))))
        for width in ([384, 128] if name == "bekko" else [384]):
            matrix = {key: units(x[:, :width]) for key, x in rows.items()}
            query = {key: units(x[:, :width]) for key, x in probes.items()}
            for storage in ("float", "int8"):
                index = matrix if storage == "float" else {k: quantized(x) for k, x in matrix.items()}
                output["rankings"][f"{name}_{width}_{storage}"] = compare(index, query, selected)
        print(name, "reference graph", flush=True)
        output["graphs"][name] = compare_graph(args.library, rows, probes, selected)
        print(name, "complete", flush=True)
    for key in SOURCES:
        read_source(args.assets, key)
    with args.output.open("x") as stream:
        json.dump(output, stream, indent=2, allow_nan=False)


if __name__ == "__main__":
    main()
