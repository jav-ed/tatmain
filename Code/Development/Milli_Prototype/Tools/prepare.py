"""Compile only the experiment harness against fingerprint-checked production classes, then export derived inputs."""
import json
import os
from pathlib import Path
import sys
import tomllib

from environment import HERE, REPO, profile, run, sha


def prepare(output, expanded, reuse):
    base = output / "Base"
    profile.prepare(base, [REPO.parent / "02_Quran_Resources", REPO.parent / "04_Quran_Provider_Copies"], bundled=not expanded, reuse_from=reuse)
    state = json.loads((base / "build.json").read_text())
    versions = tomllib.loads((REPO / "gradle/libs.versions.toml").read_text())["versions"]
    kotlin = state["kotlin"]
    runtime = [Path(item) for item in state["runtime"]] + [
        profile.jar("org.jetbrains.kotlinx", f"kotlinx-serialization-{name}-jvm", versions["kotlinx-serialization"]) for name in ("core", "json")]
    compiler = [profile.jar("org.jetbrains.kotlin", name, kotlin) for name in (
        "kotlin-compiler-embeddable", "kotlin-script-runtime", "kotlin-daemon-embeddable", "kotlin-build-tools-api")]
    compiler += [runtime[0], runtime[2], profile.jar("org.jetbrains.kotlin", "kotlin-reflect", "1.6.10"),
                 profile.jar("org.jetbrains.kotlinx", "kotlinx-coroutines-core-jvm", "1.8.0")]
    sources = sorted((HERE / "Kotlin").glob("*.kt"))
    command = ["java", "-Xmx768m", "-cp", os.pathsep.join(map(str, compiler)), "org.jetbrains.kotlin.cli.jvm.K2JVMCompiler",
               "-no-stdlib", "-no-reflect", "-jvm-target", "1.8", "-classpath", os.pathsep.join(map(str, [base / "profile.jar", *runtime])),
               "-d", output / "comparison.jar", *sources]
    run(command, log=output / "compile-kotlin.log", timeout=240)
    build = {"runtime": list(map(str, runtime)), "harness_sha256": {str(path.relative_to(REPO)): sha(path) for path in sources},
             "base_jar_sha256": sha(base / "profile.jar"), "jar_sha256": sha(output / "comparison.jar")}
    (output / "comparison-build.json").write_text(json.dumps(build, indent=2) + "\n")
    run(java(output) + ["export", base / "corpus", output], log=output / "export.log", timeout=240)
    metadata = {"data_sha256": sha(output / "documents.jsonl"), "queries_sha256": sha(output / "queries.jsonl"),
                "source_ids": state["input_ids"], "production_sha256": state["sources"], "harness_sha256": build["harness_sha256"],
                "input_sha256": {row.split('\t')[0]: row.split('\t')[2] for row in (base / "corpus/inputs.tsv").read_text().splitlines()}}
    (output / "metadata.json").write_text(json.dumps(metadata, indent=2) + "\n")
    print(f"Prepared {len(metadata['source_ids'])} verified sources and the standalone comparison harness")


def verify(output):
    build = json.loads((output / "comparison-build.json").read_text())
    profile.verify_originals(output / "Base", [REPO.parent / "02_Quran_Resources", REPO.parent / "04_Quran_Provider_Copies"])
    for path, expected in build["harness_sha256"].items():
        if sha(REPO / path) != expected:
            raise RuntimeError(f"Comparison source changed after compilation: {path}; prepare a fresh output")
    if sha(output / "comparison.jar") != build["jar_sha256"] or sha(output / "Base/profile.jar") != build["base_jar_sha256"]:
        raise RuntimeError("Comparison binary changed; prepare a fresh output")
    metadata = json.loads((output / "metadata.json").read_text())
    if sha(output / "documents.jsonl") != metadata["data_sha256"] or sha(output / "queries.jsonl") != metadata["queries_sha256"]:
        raise RuntimeError("Derived comparison inputs changed")


def java(output):
    build = json.loads((output / "comparison-build.json").read_text())
    jars = [str(output / "comparison.jar"), str(output / "Base/profile.jar"), *build["runtime"]]
    return ["java", "-Xms128m", "-Xmx512m", "-cp", os.pathsep.join(jars), "quran.milli.PrototypeMain"]
