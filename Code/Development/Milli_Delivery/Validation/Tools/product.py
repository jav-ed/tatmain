"""Build an isolated app revision and preserve its exact APK/signature/alignment evidence."""
import os
from pathlib import Path
import re
import shutil
import sys
import zipfile
from urllib.parse import urlsplit

from state import REPO, PRODUCT, BUILD_TOOLS, read, write, run, sha
from elf import inspect
from Build.bounded_gradle import run_gradle

INPUTS = ["androidApp", "shared", "buildSrc", "gradle", "gradlew", "gradle.properties", "settings.gradle.kts", "build.gradle.kts", "Code/Development/Assets"]


# The records, selections and catalogues that the build imports are tracked in the Quran_Resources repo beside this one.
ASSETS = REPO.parent / "02_Quran_Resources"
ASSET_INPUTS = ["Manifest", "Code"]


def sources():
    dirty = run(["git", "-C", REPO, "diff", "HEAD", "--", *INPUTS]).stdout + run(["git", "-C", ASSETS, "diff", "HEAD", "--", *ASSET_INPUTS]).stdout
    if dirty:
        raise RuntimeError("Product source is modified; build from the isolated committed app revision")
    names = run(["git", "-C", REPO, "ls-files", "-z", "--", *INPUTS]).stdout.split("\0")
    held = run(["git", "-C", ASSETS, "ls-files", "-z", "--", *ASSET_INPUTS]).stdout.split("\0")
    return {**{name: sha(REPO / name) for name in names if name}, **{f"Quran_Resources/{name}": sha(ASSETS / name) for name in held if name}}


def signer(apk):
    output = run([BUILD_TOOLS / "apksigner", "verify", "--print-certs", apk]).stdout
    values = re.findall(r"^Signer #1 certificate SHA-256 digest: ([0-9a-f]{64})$", output, re.MULTILINE)
    if len(values) != 1:
        raise RuntimeError("Expected one verified APK signer certificate")
    return values[0]


def native_libraries(apk, variant):
    rows = []
    with zipfile.ZipFile(apk) as archive:
        for item in archive.infolist():
            if not item.filename.startswith("lib/") or not item.filename.endswith(".so"): continue
            parts = Path(item.filename).parts
            if len(parts) != 3 or parts[1] not in ("arm64-v8a", "x86_64", "armeabi-v7a", "x86"):
                raise RuntimeError("Unexpected native-library path/ABI in product APK")
            destination = PRODUCT / "Native" / variant / parts[1] / parts[2]
            destination.parent.mkdir(parents=True, exist_ok=True)
            destination.write_bytes(archive.read(item))
            row = {"path": item.filename, "abi": parts[1], "bytes": item.file_size, "zip_bytes": item.compress_size,
                   "zip_method": item.compress_type, "sha256": sha(destination)}
            if parts[1] in ("arm64-v8a", "x86_64"): row["elf"] = inspect(destination)
            rows.append(row)
    return rows


