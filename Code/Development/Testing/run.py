#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Run fast, headless UI, or full JVM tests with one worker and an isolated single-use daemon."""

import argparse
from contextlib import contextmanager
import fcntl
import json
import os
from pathlib import Path
import re
import signal
import subprocess
import time
import tomllib
import uuid
import xml.etree.ElementTree as ET


ROOT = Path(__file__).resolve().parents[3]
TASKS = {"fast": "jvmFastTest", "ui": "jvmUiTest", "all": "jvmTest"}
LOCK_POLL_SECONDS = 3
# The build lock is also polled by compile.py and offscreen.py every 0.1 s, so a slower poll would lose to a stream of captures for ever; the gap between two of their commands is a few seconds.
BUILD_LOCK_POLL_SECONDS = 0.5
# A UI or full run may keep the lock for its 1,200-second limit, so a queue must be able to outlast one.
MAX_LOCK_WAIT_SECONDS = 1800
# The lock of compile.py, offscreen.py and the emulator tools (bounded_gradle.py of the app-skills skill). A compile or an offscreen run rewrites shared/build while a test JVM
# reads its classes, and the tests then die with NoClassDefFoundError (seen 2026-11-02 with three sessions at work), so a test run holds this lock as well.
BUILD_LOCK = tomllib.loads((ROOT / "Project_Manag/Docs/Setup/App_Skills/app_skills.toml").read_text())["tools"]["build_lock"]
# The thread dump of a run that hit its limit (see dump_test_workers): the most one dump may take, and the gap between the two.
THREAD_DUMP_SECONDS = 30
THREAD_DUMP_GAP_SECONDS = 3


class RunLimit(Exception):
    """The owned run must stop before it consumes the remaining machine budget."""


def available_memory_mib():
    memory = dict(line.split(":", 1) for line in Path("/proc/meminfo").read_text().splitlines())
    return int(memory["MemAvailable"].split()[0]) // 1024


@contextmanager
def termination_requests():
    # Record the signal even while Popen is returning. Never interrupt cleanup between signalling and reaping.
    received = []
    def request(signum, frame):
        if not received:
            received.append(signum)
    previous = {sig: signal.signal(sig, request) for sig in (signal.SIGTERM, signal.SIGINT, signal.SIGHUP)}
    try:
        yield received
    finally:
        for sig, handler in previous.items():
            signal.signal(sig, handler)


def stop_owned_run(process, env, output):
    # The private daemon can leave the client's process group. Its registry is isolated by the runner lock.
    try:
        os.killpg(process.pid, signal.SIGTERM)
    except ProcessLookupError:
        pass
    deadline = time.monotonic() + 15
    while time.monotonic() < deadline:
        process.poll()
        try:
            os.killpg(process.pid, 0)
        except ProcessLookupError:
            break
        time.sleep(0.1)
    else:
        try:
            os.killpg(process.pid, signal.SIGKILL)
        except ProcessLookupError:
            pass
    process.wait()
    subprocess.run([str(ROOT / "gradlew"), "--stop"], cwd=ROOT, env=env,
                   stdout=output, stderr=subprocess.STDOUT, timeout=30, check=True)


def wait_for_run(process, timeout, received):
    deadline = time.monotonic() + timeout
    while True:
        if received:
            raise RunLimit(f"Test run interrupted by {signal.Signals(received[0]).name}")
        remaining = deadline - time.monotonic()
        if remaining <= 0:
            raise RunLimit(f"Test run exceeded {timeout}s")
        available = available_memory_mib()
        if available < 1024:
            raise RunLimit(f"RAM guard: only {available} MiB remains; stopping this test run")
        try:
            return process.wait(timeout=min(1, remaining))
        except subprocess.TimeoutExpired:
            continue


def dump_test_workers(session, destination):
    """Writes the thread dump of every test worker of the run (all of them stand in the session [session]) to [destination], twice with a gap, and says what it did.
    A run that hits its limit has hung, and the two dumps show where the test thread waits and which thread is busy (a thread that is at the same place in both is stuck, one that moved is looping)."""
    listing = subprocess.run(["ps", "-eo", "pid=,sid=,args="], capture_output=True, text=True, check=True).stdout
    workers = [line.split()[0] for line in listing.splitlines() if "Gradle Test Executor" in line and line.split()[1] == str(session)]
    if not workers:
        return "No test worker was running (the run stood before the tests started), so there is no thread dump."
    with destination.open("w") as dump:
        for round_ in (1, 2):
            for worker in workers:
                dump.write(f"===== test worker {worker}, dump {round_} =====\n")
                done = subprocess.run(["jcmd", worker, "Thread.print"], capture_output=True, text=True, timeout=THREAD_DUMP_SECONDS)
                dump.write(done.stdout + done.stderr)
            if round_ == 1:
                time.sleep(THREAD_DUMP_GAP_SECONDS)
    return f"Thread dump of the test worker: {destination}"


