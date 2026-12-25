#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Profile unchanged search sources on HotSpot or Android ART; no app installation or source edits.

prepare compiles a small standalone harness using the cached repository compiler and dependencies.
jvm runs that harness; android runs its dex on an explicitly selected emulator using app_process.
Only verified original corpus files are copied to ignored Scratch. Results never contain source text.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tomllib
from baseline import BASELINE_REF, freeze_sources

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(REPO / ".agents/skills/app-skills/Code"))
from machine import ADB, SDK  # noqa: E402

COMMON = REPO / "shared/src/commonMain/kotlin/com/example/quran"
IDS = ["en.sahih", "de.bubenheim", "ur.jalandhry", "en.pickthall", "en.yusufali", "fr.hamidullah", "tr.diyanet", "ru.kuliev"]
SOURCE_NAMES = [
    "core/model/AyahRef.kt", "core/model/text/Passages.kt", "core/model/translation/Translation.kt", "core/model/text/MarkedText.kt",
    "core/model/text/ArabicFold.kt", "core/data/TanzilTextParser.kt", "core/data/TranslationParser.kt",
    "feature/surahlist/search/ArabicSearch.kt", "feature/surahlist/search/ArabicHighlight.kt",
]


def execute(command, **kwargs):
    result = subprocess.run([str(item) for item in command], stdin=subprocess.DEVNULL, **kwargs)
    if result.returncode:
        raise RuntimeError(f"Profiling command failed with exit {result.returncode}: {command[0]}")
    return result


def digest(path):
    with path.open("rb") as handle:
        return hashlib.file_digest(handle, "sha256").hexdigest()


def jar(group, artifact, version):
    cache = Path(os.environ.get("GRADLE_USER_HOME", Path.home() / ".gradle")) / "caches/modules-2/files-2.1"
    matches = list((cache / group / artifact / version).glob(f"*/{artifact}-{version}.jar"))
    if len(matches) != 1:
        raise RuntimeError(f"Expected one cached jar: {group}:{artifact}:{version}, found {len(matches)}; no download attempted")
    return matches[0]


def held(relative, roots):
    """The file in the one folder that holds it: the assets folder (what the app ships) or the provider copies (the other translations)."""
    holders = [root / relative for root in roots if (root / relative).exists()]
    if len(holders) != 1:
        raise RuntimeError(f"{relative} must be in exactly one of {[str(root) for root in roots]}, found in {len(holders)}")
    return holders[0]


