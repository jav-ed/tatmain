"""Shared paths and immutable measurement inputs; reuse the existing build/device boundary."""
from pathlib import Path
import sys

HERE = Path(__file__).resolve().parents[1]
sys.path.append(str(HERE.parent / "Tools"))
from context import ROOT, REPO, SDK, ADB, BASE, read, write, run, sha, verify_base, compilation_guard, wait_for_idle  # noqa: E402
from compression import OPT  # noqa: E402

OUT = ROOT / "Codecs"
KINDS = ("baseline", "xz", "brotli", "zstd")
PREFIX = "com.example.quran.codecprobe"


def inputs():
    verify_base(BASE)
    rows = []
    for row in read(OPT / "sizes.json")["files"]:
        original = OPT / "Stripped" / row["name"]
        if sha(original) != row["stripped_sha256"]:
            raise RuntimeError("Measured stripped input changed")
        for kind, suffix in (("xz", ".xz"), ("brotli", ".br"), ("zstd", ".zst")):
            path = OPT / "Codecs" / kind / (row["name"] + suffix)
            if sha(path) != row["codecs"][kind]["sha256"]:
                raise RuntimeError("Measured compressed input changed")
            rows.append({"codec": kind, "name": path.name, "encoded_bytes": path.stat().st_size, "encoded_sha256": sha(path),
                         "decoded_bytes": row["stripped_bytes"], "decoded_sha256": row["stripped_sha256"]})
    return rows
