"""Build a separately signed XZ transport from verified stripped copies; pin the Java decoder."""
import shutil
import urllib.request
import zipfile

from context import ROOT, HERE, REPO, read, write, run, sha
from compression import OPT

XZ_URL = "https://repo.maven.apache.org/maven2/org/tukaani/xz/1.12/xz-1.12.jar"
XZ_SHA256 = "3e158a87bd73d8afb4b6e8239c013b7d049c48563f45860ce99cd2e448cf4a6b"


def decoder():
    folder = OPT / "Deps"; folder.mkdir(parents=True, exist_ok=True)
    original = folder / "xz-1.12.jar"
    if not original.exists():
        with urllib.request.urlopen(XZ_URL, timeout=30) as response:
            raw = response.read(1000001)
        if len(raw) > 1000000:
            raise RuntimeError("XZ dependency exceeds its bounded download")
        original.write_bytes(raw)
    if sha(original) != XZ_SHA256:
        raise RuntimeError("XZ for Java differs from its pinned 1.12 artifact")
    android = folder / "xz-android.jar"
    # Android uses the documented Java 8 baseline, not the multi-release Java 9 optimizations.
    with zipfile.ZipFile(original) as source, zipfile.ZipFile(android, "w", compression=zipfile.ZIP_DEFLATED) as output:
        for name in source.namelist():
            if not name.startswith("META-INF/versions/") and not name.endswith("module-info.class"):
                output.writestr(source.getinfo(name), source.read(name))
    record = {"coordinate": "org.tukaani:xz:1.12", "url": XZ_URL, "original_sha256": XZ_SHA256,
              "original_bytes": original.stat().st_size, "android_sha256": sha(android), "android_bytes": android.stat().st_size,
              "license": "0BSD", "decoder_memory_limit_kib": 65536}
    write(folder / "decoder.json", record)
    return android, record


def prepare_compressed():
    sizes = read(OPT / "sizes.json")
    if sizes["tool_sha256"] != {str((HERE / "Tools/compression.py").relative_to(REPO)): sha(HERE / "Tools/compression.py")}:
        raise RuntimeError("Compression tool changed; measure again before packaging")
    public = ROOT / "pack-public.der"
    if sha(public) != read(ROOT / "pack-build.json")["public_key_sha256"]:
        raise RuntimeError("Original pack trust key changed")
    folder = OPT / "Serve/good"; folder.mkdir(parents=True, exist_ok=True)
    entries = []
    for row in sizes["files"]:
        payload = OPT / "Stripped" / row["name"]
        encoded = OPT / "Codecs/xz" / (row["name"] + ".xz")
        if sha(payload) != row["stripped_sha256"] or sha(encoded) != row["codecs"]["xz"]["sha256"]:
            raise RuntimeError(f"Measured compressed artifact changed: {row['name']}")
        # Caddy's existing immutable-object route permits letters, digits, dots, dashes and underscores.
        network_name = ("libcxx_shared.so" if row["name"] == "libc++_shared.so" else row["name"]) + ".xz"
        shutil.copyfile(encoded, folder / network_name)
        entries.append({"name": row["name"], "bytes": row["stripped_bytes"], "sha256": row["stripped_sha256"],
                        "download": {"name": network_name, "encoding": "xz", "bytes": encoded.stat().st_size, "sha256": sha(encoded)}})
    write(folder / "manifest.json", {"protocol": 2, "version": 1, "abi": "x86_64", "min_api": 24,
          "engine_revision": "731937cf5231e3e9ebbb858b94f65f9469b0f494", "corpus_sha256": entries[-1]["sha256"], "files": entries})
    run(["openssl", "dgst", "-sha256", "-sign", ROOT / "Private/pack-signing.pem", "-out", folder / "manifest.sig", folder / "manifest.json"])
    for variant in ("bad-compressed-hash", "bad-decoded-size"):
        target = folder.parent / variant; target.mkdir(exist_ok=True)
        manifest = read(folder / "manifest.json")
        first = manifest["files"][0]["download"]["name"]
        shutil.copyfile(folder / first, target / first)
        if variant == "bad-compressed-hash":
            with (target / first).open("r+b") as stream:
                stream.seek(-1, 2); value = stream.read(1); stream.seek(-1, 2); stream.write(bytes([value[0] ^ 1]))
        else:
            manifest["files"][0]["bytes"] = 1024
        write(target / "manifest.json", manifest)
        run(["openssl", "dgst", "-sha256", "-sign", ROOT / "Private/pack-signing.pem", "-out", target / "manifest.sig", target / "manifest.json"])
    shutil.copyfile(public, OPT / "pack-public.der")
    _, dependency = decoder()
    write(OPT / "pack-build.json", {"protocol": 2, "transport": "xz", "public_key_sha256": sha(public),
          "manifest_sha256": sha(folder / "manifest.json"), "files": entries,
          "payload_bytes": sum(row["download"]["bytes"] for row in entries), "decoded_bytes": sum(row["bytes"] for row in entries),
          "metadata_bytes": (folder / "manifest.json").stat().st_size + (folder / "manifest.sig").stat().st_size,
          "decoder": dependency, "development_key_only": True})
    print("Prepared independently signed stripped/XZ pack; old raw pack and its evidence retained")