def prepare(output, roots, bundled=False, baseline=False, reuse_from=None):
    output.mkdir(parents=True, exist_ok=True)
    manifest = json.loads((REPO.parent / "02_Quran_Resources/Manifest/assets_manifest.json").read_text())["files"]
    ids = IDS
    if bundled:
        index = REPO / "shared/build/generated/appResources/files/quran/translations/index.txt"
        # The sources of Tanzil only: this profile reads their one format, and the CSV of QuranEnc is another.
        ids = [line.split('|')[0].removesuffix('.txt') for line in index.read_text().splitlines() if line.split('|')[0].endswith('.txt')]
        if len(ids) != 4 or len(set(ids)) != 4:
            raise RuntimeError("Bundled-source profile expects the four bundled sources of Tanzil; recheck scope if the bundle changes")
    inputs = [(name, f"Translations/Tanzil/{name}.txt") for name in ids]
    inputs += [("arabic-shown", "Text/Tanzil/quran-uthmani.txt"), ("arabic-search", "Text/Tanzil/quran-simple-clean.txt")]
    corpus = output / "corpus"
    corpus.mkdir(exist_ok=True)
    rows = []
    for name, relative in inputs:
        original = held(relative, roots)
        expected = manifest[relative]["sha256"]
        if digest(original) != expected:
            raise RuntimeError(f"Original profiling input differs from manifest: {relative}; stop without repairing it")
        target = corpus / f"{name}.txt"
        shutil.copyfile(original, target)
        if digest(target) != expected:
            raise RuntimeError(f"Profiling input copy differs: {name}")
        rows.append(f"{name}\t{target.name}\t{expected}")
    (corpus / "inputs.tsv").write_text("\n".join(rows) + "\n")
    if reuse_from:
        state = json.loads((reuse_from / "build.json").read_text())
        verify_build(reuse_from, state)
        if state.get("baseline", False) != baseline:
            raise RuntimeError("Reused profiler baseline/current identity differs from requested preparation")
        shutil.copyfile(reuse_from / "profile.jar", output / "profile.jar")
        state["input_ids"] = ids
        (output / "build.json").write_text(json.dumps(state, indent=2) + "\n")
        print("Reused the fingerprint-checked profiler binary with a separately verified corpus")
        return
    versions = tomllib.loads((REPO / "gradle/libs.versions.toml").read_text())["versions"]
    kotlin = versions["kotlin"]
    stdlib = jar("org.jetbrains.kotlin", "kotlin-stdlib", kotlin)
    coroutines = jar("org.jetbrains.kotlinx", "kotlinx-coroutines-core-jvm", versions["kotlinx-coroutines"])
    annotations = jar("org.jetbrains", "annotations", "13.0")
    runtime = [stdlib, coroutines, annotations]
    compiler = [jar("org.jetbrains.kotlin", item, kotlin) for item in [
        "kotlin-compiler-embeddable", "kotlin-script-runtime", "kotlin-daemon-embeddable", "kotlin-build-tools-api",
    ]] + [stdlib, annotations, jar("org.jetbrains.kotlin", "kotlin-reflect", "1.6.10"), jar("org.jetbrains.kotlinx", "kotlinx-coroutines-core-jvm", "1.8.0")]
    sources = [COMMON / name for name in SOURCE_NAMES] + sorted((COMMON / "core/search/translation").glob("*.kt"))
    actual = REPO / "shared/src/androidMain/kotlin/com/example/quran/core/search/translation/SearchFold.android.kt"
    if baseline:
        frozen = freeze_sources(REPO, output, [*sources, actual])
        sources, actual = frozen[:-1], frozen[-1]
    # Keep this support function verbatim while avoiding unrelated quick-jump/UI dependencies in its source file.
    support = (COMMON / "feature/surahlist/search/TranslationSearch.kt").read_text()
    support = support[support.index("fun joinRanges("):]
    ranges = output / "JoinRanges.kt"
    ranges.write_text("package com.example.quran.feature.surahlist.search\n\n" + support)
    harness = sorted(HERE.glob("*.kt"))
    command = ["java", "-Xmx768m", "-cp", os.pathsep.join(map(str, compiler)), "org.jetbrains.kotlin.cli.jvm.K2JVMCompiler",
               "-no-stdlib", "-no-reflect", "-jvm-target", "1.8", "-Xmulti-platform",
               f"-Xcommon-sources={next(path for path in sources if path.name == 'SearchFold.kt')}",
               "-classpath", os.pathsep.join(map(str, runtime)), "-d", output / "profile.jar", *sources, actual, ranges, *harness]
    with (output / "compile.log").open("w") as log:
        execute(command, stdout=log, stderr=subprocess.STDOUT, timeout=180)
    state = {"runtime": list(map(str, runtime)), "sources": {str(path.relative_to(REPO)): digest(path) for path in [*sources, actual, *harness]}, "kotlin": kotlin, "input_ids": ids, "baseline": baseline, "baseline_ref": BASELINE_REF if baseline else None}
    (output / "build.json").write_text(json.dumps(state, indent=2) + "\n")
    print(f"Compiled {'fingerprinted original' if baseline else 'current'} production sources with Kotlin {kotlin}; corpus copies match the manifest")


def run_jvm(output, samples, jfr):
    state = json.loads((output / "build.json").read_text())
    verify_build(output, state)
    command = ["java", "-Xms128m", "-Xmx512m"]
    if jfr:
        command += [f"-XX:StartFlightRecording=filename={output / 'search.jfr'},settings=profile,dumponexit=true"]
    command += ["-cp", os.pathsep.join([str(output / "profile.jar"), *state["runtime"]]), "quran.profiling.ProfileMain", output / "corpus", str(samples)]
    with (output / ("jvm-jfr.jsonl" if jfr else "jvm.jsonl")).open("w") as log:
        execute(command, stdout=log, stderr=subprocess.STDOUT, timeout=600)
    print(f"JVM profiling complete: {output}")


def dex(output):
    state = json.loads((output / "build.json").read_text())
    verify_build(output, state)
    android_jar = Path(SDK) / "platforms/android-37/android.jar"
    if not android_jar.exists():
        android_jar = Path(SDK) / "platforms/android-37.0/android.jar"
    if not android_jar.exists():
        raise RuntimeError("Expected installed API 37 android.jar")
    target = output / "dex"
    target.mkdir(exist_ok=True)
    command = [Path(SDK) / "build-tools/36.0.0/d8", "--release", "--min-api", "24", "--lib", android_jar,
               "--output", target, output / "profile.jar", *state["runtime"]]
    with (output / "dex.log").open("w") as log:
        execute(command, stdout=log, stderr=subprocess.STDOUT, timeout=180)
    print(f"Android dex prepared: {target}")


