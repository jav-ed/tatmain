"""Sign the shared Rust compressor's verified Brotli output without replacing the earlier XZ proof."""
from pathlib import Path
import shutil

from context import ROOT, REPO, BASE, read, write, run, sha, verify_base
from compression import OPT, verify_decoded

OUT = ROOT / "Brotli"
REFERENCE = "028fb5a23661f123017c060daa546b55cf4bde29"
REJECTIONS = {"bad-signature": "SIGNATURE", "bad-compressed-hash": "PAYLOAD_HASH",
              "bad-decoded-size": "DECODE_LIMIT", "bad-encoding": "ENCODING_ALLOWLIST"}
ARM_REJECTIONS = {**REJECTIONS, "bad-abi": "ABI"}


def decoder():
    record = read(OPT.parent / "Codecs/dependencies.json")["brotli"]
    reference = REPO / "Repos/brotli"
    if record["revision"] != REFERENCE or run(["git", "-C", reference, "rev-parse", "HEAD"]).stdout.strip() != REFERENCE:
        raise RuntimeError("Brotli decoder requires the comparison's pinned v1.2.0 source")
    if run(["git", "-C", reference, "status", "--porcelain"]).stdout.strip():
        raise RuntimeError("Brotli decoder reference is dirty")
    if any(sha(REPO / name) != digest for name, digest in record["source_sha256"].items()):
        raise RuntimeError("Brotli decoder source differs from the compared input")
    jar = Path(record["jars"][0])
    if sha(jar) != record["jar_sha256"]:
        raise RuntimeError("Brotli decoder JAR differs from the compared build")
    return jar, record


def prepare_brotli(output=OUT, sizes_path=OPT / "sizes.json"):
    verify_base(BASE)
    decoder()
    installed = read(REPO / "Project_Manag/Docs/Investigation/Rust_Delivery/Codecs/shared_Compressor_2026-10-27.json")["installed"]
    executable = shutil.which("compressor")
    if not executable or sha(executable) != installed["sha256"]:
        raise RuntimeError("Installed compressor differs from the reviewed native-input/report binary")
    stage = output / "Stage"
    if stage.exists():
        raise RuntimeError("Brotli staging already exists; use apk --format brotli to rebuild only the host")
    stage.mkdir(parents=True)
    sizes = read(sizes_path)
    if sizes["abi"] not in ("x86_64", "arm64-v8a"):
        raise RuntimeError("Brotli pack requires a supported Android ABI")
    for row in sizes["files"]:
        source = sizes_path.parent / "Stripped" / row["name"]
        if sha(source) != row["stripped_sha256"]:
            raise RuntimeError("Stripped source differs from the codec comparison")
        shutil.copyfile(source, stage / row["name"])
    report = output / "producer-report.json"
    run([executable, "--dir", stage, "--include-extension", "so,jsonl", "--no-gzip", "--no-zstd", "--threads", "1", "--no-color",
         "--cache-dir", ROOT / "Codecs/Producer/Cache", "--report", report], log=output / "producer.log", timeout=300)
    inventory = read(report)
    rows = {row["input"]["path"]: row for row in inventory["files"]}
    if not inventory["complete"] or set(rows) != {row["name"] for row in sizes["files"]}:
        raise RuntimeError("Shared producer inventory does not contain exactly the three reviewed inputs")
    folder = output / "Serve/good"; folder.mkdir(parents=True)
    entries = []
    for row in sizes["files"]:
        result = rows[row["name"]]
        if len(result["outputs"]) != 1 or result["input"]["sha256"] != row["stripped_sha256"]:
            raise RuntimeError("Shared producer input/codec inventory changed")
        encoded = stage / (row["name"] + ".br")
        item = result["outputs"][0]
        if item["codec"] != "brotli" or item["path"] != encoded.name or sha(encoded) != item["sha256"] or encoded.stat().st_size != item["bytes"]:
            raise RuntimeError("Shared producer output differs from independent inventory checks")
        verify_decoded(encoded, "brotli", stage / row["name"])
        name = ("libcxx_shared.so" if row["name"] == "libc++_shared.so" else row["name"]) + ".br"
        shutil.copyfile(encoded, folder / name)
        entries.append({"name": row["name"], "bytes": row["stripped_bytes"], "sha256": row["stripped_sha256"],
                        "download": {"name": name, "encoding": "brotli", "bytes": item["bytes"], "sha256": item["sha256"]}})
    public = ROOT / "pack-public.der"
    if sha(public) != read(ROOT / "pack-build.json")["public_key_sha256"]:
        raise RuntimeError("Development trust key changed")
    manifest = {"protocol": 3, "version": 1, "abi": sizes["abi"], "min_api": 24,
                "engine_revision": "731937cf5231e3e9ebbb858b94f65f9469b0f494", "corpus_sha256": entries[-1]["sha256"], "files": entries}
    write(folder / "manifest.json", manifest)
    sign(folder)
    for kind in REJECTIONS:
        target = folder.parent / kind; target.mkdir()
        variant = read(folder / "manifest.json")
        first = entries[0]["download"]["name"]
        shutil.copyfile(folder / first, target / first)
        if kind == "bad-decoded-size": variant["files"][0]["bytes"] = 1024
        if kind == "bad-encoding": variant["files"][0]["download"]["encoding"] = "zstd"
        write(target / "manifest.json", variant); sign(target)
        if kind in ("bad-signature", "bad-compressed-hash"):
            damaged = target / ("manifest.sig" if kind == "bad-signature" else first)
            with damaged.open("r+b") as stream:
                stream.seek(-1, 2); value = stream.read(1); stream.seek(-1, 2); stream.write(bytes([value[0] ^ 1]))
    shutil.copyfile(public, output / "pack-public.der")
    write(output / "pack-build.json", {"protocol": 3, "transport": "brotli", "abi": sizes["abi"], "public_key_sha256": sha(public), "rejections": REJECTIONS,
          "manifest_sha256": sha(folder / "manifest.json"), "files": entries, "payload_bytes": sum(row["download"]["bytes"] for row in entries),
          "decoded_bytes": sum(row["bytes"] for row in entries), "metadata_bytes": (folder / "manifest.json").stat().st_size + (folder / "manifest.sig").stat().st_size,
          "producer": {"binary_sha256": sha(executable), "source_revision": installed["source_revision"], "report_sha256": sha(report), "inventory": inventory},
          "development_key_only": True})
    print("Shared Rust producer prepared signed protocol-3 Brotli pack and four rejection candidates", flush=True)


def sign(folder):
    run(["openssl", "dgst", "-sha256", "-sign", ROOT / "Private/pack-signing.pem", "-out", folder / "manifest.sig", folder / "manifest.json"])
