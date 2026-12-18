"""Fetch the two pinned Bekko artifacts and the Android runtime into a new study directory."""
import argparse
import hashlib
import json
import shutil
import urllib.request
from pathlib import Path
from zipfile import ZipFile

from encoders import PINS, check_files

BEKKO = "https://huggingface.co/hotchpotch/bekko-embedding-v1-a8m/resolve/c721113d59a1d91b447450324f51c4b3332c924a"
ANDROID = "https://repo.maven.apache.org/maven2/com/microsoft/onnxruntime/onnxruntime-android/1.32.0/onnxruntime-android-1.32.0.aar"


def fetch(url, path, digest):
    with urllib.request.urlopen(url, timeout=150) as response, path.open("xb") as stream:
        shutil.copyfileobj(response, stream)
    with path.open("rb") as stream:
        if hashlib.file_digest(stream, "sha256").hexdigest() != digest:
            raise ValueError(f"{path}: download differs from study pin {digest}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for key in ("work", "original", "compact", "pieces"):
        parser.add_argument(key, type=Path)
    args = parser.parse_args()
    work = args.work
    files = {"compact": [args.compact, args.pieces], "bekko": [work/"bekko.onnx", work/"tokenizer.json"],
             "original": [args.original/"onnx/model.onnx", args.original/"tokenizer.json"]}
    check_files("compact", *files["compact"])
    check_files("original", *files["original"])
    (work / "Help").mkdir()
    fetch(BEKKO + "/onnx/model.onnx", files["bekko"][0], PINS["bekko"][0])
    fetch(BEKKO + "/tokenizer.json", files["bekko"][1], PINS["bekko"][1])
    fetch(ANDROID, work/"android.aar", "8e8dbb412ed4939675a157702f0c1e3621b436a645af7f7244536ac20bfad628")
    with ZipFile(work/"android.aar") as archive:
        for name in archive.namelist():
            if name.startswith("headers/") or name == "jni/arm64-v8a/libonnxruntime.so":
                archive.extract(name, work)
    with (work / "inputs.json").open("x") as stream:
        json.dump(files, stream, default=str)


if __name__ == "__main__":
    main()
