"""Measure stripped copies and lossless codecs without changing the original artifacts or corpus."""
import gzip
import hashlib
import lzma
from pathlib import Path
import shutil
import subprocess
import time

from context import ROOT, BASE, SDK, NDK_VERSION, REPO, HERE, read, write, run, sha, verify_base

OPT = ROOT / "Compressed"


def elf_identity(readelf, path):
    dynamic = run([readelf, "--dynamic", "--wide", path]).stdout
    symbols = run([readelf, "--dyn-symbols", "--wide", path]).stdout
    return {"dependencies": [line.split("]")[0].split("[")[-1] for line in dynamic.splitlines() if "(NEEDED)" in line or "(SONAME)" in line],
            "jni_exports": sorted(line.split()[-1] for line in symbols.splitlines() if " JNI_OnLoad" in line or " Java_" in line)}


def verify_decoded(path, codec, expected):
    decoder = None
    if codec == "gzip":
        stream = gzip.open(path, "rb")
    elif codec == "xz":
        stream = lzma.open(path, "rb")
    else:
        command = ["brotli", "-d", "-c", str(path)] if codec == "brotli" else ["zstd", "-d", "-c", "--quiet", str(path)]
        decoder = subprocess.Popen(command, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
        stream = decoder.stdout
    digest, size = hashlib.sha256(), 0
    with stream:
        while block := stream.read(65536):
            digest.update(block); size += len(block)
            if size > expected.stat().st_size:
                raise RuntimeError("Compressed payload exceeded its declared decoded bound")
    if decoder is not None and decoder.wait(timeout=30) != 0:
        raise RuntimeError(f"{codec} round-trip decoder failed")
    if size != expected.stat().st_size or digest.hexdigest() != sha(expected):
        raise RuntimeError(f"Lossless round trip failed: {codec}/{expected.name}")


def measure():
    verify_base(BASE)
    native = ROOT / "x86_64-linux-android/libtatmain_milli_delivery.so"
    build = read(ROOT / "build-x86_64-linux-android.json")
    if sha(native) != build["library_sha256"]:
        raise RuntimeError("Native adapter differs from its previous build record")
    tools = Path(SDK) / f"ndk/{NDK_VERSION}/toolchains/llvm/prebuilt/linux-x86_64"
    strip, readelf = tools / "bin/llvm-strip", tools / "bin/llvm-readelf"
    cxx = tools / "sysroot/usr/lib/x86_64-linux-android/libc++_shared.so"
    sources = [cxx, native, BASE / "documents.jsonl"]
    stripped = OPT / "Stripped"; stripped.mkdir(parents=True, exist_ok=True)
    rows = []
    for source in sources:
        before = sha(source)
        target = stripped / source.name
        shutil.copyfile(source, target)
        identity = None
        if target.suffix == ".so":
            identity = elf_identity(readelf, source)
            run([strip, "--strip-unneeded", target])
            if elf_identity(readelf, target) != identity:
                raise RuntimeError(f"Stripping changed needed libraries, SONAME or JNI exports: {source.name}")
        row = {"name": source.name, "original_bytes": source.stat().st_size, "original_sha256": before,
               "stripped_bytes": target.stat().st_size, "stripped_sha256": sha(target), "elf_identity": identity, "codecs": {}}
        for codec in ("gzip", "zstd", "xz", "brotli"):
            suffix = {"gzip": ".gz", "zstd": ".zst", "xz": ".xz", "brotli": ".br"}[codec]
            destination = OPT / "Codecs" / codec / (source.name + suffix)
            destination.parent.mkdir(parents=True, exist_ok=True)
            started = time.monotonic()
            if codec == "gzip":
                with target.open("rb") as input, destination.open("wb") as output:
                    with gzip.GzipFile(filename="", mode="wb", compresslevel=9, fileobj=output, mtime=0) as compressed:
                        shutil.copyfileobj(input, compressed, 65536)
            elif codec == "xz":
                with target.open("rb") as input, lzma.open(destination, "wb", preset=6) as output:
                    shutil.copyfileobj(input, output, 65536)
            elif codec == "zstd":
                run(["zstd", "-19", "-T1", "--no-progress", "--quiet", "-f", "-o", destination, target], timeout=180)
            else:
                run(["brotli", "-q", "11", "-w", "22", "-n", "-f", "-o", destination, target], timeout=240)
            elapsed = time.monotonic() - started
            verify_decoded(destination, codec, target)
            row["codecs"][codec] = {"bytes": destination.stat().st_size, "sha256": sha(destination), "encode_seconds": elapsed, "round_trip": True}
        if sha(source) != before:
            raise RuntimeError("Original artifact changed during the copy-only size experiment")
        rows.append(row)
    result = {"date": "2026-10-27", "abi": "x86_64", "strip_version": run([strip, "--version"]).stdout.splitlines()[0],
              "zstd_version": run(["zstd", "--version"]).stdout.strip(), "brotli_version": run(["brotli", "--version"]).stdout.strip(),
              "gzip_level": 9, "zstd_level": 19, "xz_preset": 6, "brotli_level": 11, "brotli_lgwin": 22,
              "files": rows, "totals": {"original": sum(row["original_bytes"] for row in rows), "stripped": sum(row["stripped_bytes"] for row in rows),
              **{codec: sum(row["codecs"][codec]["bytes"] for row in rows) for codec in ("gzip", "zstd", "xz", "brotli")}},
              "tool_sha256": {str(path.relative_to(REPO)): sha(path) for path in [HERE / "Tools/compression.py"]}}
    write(OPT / "sizes.json", result)
    print(result["totals"], flush=True)
    return result
