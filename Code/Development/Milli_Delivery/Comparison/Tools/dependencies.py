"""Pin published Android Zstd and source-built Java Brotli; retain upstream licence/provenance."""
import urllib.request
import zipfile

from common import OUT, REPO, run, sha, write, compilation_guard
from compressed import decoder

BROTLI = "028fb5a23661f123017c060daa546b55cf4bde29"
ZSTD_URL = "https://repo.maven.apache.org/maven2/com/github/luben/zstd-jni/1.5.7-24/zstd-jni-1.5.7-24.aar"
ZSTD_SHA = "5214d7d034d3a6388c60d0233db75665d59110f7e463811c521c15f377253263"
ANNOTATIONS_URL = "https://repo.maven.apache.org/maven2/org/jetbrains/annotations/24.1.0/annotations-24.1.0.jar"
ANNOTATIONS_SHA = "27a770dc7ce50500918bb8c3c0660c98290630ec796b5e3cf6b90f403b3033c6"


def prepare():
    folder = OUT / "Deps"; folder.mkdir(parents=True, exist_ok=True)
    reference = REPO / "Repos/brotli"
    if run(["git", "-C", reference, "rev-parse", "HEAD"]).stdout.strip() != BROTLI or run(["git", "-C", reference, "status", "--porcelain"]).stdout:
        raise RuntimeError("Brotli source must be clean and pinned to the recorded v1.2.0 revision")
    sources = [path for path in sorted((reference / "java/org/brotli/dec").glob("*.java")) if "Test" not in path.name]
    classes = folder / "brotli-classes"; classes.mkdir(exist_ok=True)
    with compilation_guard():
        run(["javac", "--release", "8", "-d", classes, *sources], log=folder / "brotli-javac.log", timeout=120)
        jar = folder / "brotli.jar"
        run(["jar", "--create", "--file", jar, "--date", "2026-10-27T00:00:00Z", "-C", classes, "."], timeout=30)
    aar = folder / "zstd.aar"
    if not aar.exists():
        with urllib.request.urlopen(ZSTD_URL, timeout=30) as response:
            raw = response.read(12000001)
        if len(raw) > 12000000:
            raise RuntimeError("Zstd AAR exceeds dependency limit")
        aar.write_bytes(raw)
    if sha(aar) != ZSTD_SHA:
        raise RuntimeError("Zstd AAR differs from the pinned published artifact")
    # Declared provided dependency: resolve it as a compiler library, never suppress missing-class errors.
    annotations = folder / "annotations.jar"
    if not annotations.exists():
        with urllib.request.urlopen(ANNOTATIONS_URL, timeout=30) as response:
            raw = response.read(1000001)
        if len(raw) > 1000000: raise RuntimeError("Provided annotations exceed dependency limit")
        annotations.write_bytes(raw)
    if sha(annotations) != ANNOTATIONS_SHA:
        raise RuntimeError("Provided annotations differ from the pinned artifact")
    with zipfile.ZipFile(aar) as archive:
        (folder / "zstd-classes.jar").write_bytes(archive.read("classes.jar"))
        native = {}
        for name in archive.namelist():
            if name.startswith("jni/") and name.endswith(".so"):
                target = folder / name; target.parent.mkdir(parents=True, exist_ok=True)
                target.write_bytes(archive.read(name))
                native[name.split("/")[1]] = {"file": name, "bytes": target.stat().st_size, "sha256": sha(target)}
    xz, record = decoder()
    result = {"baseline": {"jars": [], "license": "project host only"},
              "xz": {"jars": [str(xz)], **record},
              "brotli": {"jars": [str(jar)], "revision": BROTLI, "tag": "v1.2.0", "license": "MIT", "jar_bytes": jar.stat().st_size,
                         "jar_sha256": sha(jar), "source_sha256": {str(path.relative_to(REPO)): sha(path) for path in sources}},
              "zstd": {"jars": [str(folder / "zstd-classes.jar")], "coordinate": "com.github.luben:zstd-jni:1.5.7-24@aar",
                       "url": ZSTD_URL, "aar_sha256": ZSTD_SHA, "license": "BSD-2-Clause bindings; BSD-3-Clause Zstd", "native": native,
                       "provided_jars": [str(annotations)], "provided_annotations_sha256": ANNOTATIONS_SHA}}
    write(OUT / "dependencies.json", result)
    return result
