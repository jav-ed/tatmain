"""Shared prototype paths, immutable upstream identity, and quiet subprocess execution."""
import hashlib
import importlib.util
import os
from pathlib import Path
import subprocess
import sys

HERE = Path(__file__).resolve().parents[1]
REPO = HERE.parents[2]
REVISION = "731937cf5231e3e9ebbb858b94f65f9469b0f494"
ROOT = REPO / "Scratch/Investigation/Milli_Prototype"
RUST = HERE / "Rust"
sys.path.insert(0, str(REPO / ".agents/skills/app-skills/Code"))
from machine import SDK, ADB  # noqa: E402

sys.path.insert(0, str(REPO / "Code/Development/Search_Profiling"))
spec = importlib.util.spec_from_file_location("search_profile_tools", REPO / "Code/Development/Search_Profiling/run.py")
profile = importlib.util.module_from_spec(spec)
spec.loader.exec_module(profile)


def sha(path):
    with Path(path).open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def run(command, *, log=None, env=None, timeout=3600):
    if log is None:
        return subprocess.run(list(map(str, command)), env=env, check=True, stdin=subprocess.DEVNULL, capture_output=True, text=True, timeout=timeout)
    with Path(log).open("w") as stream:
        result = subprocess.run(list(map(str, command)), env=env, stdin=subprocess.DEVNULL, stdout=stream, stderr=subprocess.STDOUT, timeout=timeout)
    if result.returncode:
        raise RuntimeError(f"Command failed, exit={result.returncode}; inspect {log}")


def verify_reference():
    reference = REPO / "Repos/meilisearch"
    if not reference.is_dir():
        raise RuntimeError(f"Missing Repos/meilisearch; recreate the pinned clone ({REVISION}) with the commands in Project_Manag/Docs/Setup/repos_List.md")
    found = run(["git", "-C", reference, "rev-parse", "HEAD"]).stdout.strip()
    dirty = run(["git", "-C", reference, "status", "--porcelain"]).stdout.strip()
    if found != REVISION or dirty:
        raise RuntimeError(f"Milli reference must be clean and pinned at {REVISION}; actual={found}, dirty={bool(dirty)}")


def runtime_env():
    env = dict(os.environ)
    env.update(CARGO_TARGET_DIR=str(ROOT / "target"), CARGO_BUILD_JOBS="2")
    return env
