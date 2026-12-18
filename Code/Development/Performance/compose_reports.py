#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Compose compiler reports of the shared module: how many composables can skip a recomposition, and which classes keep the others from it.

The reports change the compiler arguments. In the shared tree that would make the next build of every other session recompile everything, so this compiles a throwaway git worktree of HEAD
(Scratch/Perf/Worktree, its own build folders). It takes the shared build lock for the compile (a few minutes the first time, less after), compiles only the JVM target (the stability rules are
those of the common code) and prints the numbers. The worktree is HEAD: what is not committed yet is added with --overlay, file by file (the other sessions' half-finished edits are not wanted in the numbers).
--clean removes the worktree; --summary-only reads the reports of the last run.
"""
import argparse
import csv
import json
import shutil
import subprocess
import sys
from collections import Counter
from pathlib import Path

REPO = Path(__file__).resolve().parents[3]
PERF = REPO / "Scratch" / "Perf"
WORKTREE = PERF / "Worktree"
INIT = PERF / "compose_reports.init.gradle"
REPORTS = WORKTREE / "shared" / "build" / "compose_reports"
METRICS = WORKTREE / "shared" / "build" / "compose_metrics"
PACKAGE_ROOT = "com.example.quran."

# An init script (Groovy) so that the compiler options need no change of a tracked build file; the extension is the Compose compiler plugin's own.
INIT_SCRIPT = """allprojects {
    afterEvaluate { p ->
        def ext = p.extensions.findByName('composeCompiler')
        if (ext != null) {
            ext.reportsDestination.set(p.layout.buildDirectory.dir('compose_reports'))
            ext.metricsDestination.set(p.layout.buildDirectory.dir('compose_metrics'))
        }
    }
}
"""


def git(*args: str, cwd: Path = REPO) -> str:
    return subprocess.run(["git", *args], cwd=cwd, capture_output=True, text=True, check=True).stdout.strip()


def prepare_worktree(overlay: list[str]) -> None:
    PERF.mkdir(parents=True, exist_ok=True)
    head = git("rev-parse", "HEAD")
    if WORKTREE.exists():
        # A throwaway copy: whatever a former run laid over it goes, and so do the files it made.
        git("checkout", "--detach", head, cwd=WORKTREE)
        git("reset", "--hard", head, cwd=WORKTREE)
        git("clean", "-fd", cwd=WORKTREE)
    else:
        git("worktree", "add", "--detach", str(WORKTREE), head)
    for relative in overlay:
        source = REPO / relative
        if not source.is_file():
            sys.exit(f"--overlay names {relative}, which is not a file of this repository")
        (WORKTREE / relative).parent.mkdir(parents=True, exist_ok=True)
        shutil.copy(source, WORKTREE / relative)
    # The Android SDK path of this machine is not tracked, and the build reads it while it configures every target.
    shutil.copy(REPO / "local.properties", WORKTREE / "local.properties")
    INIT.write_text(INIT_SCRIPT)
    print(f"worktree at {head[:9]}" + (f" with {len(overlay)} files laid over it" if overlay else ""))


def compile_with_reports(wait_lock: float) -> None:
    sys.path.insert(0, str(REPO / ".agents/skills/app-skills/Code"))
    from Build import bounded_gradle  # noqa: E402

    # The helper runs Gradle in the folder it is given as REPO: here the worktree, whose build folders are its own.
    bounded_gradle.REPO = WORKTREE
    # The build looks for the assets and the provider copies beside the repo folder; beside the worktree there are none, so it is told where the real ones are.
    folders = [f"-Pquran.assets.dir={REPO.parent / '02_Quran_Resources'}", f"-Pquran.providerCopies.dir={REPO.parent / '04_Quran_Provider_Copies'}"]
    # The compile must really run: from the build cache or as up to date it writes no reports (seen 2026-11-06: "compileKotlinJvm FROM-CACHE" and an empty folder). `--rerun` belongs to the task before it.
    code = bounded_gradle.run_gradle([":shared:compileKotlinJvm", "--rerun"], ["--no-build-cache", "-I", str(INIT), *folders], lock_wait_seconds=wait_lock)
    if code != 0:
        sys.exit(f"The compile failed (exit {code}); the Gradle output is above. Nothing is summarised from a failed compile.")


def read_metrics() -> dict:
    files = sorted(METRICS.rglob("*-module.json"))
    if not files:
        sys.exit(f"No module metrics in {METRICS}: the compile did not write them. Run without --summary-only first.")
    return json.loads(files[0].read_text())


def read_composables() -> list[dict]:
    files = sorted(REPORTS.glob("*-composables.csv"))
    if not files:
        sys.exit(f"No composables.csv in {REPORTS}.")
    with files[0].open() as handle:
        return list(csv.DictReader(handle))


def area(row: dict) -> str:
    package = row["package"].removeprefix(PACKAGE_ROOT)
    return ".".join(package.split(".")[:2])


def unstable_classes() -> list[str]:
    files = sorted(REPORTS.glob("*-classes.txt"))
    names = []
    for line in files[0].read_text().splitlines() if files else []:
        if line.startswith("unstable class "):
            names.append(line.removeprefix("unstable class ").split(" {")[0])
    return names


def summarise() -> dict:
    metrics = read_metrics()
    rows = read_composables()
    own = [r for r in rows if r["composable"] == "1" and r["isLambda"] == "0" and r["inline"] == "0"]
    restartable = [r for r in own if r["restartable"] == "1"]
    stuck = [r for r in restartable if r["skippable"] == "0"]
    by_area = Counter(area(r) for r in stuck)
    totals = Counter(area(r) for r in restartable)
    unstable = unstable_classes()
    summary = {
        "composables": len(own), "restartable": len(restartable), "skippable": sum(r["skippable"] == "1" for r in own),
        "restartable_not_skippable": len(stuck),
        "metrics": {k: metrics[k] for k in ("skippableComposables", "restartableComposables", "readonlyComposables", "totalComposables", "knownStableArguments",
                                           "knownUnstableArguments", "unknownStableArguments", "totalArguments", "inferredStableClasses", "inferredUnstableClasses",
                                           "memoizedLambdas", "singletonLambdas", "totalLambdas") if k in metrics},
        "not_skippable_by_area": {a: [n, totals[a]] for a, n in by_area.most_common()},
        "not_skippable": sorted(f"{r['package'].removeprefix(PACKAGE_ROOT)}.{r['name']}" for r in stuck),
        "unstable_classes": sorted(unstable),
    }
    (PERF / "compose_summary.json").write_text(json.dumps(summary, indent=2))
    return summary


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--wait-lock", type=float, default=600, help="seconds to wait for the shared build lock, 0 to 600 (default 600)")
    parser.add_argument("--summary-only", action="store_true", help="do not compile, read the reports of the last run")
    parser.add_argument("--clean", action="store_true", help="remove the worktree and Scratch/Perf/compose_summary.json")
    parser.add_argument("--overlay", nargs="+", default=[], metavar="FILE", help="repository-relative files of the working tree to lay over HEAD in the copy (what is not committed yet)")
    args = parser.parse_args()
    if args.clean:
        if WORKTREE.exists():
            git("worktree", "remove", "--force", str(WORKTREE))
        (PERF / "compose_summary.json").unlink(missing_ok=True)
        print("removed")
        return
    if not args.summary_only:
        prepare_worktree(args.overlay)
        compile_with_reports(args.wait_lock)
    summary = summarise()
    print(json.dumps({k: v for k, v in summary.items() if k not in ("not_skippable", "unstable_classes")}, indent=2))
    print(f"{len(summary['unstable_classes'])} unstable classes and {len(summary['not_skippable'])} composables that cannot skip: full lists in {PERF / 'compose_summary.json'}")


if __name__ == "__main__":
    main()
