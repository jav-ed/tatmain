"""Bounded builds of a separate native adapter, with the original engine and lock unchanged."""
import shutil
import time

from context import HERE, CORE, ROOT, REPO, write, run, sha, verify_reference, android_env, compilation_guard


def build_native(target):
    verify_reference()
    ROOT.mkdir(parents=True, exist_ok=True)
    crate = HERE / "Native"
    if not (crate / "Cargo.lock").is_file():
        raise RuntimeError("The delivery adapter requires its committed Cargo.lock")
    env = android_env(target)
    env["RUSTUP_TOOLCHAIN"] = "1.98.1"
    if target not in run(["rustup", "target", "list", "--toolchain", "1.98.1", "--installed"]).stdout.splitlines():
        raise RuntimeError(f"Missing Android standard library for pinned Rust 1.98.1; run rustup target add --toolchain 1.98.1 {target}")
    # Reuse immutable dependency artifacts; the adapter has a distinct library name.
    started = time.monotonic()
    with compilation_guard():
        run(["cargo", "build", "--locked", "--release", "--manifest-path", crate / "Cargo.toml", "--target", target, "--jobs", "2"], env=env,
            log=ROOT / f"build-{target}.log", timeout=1800)
    library = REPO / f"Scratch/Investigation/Milli_Prototype/target/{target}/release/libtatmain_milli_delivery.so"
    destination = ROOT / target / library.name
    destination.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(library, destination)
    write(ROOT / f"build-{target}.json", {"target": target, "elapsed_seconds": time.monotonic() - started,
          "library_sha256": sha(destination), "library_bytes": destination.stat().st_size, "lock_sha256": sha(crate / "Cargo.lock"),
          "rust_toolchain": "1.98.1", "rustc": run(["rustup", "run", "1.98.1", "rustc", "--version"]).stdout.strip(),
          "source_sha256": {str(path.relative_to(REPO)): sha(path) for path in sorted((crate / "src").glob("*.rs"))},
          "core_source_sha256": {str(path.relative_to(REPO)): sha(path) for path in sorted((CORE / "Rust/src").glob("*.rs"))}})
    print(f"Built isolated delivery JNI library for {target}")
