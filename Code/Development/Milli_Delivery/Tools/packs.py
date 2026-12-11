"""Build a signed local-only pack; the development private key never leaves ignored Scratch."""
import os
import shutil

from context import ROOT, HERE, BASE, SDK, NDK_VERSION, read, write, run, sha, verify_base


def prepare_pack():
    verify_base(BASE)
    native = read(ROOT / "build-x86_64-linux-android.json")
    library = ROOT / "x86_64-linux-android/libtatmain_milli_delivery.so"
    if sha(library) != native["library_sha256"] or native["source_sha256"] != {
        str(path.relative_to(HERE.parents[2])): sha(path) for path in sorted((HERE / "Native/src").glob("*.rs"))
    }:
        raise RuntimeError("Delivery native artifact/source changed; rebuild the adapter")
    private = ROOT / "Private"
    private.mkdir(mode=0o700, exist_ok=True)
    os.chmod(private, 0o700)
    key = private / "pack-signing.pem"
    if not key.exists():
        run(["openssl", "genpkey", "-algorithm", "EC", "-pkeyopt", "ec_paramgen_curve:P-256", "-out", key])
        os.chmod(key, 0o600)
    run(["openssl", "pkey", "-in", key, "-pubout", "-outform", "DER", "-out", ROOT / "pack-public.der"])
    cxx = SDK + f"/ndk/{NDK_VERSION}/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/x86_64-linux-android/libc++_shared.so"
    pack = ROOT / "Serve/good"
    pack.mkdir(parents=True, exist_ok=True)
    files = []
    for source in (cxx, library, BASE / "documents.jsonl"):
        destination = pack / os.path.basename(source)
        shutil.copyfile(source, destination)
        files.append({"name": destination.name, "bytes": destination.stat().st_size, "sha256": sha(destination)})
    write(pack / "manifest.json", {"protocol": 1, "version": 1, "abi": "x86_64", "min_api": 24,
          "engine_revision": "731937cf5231e3e9ebbb858b94f65f9469b0f494", "corpus_sha256": read(BASE / "metadata.json")["data_sha256"], "files": files})
    run(["openssl", "dgst", "-sha256", "-sign", key, "-out", pack / "manifest.sig", pack / "manifest.json"])
    for variant in ("bad-signature", "bad-payload"):
        folder = pack.parent / variant
        if folder.exists():
            shutil.rmtree(folder)
        shutil.copytree(pack, folder)
        damaged = folder / ("manifest.sig" if variant == "bad-signature" else library.name)
        with damaged.open("r+b") as stream:
            stream.seek(-1, 2); value = stream.read(1); stream.seek(-1, 2); stream.write(bytes([value[0] ^ 1]))
    write(ROOT / "pack-build.json", {"public_key_sha256": sha(ROOT / "pack-public.der"), "manifest_sha256": sha(pack / "manifest.json"),
          "files": files, "payload_bytes": sum(item["bytes"] for item in files), "development_key_only": True})
    print("Prepared signed native/data pack and two corrupt variants; no published source text changed")
