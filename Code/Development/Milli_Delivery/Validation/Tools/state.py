"""Paths and supported targets for the physical ARM64/release validation."""
from pathlib import Path
import sys

HERE = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(HERE.parent / "Tools"))
from context import ROOT, REPO, BASE, SDK, ADB, NDK_VERSION, read, write, run, sha, verify_base, compilation_guard

OUT = ROOT / "Validation"
ARM = OUT / "arm64-release"
PRODUCT = OUT / "Product"
LLVM = Path(SDK) / f"ndk/{NDK_VERSION}/toolchains/llvm/prebuilt/linux-x86_64/bin"
BUILD_TOOLS = Path(SDK) / "build-tools/36.0.0"
TARGET = "aarch64-linux-android"
ABI = "arm64-v8a"


def inventory():
    power = []
    for folder in Path("/sys/class/power_supply").iterdir():
        row = {"name": folder.name}
        for field in ("type", "online", "capacity", "status"):
            path = folder / field
            if path.is_file(): row[field] = path.read_text().strip()
        power.append(row)
    devices = [line.split()[0] for line in run([ADB, "devices"]).stdout.splitlines()[1:] if line.endswith("\tdevice")]
    result = {"physical_devices": sum(not name.startswith("emulator-") for name in devices),
              "emulators": sum(name.startswith("emulator-") for name in devices), "power_supplies": power}
    write(OUT / "inventory.json", result)
    print(result, flush=True)
