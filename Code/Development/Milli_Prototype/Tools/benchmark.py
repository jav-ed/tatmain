"""Pair fresh JVM processes on two CPUs, with networking disabled for both native and Kotlin execution."""
import json
import os
import time

from environment import ROOT, run, sha, verify_reference
from native import binary, library
from prepare import java, verify


def profile(output, samples, rounds, reuse_index):
    verify_reference()
    verify(output)
    executable = binary()
    if not executable.is_file():
        raise RuntimeError("Build the Linux Rust prototype before profiling")
    metadata = json.loads((output / "metadata.json").read_text())
    index = output / "index"
    cpus = sorted(os.sched_getaffinity(0))[:2]
    if len(cpus) != 2:
        raise RuntimeError("The paired desktop run requires two available CPUs")
    isolated = ["taskset", "-c", ','.join(map(str, cpus)), "unshare", "--user", "--map-root-user", "--net"]
    run(isolated + ["true"], timeout=30)
    if reuse_index:
        stored = json.loads((index / "prototype.json").read_text())
        if stored["input_sha256"] != metadata["data_sha256"]:
            raise RuntimeError("Existing index is for a different derived corpus")
    else:
        run(isolated + [executable, "build", output / "documents.jsonl", index, metadata["data_sha256"]], log=output / "index-build.jsonl")
    evidence = {"network": "unshare --user --map-root-user --net", "cpus": cpus, "samples_per_case": samples,
                "rounds": rounds, "native_sha256": sha(executable), "native_bytes": executable.stat().st_size,
                "library_sha256": sha(library()), "library_bytes": library().stat().st_size,
                "index_logical_bytes": sum(path.stat().st_size for path in index.rglob('*') if path.is_file()),
                "index_allocated_bytes": sum(path.stat().st_blocks * 512 for path in index.rglob('*') if path.is_file()), "runs": []}
    for round_no in range(rounds):
        backends = ["kotlin", "strict", "ranked"] if round_no % 2 == 0 else ["ranked", "strict", "kotlin"]
        for backend in backends:
            name = f"desktop-{round_no}-{backend}"
            config = {"corpus": str(output / "Base/corpus"), "metadata": str(output / "metadata.json"), "backend": backend,
                      "samples": samples, "library": str(library()), "index": str(index)}
            path = output / f"{name}-config.json"
            path.write_text(json.dumps(config, indent=2) + "\n")
            started = time.monotonic()
            run(isolated + java(output) + ["bench", path], log=output / f"{name}.jsonl", timeout=900)
            evidence["runs"].append({"name": name, "backend": backend, "wall_seconds": time.monotonic() - started})
            print(f"Completed {name}", flush=True)
    (output / "desktop-environment.json").write_text(json.dumps(evidence, indent=2) + "\n")
    verify(output)
