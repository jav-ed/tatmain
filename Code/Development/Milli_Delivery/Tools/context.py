"""Reuse the verified milli toolchain and corpus workflow; isolate all delivery outputs in Scratch."""
import json
from contextlib import contextmanager
import time
from pathlib import Path
import sys

HERE = Path(__file__).resolve().parents[1]
REPO = HERE.parents[2]
CORE = REPO / "Code/Development/Milli_Prototype"
ROOT = REPO / "Scratch/Investigation/Milli_Delivery"
BASE = REPO / "Scratch/Investigation/Milli_Prototype/Bundled"
PACKAGE = "com.example.quran.millipacksprobe"
AVD = "Tatmain_Milli_Packs"

sys.path.insert(0, str(CORE / "Tools"))
from environment import SDK, ADB, run, sha, verify_reference  # noqa: E402
from native import android_env, NDK_VERSION  # noqa: E402
from prepare import verify as verify_base  # noqa: E402
sys.path.insert(0, str(REPO / ".agents/skills/app-skills/Code"))
from Build.bounded_gradle import BUILD_LOCK, acquire_build_lock, acquire_idle_slot  # noqa: E402


def read(path):
    return json.loads(Path(path).read_text())


def write(path, value):
    Path(path).parent.mkdir(parents=True, exist_ok=True)
    Path(path).write_text(json.dumps(value, indent=2) + "\n")


@contextmanager
def compilation_guard(wait_seconds=60):
    if getattr(compilation_guard, "active", False):
        yield
        return
    with open(BUILD_LOCK, "a") as lock:
        acquire_idle_slot(lock, 0, wait_seconds)
        devices = run([ADB, "devices"]).stdout.splitlines()[1:]
        if any(line.startswith("emulator-") for line in devices):
            raise RuntimeError("An emulator is running; wait for its owner to stop it before compiling the delivery probe")
        available = next(int(line.split()[1]) // 1024 for line in Path("/proc/meminfo").read_text().splitlines() if line.startswith("MemAvailable:"))
        if available < 4096:
            raise RuntimeError(f"Delivery build needs 4096 MiB available RAM; found {available}")
        compilation_guard.active = True
        try:
            yield
        finally:
            compilation_guard.active = False


def wait_for_idle(seconds):
    deadline = time.monotonic() + seconds
    announced = False
    while any(line.startswith("emulator-") for line in run([ADB, "devices"]).stdout.splitlines()[1:]):
        if time.monotonic() >= deadline:
            raise RuntimeError("Emulator is still in use by another operation; no build was started and no device stopped")
        if not announced:
            print(f"Waiting up to {seconds}s for an idle build window; leaving other chats' emulators alone", flush=True)
            announced = True
        time.sleep(3)