def run_android(output, samples, serial):
    if not serial.startswith("emulator-"):
        raise RuntimeError("This shell harness currently supports an explicitly owned emulator only")
    verify_build(output, json.loads((output / "build.json").read_text()))
    adb = [ADB, "-s", serial]
    remote = "/data/local/tmp/tatmain-search-profile"
    execute([*adb, "shell", "mkdir", "-p", remote], capture_output=True)
    execute([*adb, "push", str(output / "corpus"), remote], capture_output=True)
    for path in (output / "dex").glob("*.dex"):
        execute([*adb, "push", path, remote], capture_output=True)
    # One dex is required: a silent missing secondary dex would invalidate the measurement.
    if len(list((output / "dex").glob("*.dex"))) != 1:
        raise RuntimeError("Expected one profiling dex; inspect D8 output")
    command = [*adb, "shell", f"CLASSPATH={remote}/classes.dex app_process /system/bin quran.profiling.ProfileMain {remote}/corpus {samples}"]
    with (output / "android.jsonl").open("w") as log:
        execute(command, stdout=log, stderr=subprocess.STDOUT, timeout=600)
    print(f"Android ART profiling complete: {output / 'android.jsonl'}")


def cleanup_android(serial):
    if not serial or not serial.startswith("emulator-"):
        raise RuntimeError("cleanup requires an explicit emulator serial")
    execute([ADB, "-s", serial, "shell", "rm", "-rf", "/data/local/tmp/tatmain-search-profile"], capture_output=True)
    print("Removed the profiling harness and copied inputs from the emulator")


def verify_build(output, state):
    for relative, expected in state["sources"].items():
        if digest(REPO / relative) != expected:
            raise RuntimeError(f"Source changed since profiling compilation: {relative}; prepare again")
    for line in (output / "corpus/inputs.tsv").read_text().splitlines():
        name, relative, expected = line.split('\t')
        if digest(output / "corpus" / relative) != expected:
            raise RuntimeError(f"Profiling copy changed: {name}")


def verify_originals(output, roots):
    verify_build(output, json.loads((output / "build.json").read_text()))
    for line in (output / "corpus/inputs.tsv").read_text().splitlines():
        name, _, expected = line.split('\t')
        relative = {"arabic-shown": "Text/Tanzil/quran-uthmani.txt", "arabic-search": "Text/Tanzil/quran-simple-clean.txt"}.get(name, f"Translations/Tanzil/{name}.txt")
        if digest(held(relative, roots)) != expected:
            raise RuntimeError(f"Original profiling source changed: {relative}; stop without repairing it")
    count = len((output / "corpus/inputs.tsv").read_text().splitlines())
    print(f"All {count} original inputs and their profiling copies still match the manifest; compiled sources are unchanged")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("command", choices=["prepare", "jvm", "dex", "android", "verify", "cleanup"])
    parser.add_argument("--output", type=Path, default=REPO / "Scratch/Profiling/Search")
    parser.add_argument("--assets", type=Path, default=REPO.parent / "02_Quran_Resources")
    parser.add_argument("--provider-copies", type=Path, default=REPO.parent / "04_Quran_Provider_Copies")
    parser.add_argument("--samples", type=int, default=12)
    parser.add_argument("--jfr", action="store_true")
    parser.add_argument("--bundled", action="store_true", help="prepare the four bundled translation sources of Tanzil, not the eight-source expansion")
    parser.add_argument("--baseline", action="store_true", help="prepare original production bytes only if the pinned revision matches archived profile fingerprints")
    parser.add_argument("--reuse-from", type=Path, help="reuse a fingerprint-checked profiler jar for a different corpus instead of recompiling")
    parser.add_argument("--device")
    args = parser.parse_args()
    if args.samples < 3:
        parser.error("At least three samples are required")
    output = args.output.resolve()
    if args.command == "prepare":
        prepare(output, [args.assets, args.provider_copies], args.bundled, args.baseline, args.reuse_from.resolve() if args.reuse_from else None)
    elif args.command == "jvm":
        run_jvm(output, args.samples, args.jfr)
    elif args.command == "dex":
        dex(output)
    elif args.command == "verify":
        verify_originals(output, [args.assets, args.provider_copies])
    elif args.command == "cleanup":
        cleanup_android(args.device)
    else:
        if not args.device:
            parser.error("android requires --device emulator-SERIAL")
        run_android(output, args.samples, args.device)


if __name__ == "__main__":
    main()
