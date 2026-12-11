"""Validate the shared Rust producer against real native inputs, independent decoding and unchanged web defaults."""
from pathlib import Path
import os
import shutil
import subprocess

from common import OUT, OPT, REPO, inputs, read, write, run, sha
from compression import verify_decoded
from limits import limited, snapshot


def build_tool(project, bounded=False):
    if not bounded:
        limited(["build-tool", "--project", project], "build", 600)
        return
    snapshot("build")
    target = OUT / "Compressor_Target"
    run(["rustup", "run", "1.98.1", "cargo", "build", "--manifest-path", project / "Cargo.toml", "--offline", "--locked", "--release", "--jobs", "1", "--target-dir", target],
        log=OUT / "compressor-build.log", timeout=300)
    run(["rustup", "run", "1.98.1", "cargo", "test", "--manifest-path", project / "Cargo.toml", "--offline", "--locked", "--jobs", "1", "--target-dir", target,
         "--test", "test_File_Discovery", "--test", "test_Brotli", "--test", "test_Cache"], log=OUT / "compressor-tests.log", timeout=300)
    binary = target / "release/compressor"
    write(OUT / "compressor-build.json", {"project": str(project), "binary": str(binary), "sha256": sha(binary),
          "host_limits": snapshot("build"), "rust_toolchain": "1.98.1", "base_revision": run(["git", "-C", project, "rev-parse", "HEAD"]).stdout.strip(), "source_sha256": {
              str(path.relative_to(project)): sha(path) for path in [project / "Cargo.toml", project / "Cargo.lock", *sorted((project / "src").rglob("*.rs"))]}})
    print("Isolated shared-tool candidate built; scoped discovery/Brotli/cache checks passed", flush=True)


def verify_tool(binary, before, bounded=False):
    if not bounded:
        limited(["verify-tool", "--compressor", binary, "--before", before], "verify", 600)
        return
    snapshot("verify")
    inputs()
    build = read(OUT / "compressor-build.json")
    if str(binary) != build["binary"] or sha(binary) != build["sha256"]:
        raise RuntimeError("Producer differs from the fingerprinted candidate build")
    folder = OUT / "Producer"
    if folder.exists(): raise RuntimeError("Producer proof output exists; use a fresh owned output before repeating")
    folder.mkdir()
    native = folder / "Native"; native.mkdir()
    for row in read(OPT / "sizes.json")["files"]:
        shutil.copyfile(OPT / "Stripped" / row["name"], native / row["name"])
    command = [binary, "--dir", native, "--include-extension", "so,jsonl", "--no-gzip", "--no-zstd", "--threads", "1", "--no-color",
               "--cache-dir", folder / "Cache"]
    run([*command, "--report", folder / "native.json"], log=folder / "native.log", timeout=240)
    first = read(folder / "native.json")
    if not first["complete"] or len(first["files"]) != 3:
        raise RuntimeError("Producer skipped a native/data input")
    for row in first["files"]:
        source = native / row["input"]["path"]
        if sha(source) != row["input"]["sha256"] or len(row["outputs"]) != 1:
            raise RuntimeError("Producer input report differs from independent hashing")
        output = row["outputs"][0]; path = native / output["path"]
        if output["codec"] != "brotli" or sha(path) != output["sha256"] or path.stat().st_size != output["bytes"]:
            raise RuntimeError("Producer output inventory differs from exact bytes")
        verify_decoded(path, "brotli", source)
        path.unlink()
    second = run([*command, "--report", folder / "cached.json"], timeout=60).stdout
    if second.count("CACHE_HIT") != 3 or read(folder / "cached.json")["files"] != first["files"]:
        raise RuntimeError("Producer cache did not reproduce the same three artifact identities")
    # Preserve the existing website contract, including generic-mode WebAssembly encoding.
    web = {}
    for label, executable in (("before", before), ("after", binary)):
        stage = folder / label; stage.mkdir()
        shutil.copyfile(Path(build["project"]) / "tests/golden/input_file_1.txt", stage / "input.txt")
        (stage / "empty.wasm").write_bytes(b"\0asm\x01\0\0\0")
        shutil.copyfile(OPT / "Stripped/libc++_shared.so", stage / "unselected.so")
        run([executable, "--dir", stage, "--no-cache", "--threads", "2", "--no-color"], log=folder / f"web-{label}.log", timeout=60)
        if list(stage.glob("unselected.so.*")): raise RuntimeError("Default website invocation selected native input")
        web[label] = {path.name: sha(path) for path in stage.iterdir() if path.suffix in (".br", ".gz", ".zst")}
    if len(web["after"]) != 6 or web["before"] != web["after"]:
        raise RuntimeError("Default web output changed compared with the pre-upgrade binary")
    invalid = subprocess.run(list(map(str, [binary, "--dir", native, "--include-extension", "br", "--no-color"])), capture_output=True, timeout=30)
    if invalid.returncode == 0 or b"already-compressed" not in invalid.stderr:
        raise RuntimeError("Already-compressed extension did not fail for its explicit contract reason")
    reused = subprocess.run(list(map(str, [*command, "--report", folder / "native.json"])), capture_output=True, timeout=30)
    if reused.returncode == 0 or b"Report already exists" not in reused.stderr:
        raise RuntimeError("Existing inventory report did not fail for its explicit contract reason")
    result = {"date": "2026-10-27", "complete": True, "build": build, "host_limits": snapshot("verify"), "before_binary_sha256": sha(before), "report": first,
              "lossless_round_trips": 3, "identical_cached_outputs": 3, "identical_web_outputs": 6,
              "compressed_extension_rejected": True, "existing_report_rejected": True,
              "payload_bytes": sum(row["outputs"][0]["bytes"] for row in first["files"]), "tool_source_sha256": sha(__file__)}
    write(OUT / "producer-proof.json", result)
    print(f"Rust producer verified: {result['payload_bytes']} Brotli bytes; native round trips, cache identity and web defaults passed", flush=True)


