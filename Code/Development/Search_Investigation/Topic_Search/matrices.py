"""Desktop research only. Read unchanged translations and retain temporary vectors in private tmpfs."""
import argparse
import concurrent.futures
import json
import sys
import time
from pathlib import Path

import numpy as np

ROOT = Path(__file__).resolve().parents[1]
sys.path[:0] = [str(ROOT), str(ROOT / "Offline_Encoders")]
from Offline_Encoders.alignment import SOURCES, read_source
from Offline_Encoders.encoders import Encoder, check_files


def load_model(work):
    files = work / "bekko.onnx", work / "tokenizer.json"
    check_files("bekko", *files)
    return Encoder("bekko", *files)


def encode(model, texts):
    def one(text):
        return model.vector(model.ids(text, False))
    with concurrent.futures.ThreadPoolExecutor(max_workers=6) as pool:
        return np.stack(list(pool.map(one, texts)))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("assets", type=Path)
    parser.add_argument("work", type=Path)
    parser.add_argument("ram", type=Path)
    args = parser.parse_args()
    folder = args.ram.resolve()
    if folder.parent != Path("/dev/shm") or folder.stat().st_mode & 0o077 or any(folder.iterdir()):
        raise ValueError("Expected new private directory directly under /dev/shm")
    model = load_model(args.work)
    durations = {}
    for src in SOURCES:
        rows = read_source(args.assets, src)
        started = time.monotonic()
        vectors = encode(model, rows.values())
        if vectors.shape != (6236, 384) or vectors.dtype != np.float32:
            raise ValueError(f"{src}: expected complete 6236 by 384 float32 matrix")
        read_source(args.assets, src)
        with (folder / f"{src}.npy").open("xb") as stream:
            np.save(stream, vectors, allow_pickle=False)
        durations[src] = time.monotonic() - started
        print(src, vectors.shape, durations[src], flush=True)
    (args.work / "timing.json").write_text(json.dumps(durations))


if __name__ == "__main__":
    main()
