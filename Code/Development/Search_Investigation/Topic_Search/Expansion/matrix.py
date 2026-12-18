"""Reproduce the English E5 matrix in private tmpfs, using only the verified translation."""
import argparse
import importlib
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from Direct.english import encoder, read_source, vectors


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for key in ("work","ram","assets"):
        parser.add_argument(key, type=Path)
    args = parser.parse_args()
    folder = args.ram.resolve()
    if folder.parent != Path("/dev/shm") or folder.stat().st_mode & 0o077:
        raise ValueError(f"{folder} must be a private directory in /dev/shm")
    torch = importlib.import_module("torch")
    torch.set_num_threads(3)
    model = encoder(args.work,"intfloat",torch)
    source = read_source(args.assets,"en.sahih")
    matrix = vectors(model,source.values(),"passage: ",torch)
    if matrix.shape != (6236,384):
        raise ValueError(f"Incomplete English E5 matrix {matrix.shape}")
    read_source(args.assets,"en.sahih")
    with (folder/"english.npy").open("xb") as stream:
        np.save(stream,matrix,allow_pickle=False)
    print("Prepared all 6236 references in memory",flush=True)


if __name__ == "__main__":
    main()
