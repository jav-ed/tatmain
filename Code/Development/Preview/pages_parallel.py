#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = ["pillow"]
# ///
"""Draw the pages of a page list (Pages/*.toml) several at a time: the app is built once by Gradle, then every page is a small program of its own.

    uv run Code/Development/Preview/pages_parallel.py Code/Development/Preview/Pages/pages_mistakes.toml Scratch/Screenshots/Mistakes after --only notice,why

The same lists and picture names as the skill's pages.py, which asks Gradle again for every page. The build lock is held while the pages are drawn, so no other build changes the classes meanwhile.
"""
import argparse
import fcntl
import json
import os
import subprocess
import sys
import tempfile
import time
import tomllib
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from PIL import Image

REPO = Path(__file__).resolve().parents[3]
LOCK = Path("/tmp/quran-gradle.lock")
# Asks the task that already knows how the app is drawn (desktopApp/build.gradle.kts, "offscreen") for its command, so nothing of it is copied here.
INIT = """
allprojects { if (path == ":desktopApp") afterEvaluate {
    def drawing = tasks.named("offscreen").get()
    tasks.register("offscreenCommand") {
        dependsOn(drawing.classpath)
        doLast { new File("%s").text = groovy.json.JsonOutput.toJson([drawing.javaLauncher.get().executablePath.asFile.path, "-Xmx512m", *drawing.systemProperties.collect { k, v -> "-D$k=$v" }, "-cp", drawing.classpath.asPath, drawing.mainClass.get()]) }
    }
} }
"""


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("spec", type=Path)
    parser.add_argument("out", type=Path)
    parser.add_argument("prefix")
    parser.add_argument("--only", default="", help="only these page names, comma separated")
    parser.add_argument("--jobs", type=int, default=4, help="how many are drawn at once; each takes about 700 MB")
    parser.add_argument("--wait-lock", type=int, default=2400, help="wait up to this many seconds for the shared build lock")
    args = parser.parse_args()
    spec = tomllib.loads(args.spec.read_text())
    only = {name for name in args.only.split(",") if name}
    if missing := only - {page["name"] for page in spec["page"]}:
        sys.exit(f"{args.spec} has no page {sorted(missing)}")
    pages = [page for page in spec["page"] if not only or page["name"] in only]
    args.out.mkdir(parents=True, exist_ok=True)

    with LOCK.open("a") as lock, tempfile.TemporaryDirectory() as work:
        until = time.monotonic() + args.wait_lock
        while True:
            try:
                fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
                break
            except BlockingIOError:
                if time.monotonic() > until:
                    sys.exit(f"The build lock was still held after {args.wait_lock} seconds")
                time.sleep(2)
        command_file, init = Path(work, "command.json"), Path(work, "command.gradle")
        init.write_text(INIT % command_file)
        build = subprocess.run(["./gradlew", ":desktopApp:offscreenCommand", "-I", str(init), "-q", "--parallel", "--no-configuration-cache", "-Dorg.gradle.jvmargs=-Xmx6g -XX:+UseParallelGC"], cwd=REPO, capture_output=True, text=True)
        if build.returncode:
            sys.exit("\n".join(line for line in (build.stdout + build.stderr).splitlines() if not line.startswith("w:")))
        command = json.loads(command_file.read_text())

        def draw(page):
            picture = (args.out / f"{args.prefix}_{page['name']}.png").resolve()
            picture.unlink(missing_ok=True)
            script = Path(work, page["name"] + ".txt")
            script.write_text("\n".join([f"size: {page.get('width', 390)}x{page['height']}", "animate: off", *spec.get("common", []), *page["lines"], f"shot: {picture}"]) + "\n")
            run = subprocess.run([*command, f"file={script}"], cwd=REPO / "desktopApp", capture_output=True, text=True, timeout=240, env={**os.environ})
            log = picture.with_suffix(".log")
            log.write_text(run.stdout + run.stderr)
            if run.returncode or not picture.exists():
                cause = [line for line in log.read_text().splitlines() if "Exception" in line or "Error" in line][:3]
                return f"FAILED {page['name']}, see {log}: {cause}"
            return f"{picture}  {Image.open(picture).size}"

        with ThreadPoolExecutor(args.jobs) as pool:
            results = list(pool.map(draw, pages))
    print("\n".join(results))
    return 1 if any(line.startswith("FAILED") for line in results) else 0


if __name__ == "__main__":
    sys.exit(main())
