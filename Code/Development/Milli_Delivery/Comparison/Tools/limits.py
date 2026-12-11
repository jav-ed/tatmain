"""Bound the separate Linux utility build without claiming the Android build/device slot."""
import os
from pathlib import Path
import subprocess
import sys

from common import HERE, OUT, run, write


def limited(arguments, label, timeout):
    available = next(int(line.split()[1]) // 1024 for line in Path("/proc/meminfo").read_text().splitlines() if line.startswith("MemAvailable:"))
    if available < 4096:
        raise RuntimeError(f"Bounded host utility needs 4096 MiB available; found {available}")
    unit = f"tatmain-compressor-{label}-{os.getpid()}"
    command = ["systemd-run", "--user", "--scope", "--quiet", f"--unit={unit}", "--property=MemoryMax=1536M",
               "--property=MemorySwapMax=0", "--property=CPUQuota=100%", "--property=CPUWeight=1", "--property=IOWeight=1",
               "nice", "-n", "19", sys.executable, HERE / "run.py", *arguments, "--within-host-scope"]
    try:
        run(command, log=OUT / f"host-{label}.log", timeout=timeout)
    except BaseException:
        # Only this invocation's transient scope may be stopped on interruption/timeout.
        subprocess.run(["systemctl", "--user", "stop", unit + ".scope"], capture_output=True, timeout=30)
        raise
    print(f"Completed isolated {label}: one CPU, 1536 MiB hard cap, low priority; Android session untouched", flush=True)


def snapshot(label):
    rows = Path("/proc/self/cgroup").read_text().splitlines()
    unified = [line.split(":", 2)[2] for line in rows if line.startswith("0::")]
    if len(unified) != 1: raise RuntimeError("Unified cgroup accounting is required for host-only validation")
    folder = Path("/sys/fs/cgroup") / unified[0].lstrip("/")
    memory = (folder / "memory.max").read_text().strip()
    quota, period = (folder / "cpu.max").read_text().split()
    if memory == "max" or int(memory) > 1536 * 1024**2 or quota == "max" or int(quota) > int(period):
        raise RuntimeError("Host utility is not inside the required hard CPU/memory scope")
    result = {"memory_max_bytes": int(memory), "memory_peak_bytes": int((folder / "memory.peak").read_text()),
              "swap_max": (folder / "memory.swap.max").read_text().strip(), "cpu_quota": int(quota), "cpu_period": int(period),
              "nice": os.getpriority(os.PRIO_PROCESS, 0), "cgroup": unified[0]}
    write(OUT / f"host-{label}-limits.json", result)
    return result
