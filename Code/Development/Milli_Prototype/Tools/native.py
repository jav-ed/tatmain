"""Bounded Cargo builds; Android compiler paths derive from the installed SDK/NDK."""
import json
from pathlib import Path
import time

from environment import ROOT, RUST, SDK, run, runtime_env, sha, verify_reference

NDK_VERSION = "29.0.13846066"


def binary(target=None):
    return ROOT / "target" / (target or "") / "release/tatmain-milli-prototype"


def library(target=None):
    return binary(target).with_name("libtatmain_milli_prototype.so")


def android_env(target):
    compilers = Path(SDK) / "ndk" / NDK_VERSION / "toolchains/llvm/prebuilt/linux-x86_64/bin"
    triple = {"x86_64-linux-android": "x86_64-linux-android", "aarch64-linux-android": "aarch64-linux-android"}[target]
    cc, cxx, ar = compilers / f"{triple}24-clang", compilers / f"{triple}24-clang++", compilers / "llvm-ar"
    if not all(path.is_file() for path in (cc, cxx, ar)):
        raise RuntimeError(f"Expected installed Android NDK {NDK_VERSION} compiler wrappers")
    env = runtime_env()
    suffix = target.replace('-', '_')
    env.update({f"CC_{suffix}": str(cc), f"CXX_{suffix}": str(cxx), f"AR_{suffix}": str(ar),
                f"CARGO_TARGET_{suffix.upper()}_LINKER": str(cc)})
    return env


def build(target):
    verify_reference()
    ROOT.mkdir(parents=True, exist_ok=True)
    env = android_env(target) if target else runtime_env()
    command = ["cargo", "build", "--locked", "--release", "--manifest-path", RUST / "Cargo.toml", "--jobs", "2"]
    if target:
        installed = run(["rustup", "target", "list", "--installed"]).stdout.splitlines()
        if target not in installed:
            raise RuntimeError(f"Missing Rust target; run rustup target add {target} before building")
        command += ["--target", target]
    start = time.monotonic()
    name = target or "linux"
    run(command, env=env, log=ROOT / f"build-{name}.log", timeout=3600)
    result = {"target": target or "x86_64-unknown-linux-gnu", "elapsed_seconds": time.monotonic() - start,
              "binary_bytes": binary(target).stat().st_size, "binary_sha256": sha(binary(target)), "lock_sha256": sha(RUST / "Cargo.lock"),
              "library_bytes": library(target).stat().st_size, "library_sha256": sha(library(target)),
              "manifest_sha256": sha(RUST / "Cargo.toml"), "ndk": NDK_VERSION if target else None,
              "lmdb_locks": "default pthread mutexes" if target else "named POSIX semaphores",
              "source_sha256": {str(path.relative_to(RUST)): sha(path) for path in sorted((RUST / "src").glob("*.rs"))},
              "rustc": run(["rustc", "--version"]).stdout.strip()}
    (ROOT / f"build-{name}.json").write_text(json.dumps(result, indent=2) + "\n")
    print(json.dumps(result | {"source_sha256": "recorded in build evidence"}))