def install_tool(link):
    evidence = read(OUT / "producer-proof.json")
    if not evidence.get("complete"): raise RuntimeError("Producer validation is incomplete")
    build = evidence["build"]; project = Path(build["project"]); source = Path(build["binary"])
    for name, digest in build["source_sha256"].items():
        if sha(project / name) != digest: raise RuntimeError("Compressor source changed after candidate validation")
    if run(["git", "-C", project, "status", "--porcelain", "--", "Cargo.toml", "Cargo.lock", "src"]).stdout.strip():
        raise RuntimeError("Commit the validated compressor sources before installation")
    if not link.is_symlink() or link.resolve() != project / "target/release/compressor":
        raise RuntimeError("Installation requires the inspected compressor symlink/target")
    destination = link.resolve()
    if destination.stat().st_uid != os.getuid() or sha(destination) != evidence["before_binary_sha256"]:
        raise RuntimeError("Installed compressor ownership/identity changed; refusing replacement")
    if sha(source) != build["sha256"]: raise RuntimeError("Validated candidate changed")
    temporary = destination.with_name(f".compressor-verified-{os.getpid()}")
    created = False
    try:
        with source.open("rb") as input, temporary.open("xb") as output:
            created = True
            shutil.copyfileobj(input, output, 65536); output.flush(); os.fsync(output.fileno())
        os.chmod(temporary, 0o755); os.replace(temporary, destination)
        descriptor = os.open(destination.parent, os.O_RDONLY | os.O_DIRECTORY)
        try: os.fsync(descriptor)
        finally: os.close(descriptor)
    finally:
        if created and temporary.exists(): temporary.unlink()
    if sha(destination) != build["sha256"]: raise RuntimeError("Installed tool differs from validated candidate")
    help_text = run([link, "--help"]).stdout
    if "--include-extension" not in help_text or "--report" not in help_text: raise RuntimeError("Installed tool contract differs")
    evidence["installed"] = {"link": str(link), "target": str(destination), "sha256": sha(destination),
                             "source_revision": run(["git", "-C", project, "rev-parse", "HEAD"]).stdout.strip()}
    write(OUT / "producer-proof.json", evidence)
    write(REPO / "Project_Manag/Docs/Investigation/Rust_Delivery/Codecs/shared_Compressor_2026-10-27.json", evidence)
    print("Verified source commit installed atomically through the existing compressor symlink", flush=True)