def take_lock(lock, wait_seconds, name, poll_seconds=LOCK_POLL_SECONDS):
    """Take the lock called [name]. A positive wait queues behind the command that owns it, zero fails at once."""
    start = time.monotonic()
    queued = False
    while True:
        try:
            fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
            break
        except BlockingIOError:
            remaining = wait_seconds - (time.monotonic() - start)
            if remaining <= 0:
                waited = f" after waiting {wait_seconds:g}s" if wait_seconds else ""
                raise SystemExit(f"Another command owns the {name} lock{waited}. Wait for it, or pass --wait-lock SECONDS to queue behind it; do not start a second worker.")
            if not queued:
                print(f"Another command owns the {name} lock; waiting up to {wait_seconds:g}s.", flush=True)
                queued = True
            time.sleep(min(poll_seconds, remaining))
    if queued:
        print(f"The {name} lock taken after {time.monotonic() - start:.1f}s.", flush=True)


def check_ui_categories():
    """Keep a new standalone Compose test out of the fast group unless explicitly categorized."""
    for source in (ROOT / "shared/src/jvmTest").rglob("*.kt"):
        body = source.read_text()
        if re.search(r"\b(?:runSkikoComposeUiTest|runDesktopComposeUiTest|runComposeUiTest|createComposeRule)\b", body):
            inherited = re.search(r":\s*FlowTest\s*\(", body)
            if not inherited and "UiTests::class" not in body:
                raise SystemExit(f"Compose test has no UiTests category: {source}. Annotate it or inherit FlowTest before running tests.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("group", choices=TASKS)
    parser.add_argument("--tests", action="append", help="JUnit class or method filter, repeated for several of the chosen group; this is a scoped result")
    parser.add_argument("--fresh", action="store_true", help="Execute the chosen test task again")
    parser.add_argument("--timeout", type=int, help="Seconds; defaults to 300 for fast, 1200 for UI/full")
    parser.add_argument("--wait-lock", type=float, default=0,
                        help=f"Seconds to queue behind another test command that owns the runner lock, 0 to {MAX_LOCK_WAIT_SECONDS}; 0 fails at once")
    args = parser.parse_args()
    timeout = args.timeout if args.timeout is not None else (300 if args.group == "fast" else 1200)
    if timeout <= 0:
        parser.error("--timeout must be positive")
    if not 0 <= args.wait_lock <= MAX_LOCK_WAIT_SECONDS:
        parser.error(f"--wait-lock must be between 0 and {MAX_LOCK_WAIT_SECONDS}")
    check_ui_categories()

    private = ROOT / ".gradle/test-runner-home"
    private.mkdir(parents=True, exist_ok=True)
    with (private / "run.lock").open("w") as lock, open(BUILD_LOCK, "a") as build_lock:
        queued_at = time.monotonic()
        take_lock(lock, args.wait_lock, "test-runner")
        take_lock(build_lock, max(0.0, args.wait_lock - (time.monotonic() - queued_at)), "build", BUILD_LOCK_POLL_SECONDS)
        available = available_memory_mib()
        if available < 4096:
            raise SystemExit(f"RAM guard: {available} MiB available; need 4096 MiB before starting Gradle. No build started.")
        env = dict(os.environ)
        shared_home = Path(env.get("GRADLE_USER_HOME", Path.home() / ".gradle"))
        for name in ("caches", "wrapper", "jdks"):
            destination = private / name
            source = shared_home / name
            if not destination.exists() and not destination.is_symlink() and source.exists():
                destination.symlink_to(source.resolve(), target_is_directory=True)
        env["GRADLE_USER_HOME"] = str(private)
        command = [str(ROOT / "gradlew"), "--console=plain", "--no-daemon", "--no-parallel", "--max-workers=1",
                   "-Dorg.gradle.jvmargs=-Xmx1536m -Dfile.encoding=UTF-8",
                   "-Pkotlin.compiler.execution.strategy=in-process",
                   f":shared:{TASKS[args.group]}"]
        for selected in args.tests or []:
            command += ["--tests", selected]
        if args.fresh:
            command.append("--rerun")
        logs = ROOT / "Scratch/Test_Runs"
        logs.mkdir(parents=True, exist_ok=True)
        stem = f"{time.strftime('%Y%m%d-%H%M%S')}-{args.group}-{uuid.uuid4().hex[:8]}"
        log = logs / f"{stem}.log"
        print(f"Running :shared:{TASKS[args.group]} with one Gradle worker, 1536 MiB daemon heap and 512 MiB test heap. Log: {log}", flush=True)
        start = time.monotonic()
        with log.open("w") as output, termination_requests() as received:
            process = subprocess.Popen(command, cwd=ROOT, env=env, stdout=output, stderr=subprocess.STDOUT, start_new_session=True)
            try:
                code = wait_for_run(process, timeout, received)
                if received:
                    raise RunLimit(f"Test run interrupted by {signal.Signals(received[0]).name}")
            except (RunLimit, KeyboardInterrupt) as interrupted:
                # A run that stood still for its whole time limit leaves the thread dump of its test worker beside the log, taken before the run is stopped. The dump must never keep the run from being stopped.
                dumped = ""
                if isinstance(interrupted, RunLimit) and "exceeded" in str(interrupted):
                    try:
                        dumped = " " + dump_test_workers(process.pid, logs / f"{stem}.threads.txt")
                    except (OSError, subprocess.SubprocessError) as problem:
                        dumped = f" The thread dump of the test worker failed: {problem}."
                reason = str(interrupted) if isinstance(interrupted, RunLimit) else "Test run interrupted"
                code = 128 + received[0] if received else 1
                try:
                    stop_owned_run(process, env, output)
                except (OSError, subprocess.SubprocessError) as problem:
                    reason += f". Cleanup failed: {problem}"
                result = {"group": args.group, "filter": args.tests, "fresh": args.fresh, "exit_code": code,
                          "outcome": "INTERRUPTED", "reason": reason, "log": str(log),
                          "seconds": round(time.monotonic() - start, 3)}
                (logs / f"{stem}.json").write_text(json.dumps(result, indent=2) + "\n")
                print(f"{reason}. See {log}. This is not a passing result.{dumped}", flush=True)
                raise SystemExit(code)
        body = log.read_text(errors="replace")
        outcomes = dict(re.findall(r"^> Task (:\S+)(?: (UP-TO-DATE|FROM-CACHE|NO-SOURCE|SKIPPED|FAILED))?", body, re.M))
        task = f":shared:{TASKS[args.group]}"
        outcome = outcomes.get(task)
        if outcome == "":
            outcome = "EXECUTED" if code == 0 else "INCOMPLETE"
        result = {"group": args.group, "filter": args.tests, "fresh": args.fresh, "exit_code": code, "command": command,
                  "seconds": round(time.monotonic() - start, 3), "outcome": outcome,
                  "configuration_reused": "Reusing configuration cache" in body, "log": str(log)}
        if code == 0:
            reports = ROOT / "shared/build/test-results" / TASKS[args.group]
            suites = []
            for path in reports.glob("TEST-*.xml"):
                suite = ET.parse(path).getroot()
                if not {"tests", "failures", "errors"}.issubset(suite.attrib):
                    raise SystemExit(f"JUnit report lacks required result counters: {path}")
                suites.append(suite)
            result["tests"] = sum(int(suite.attrib["tests"]) for suite in suites)
            result["failures"] = sum(int(suite.attrib["failures"]) + int(suite.attrib["errors"]) for suite in suites)
            if not suites or result["tests"] == 0 or result["failures"] or result["outcome"] in (None, "SKIPPED", "NO-SOURCE", "FAILED"):
                raise SystemExit(f"Gradle returned success without valid passing reports for {task}. See {log}.")
            if args.fresh and outcome != "EXECUTED":
                raise SystemExit(f"Fresh execution was requested but {task} reported {outcome}. See {log}.")
        (logs / f"{stem}.json").write_text(json.dumps(result, indent=2) + "\n")
        # Assertion details can contain imported text. Summarize counts only and preserve diagnostics in the log.
        print(json.dumps(result, indent=2), flush=True)
        raise SystemExit(code)


if __name__ == "__main__":
    main()
