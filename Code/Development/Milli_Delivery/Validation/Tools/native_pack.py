"""Cross-build and strip ARM64 copies, preserving dependency/JNI identity before the shared producer."""
from pathlib import Path
import shutil

from state import ARM, ROOT, REPO, BASE, SDK, LLVM, TARGET, ABI, NDK_VERSION, read, write, run, sha, compilation_guard, verify_base
from artifacts import build_native
from compression import elf_identity
from brotli import prepare_brotli, sign, REJECTIONS, ARM_REJECTIONS
from elf import require_arm64


def prepare(wait_seconds):
    verify_base(BASE)
    with compilation_guard(wait_seconds):
        build_native(TARGET)
        stage_inputs()
    print("ARM64 native/runtime ELF alignment and stripped identity passed; signed shared-producer pack prepared", flush=True)


def stage(wait_seconds):
    verify_base(BASE)
    with compilation_guard(wait_seconds):
        stage_inputs()
    print("Verified existing ARM64 build reused; ELF/strip/compression stage passed", flush=True)


def stage_inputs():
    library = ROOT / TARGET / "libtatmain_milli_delivery.so"
    built = read(ROOT / f"build-{TARGET}.json")
    if sha(library) != built["library_sha256"] or any(sha(REPO / name) != digest for name, digest in {**built["source_sha256"], **built["core_source_sha256"]}.items()):
        raise RuntimeError("ARM64 native artifact/source changed; rebuild before staging")
    if sha(REPO / "Code/Development/Milli_Delivery/Native/Cargo.lock") != built["lock_sha256"]:
        raise RuntimeError("ARM64 native Cargo lock changed")
    runtime = Path(SDK) / f"ndk/{NDK_VERSION}/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/aarch64-linux-android/libc++_shared.so"
    folder = ARM / "Stripped"
    sources = (runtime, library, BASE / "documents.jsonl")
    expected = {source.name: sha(source) for source in sources}
    if (ARM / "pack-build.json").exists():
        raise RuntimeError("Signed ARM64 pack exists; use APK-only rebuild or audit operations")
    if folder.exists():
        # A pre-strip failure can leave exact original copies. Never overwrite unfamiliar or partially stripped bytes.
        for path in folder.iterdir():
            if path.is_symlink() or not path.is_file() or path.name not in expected or sha(path) != expected[path.name]:
                raise RuntimeError("Partial ARM64 stage contains unfamiliar bytes; inspect it before retrying")
    folder.mkdir(parents=True, exist_ok=True)
    rows = []
    for source in sources:
        digest = sha(source)
        destination = folder / source.name
        shutil.copyfile(source, destination)
        before = after = identity = None
        if source.suffix == ".so":
            before = require_arm64(source)
            identity = elf_identity(LLVM / "llvm-readelf", source)
            run([LLVM / "llvm-strip", "--strip-unneeded", destination])
            after = require_arm64(destination)
            if elf_identity(LLVM / "llvm-readelf", destination) != identity:
                raise RuntimeError("ARM64 stripping changed SONAME/dependencies or the exported JNI contract")
        if sha(source) != digest:
            raise RuntimeError("Original ARM64 input changed while staging copies")
        rows.append({"name": source.name, "original_bytes": source.stat().st_size, "original_sha256": digest,
                     "stripped_bytes": destination.stat().st_size, "stripped_sha256": sha(destination),
                     "elf_before": before, "elf_after": after, "elf_identity": identity})
    write(ARM / "sizes.json", {"date": "2026-10-27", "abi": ABI, "target": TARGET, "ndk": NDK_VERSION,
                              "files": rows, "tool_sha256": {str(Path(__file__).relative_to(REPO)): sha(__file__)}})
    prepare_brotli(ARM, ARM / "sizes.json")


def abi_case():
    pack = read(ARM / "pack-build.json")
    if pack["rejections"] == ARM_REJECTIONS: return
    if pack["abi"] != ABI or pack["rejections"] != REJECTIONS:
        raise RuntimeError("Unknown ARM64 rejection suite; refusing to modify it")
    folder = ARM / "Serve/bad-abi"
    folder.mkdir()
    manifest = read(ARM / "Serve/good/manifest.json")
    manifest["abi"] = "x86_64"
    first = manifest["files"][0]["download"]["name"]
    shutil.copyfile(ARM / "Serve/good" / first, folder / first)
    write(folder / "manifest.json", manifest); sign(folder)
    pack["rejections"] = ARM_REJECTIONS
    write(ARM / "pack-build.json", pack)