def build(variant, wait_seconds, origin):
    address = urlsplit(origin)
    if address.scheme != "https" or not address.hostname or address.hostname in ("localhost", "127.0.0.1", "::1") or address.username is not None or address.password is not None or address.path not in ("", "/") or address.query or address.fragment:
        raise RuntimeError("Font origin must be explicit non-loopback HTTPS without credentials, a path, query or fragment")
    before = sources()
    PRODUCT.mkdir(parents=True, exist_ok=True)
    write(PRODUCT / f"{variant}-inputs.json", before)
    task = {"debug": "assembleDebug", "release": "assembleReleaseCheck"}[variant]
    assets = (REPO.parent / "02_Quran_Resources").resolve(strict=True)
    arguments = [f"-Pquran.assets.dir={assets}", f"-Pquran.assets.fontBaseUrl={origin}"]
    print(f"Building committed app {variant}; bounded Gradle output: {PRODUCT / (variant + '-build.log')}", flush=True)
    # Capture only this child process and its Gradle descendants, including the bounded helper's queue messages.
    with (PRODUCT / f"{variant}-build.log").open("w") as log:
        sys.stdout.flush(); sys.stderr.flush()
        saved = [(fd, os.dup(fd)) for fd in (1, 2)]
        try:
            for fd, _ in saved: os.dup2(log.fileno(), fd)
            result = run_gradle([f":androidApp:{task}"], arguments, ready_wait_seconds=wait_seconds)
        finally:
            sys.stdout.flush(); sys.stderr.flush()
            for fd, original in saved: os.dup2(original, fd); os.close(original)
    if result != 0:
        raise RuntimeError(f"App {variant} build failed; inspect its preserved build log")
    if sources() != before:
        raise RuntimeError("Product inputs changed during compilation; refusing to label the APK as verified")
    folder = "debug" if variant == "debug" else "releaseCheck"
    source = REPO / f"androidApp/build/outputs/apk/{folder}/androidApp-{folder}.apk"
    apk = PRODUCT / f"Tatmain-{variant}.apk"
    shutil.copyfile(source, apk)
    badging = run([BUILD_TOOLS / "aapt2", "dump", "badging", apk]).stdout
    if not re.search(r"^package: name='com\.example\.quran' ", badging, re.MULTILINE):
        raise RuntimeError("Product package identity differs from the existing app")
    debuggable = "application-debuggable" in badging
    if debuggable != (variant == "debug"):
        raise RuntimeError("Product APK debuggability differs from the requested build type")
    run([BUILD_TOOLS / "zipalign", "-c", "-P", "16", "4", apk], log=PRODUCT / f"{variant}-zipalign.log")
    libraries = native_libraries(apk, variant)
    compatible = all(row["elf"]["load_aligned_16k"] and row["elf"]["relro_16k_safe"] for row in libraries if "elf" in row)
    record = {"variant": variant, "source_revision": run(["git", "-C", REPO, "rev-parse", "HEAD"]).stdout.strip(),
              "input_inventory_sha256": sha(PRODUCT / f"{variant}-inputs.json"), "apk_bytes": apk.stat().st_size, "apk_sha256": sha(apk),
              "signer_sha256": signer(apk), "debuggable": debuggable, "native_libraries": libraries, "native_16k_alignment": compatible,
              "zip_alignment_16k": True, "font_base_origin": origin, "development_signing_only": True, "kotlin_default": True}
    if variant == "release":
        mapping = REPO / "androidApp/build/outputs/mapping/releaseCheck/mapping.txt"
        shutil.copyfile(mapping, PRODUCT / "release-mapping.txt")
        record["mapping_sha256"] = sha(mapping)
    write(PRODUCT / f"{variant}.json", record)
    if variant == "release" and not compatible:
        raise RuntimeError("Product release contains a 64-bit native dependency that fails 16 KiB ELF alignment; evidence retained")
    print(f"App {variant} APK ready: {apk.stat().st_size} bytes; signature/ZIP inspected; Kotlin unchanged", flush=True)


def audit(variant):
    record = read(PRODUCT / f"{variant}.json")
    apk = PRODUCT / f"Tatmain-{variant}.apk"
    if sha(apk) != record["apk_sha256"] or signer(apk) != record["signer_sha256"]:
        raise RuntimeError("Product APK changed; refusing an audit of different bytes")
    rows = native_libraries(apk, variant)
    record["native_libraries"] = rows
    record["native_16k_alignment"] = all(row["elf"]["load_aligned_16k"] and row["elf"]["relro_16k_safe"] for row in rows if "elf" in row)
    record["elf_auditor_sha256"] = sha(Path(__file__).with_name("elf.py"))
    write(PRODUCT / f"{variant}.json", record)
    if not record["native_16k_alignment"]: raise RuntimeError("Product native dependency failed the 16 KiB audit")
    print(f"Exact {variant} APK passed native LOAD/RELRO 16 KiB audit", flush=True)
