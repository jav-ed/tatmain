"""Preserve complete numeric comparisons and artifact provenance without copying disposable corpus keys."""
import json
from datetime import date
from environment import HERE, REPO, ROOT, RUST, sha, verify_reference
from native import binary, library
from prepare import verify


def read(path):
    return json.loads(path.read_text())


def archive(destination):
    verify_reference()
    comparisons = {}
    for name, runtime in (("Bundled", "desktop"), ("Eight", "desktop"), ("Bundled", "android")):
        directory = ROOT / name
        verify(directory)
        comparison = read(directory / f"comparison-{runtime}.json")
        import_rows = [json.loads(line) for line in (directory / ("index-build.jsonl" if runtime == "desktop" else "android-index-build.jsonl")).read_text().splitlines() if line.startswith('{')]
        comparisons[f"{name.lower()}_{runtime}"] = {"comparison": comparison, "index_build": import_rows,
                                                     "harness_binary_sha256": read(directory / "comparison-build.json")["jar_sha256"]}
        if runtime == "android":
            comparisons[f"{name.lower()}_{runtime}"]["dex_sha256"] = sha(directory / "dex/classes.dex")
        else:
            comparisons[f"{name.lower()}_{runtime}"]["post_query_index_allocated_bytes"] = sum(path.stat().st_blocks * 512 for path in (directory / "index").rglob('*') if path.is_file())
    builds = {}
    for name, target in (("linux", None), ("x86_64-linux-android", "x86_64-linux-android"), ("aarch64-linux-android", "aarch64-linux-android")):
        path = ROOT / f"build-{name}.json"
        if target == "aarch64-linux-android" and not path.exists():
            continue
        evidence = read(path)
        if sha(binary(target)) != evidence["binary_sha256"] or sha(library(target)) != evidence["library_sha256"]:
            raise RuntimeError(f"Compiled artifact changed after recorded build: {name}")
        if sha(RUST / "Cargo.lock") != evidence["lock_sha256"]:
            raise RuntimeError(f"Dependency lock changed after recorded build: {name}")
        if sha(RUST / "Cargo.toml") != evidence["manifest_sha256"]:
            raise RuntimeError(f"Dependency manifest changed after recorded build: {name}")
        for source, digest in evidence["source_sha256"].items():
            if sha(RUST / source) != digest:
                raise RuntimeError(f"Rust source changed after recorded build: {name}/{source}")
        builds[name] = evidence
    for key, entry in comparisons.items():
        native = builds["x86_64-linux-android" if key.endswith("android") else "linux"]
        if entry["comparison"]["environment"]["library_sha256"] != native["library_sha256"]:
            raise RuntimeError(f"Comparison used a different JNI library: {key}")
    evidence = {"date": date.today().isoformat(), "scope": "isolated offline lexical prototype; current app search unchanged",
                "builds": builds, "comparisons": comparisons,
                "prior_builds": {name: read(ROOT / filename) for name, filename in (
                    ("linux_before_cli_errno_diagnostics", "build-linux-initial.json"),
                    ("android_named_semaphore_configuration_failed_at_runtime", "build-android-posix-semaphore.json")) if (ROOT / filename).exists()},
                "tool_sha256": {str(path.relative_to(REPO)): sha(path) for path in sorted(HERE.rglob('*')) if path.is_file() and path.suffix in (".py", ".kt", ".rs", ".toml")}}
    failure = ROOT / "android-posix-semaphore-failure.log"
    if failure.exists():
        evidence["android_initial_failure"] = {"phase": "index open before document ingestion", "configuration": "lmdb-posix-sem", "log_sha256": sha(failure)}
    desktop = comparisons["bundled_desktop"]["comparison"]
    android = comparisons["bundled_android"]["comparison"]
    cross_runtime = []
    for round_no in range(android["environment"]["rounds"]):
        for backend in ("kotlin", "strict", "ranked"):
            old = {row["id"]: row for row in desktop["runs"][f"desktop-{round_no}-{backend}"] if row["kind"] == "case"}
            new = {row["id"]: row for row in android["runs"][f"android-{round_no}-{backend}"] if row["kind"] == "case"}
            if old.keys() != new.keys() or any(old[key]["query_sha256"] != new[key]["query_sha256"] for key in old):
                raise RuntimeError("Bundled query identities differ between desktop and Android")
            cross_runtime.append({"round": round_no, "backend": backend, "cases": len(old),
                                  "equal_result_fingerprints": sum(old[key]["fingerprint"] == new[key]["fingerprint"] for key in old)})
    evidence["cross_runtime"] = cross_runtime
    # Numeric document IDs are corpus-local. Intern by corpus digest and result fingerprint, never fingerprint alone.
    result_sets = {}
    for entry in comparisons.values():
        corpus_results = result_sets.setdefault(entry["comparison"]["metadata"]["data_sha256"], {})
        for rows in entry["comparison"]["runs"].values():
            for row in rows:
                if row["kind"] != "case":
                    continue
                result = {"total": row["total"], "hits": row.pop("hits")}
                digest = row["fingerprint"]
                if digest in corpus_results and corpus_results[digest] != result:
                    raise RuntimeError("Equal result fingerprints have different numeric source/range records")
                corpus_results[digest] = result
    evidence["result_sets_by_corpus"] = result_sets
    evidence["schema"] = "result_sets_by_corpus[comparison.metadata.data_sha256][case.fingerprint] resolves total/hits; per-round timings stay in comparisons"
    destination.parent.mkdir(parents=True, exist_ok=True)
    destination.write_text(json.dumps(evidence, indent=2) + "\n")
    print(f"Archived {len(comparisons)} complete comparisons and {len(builds)} verified builds to {destination}")
