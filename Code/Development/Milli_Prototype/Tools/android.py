"""Stage only the standalone harness, rebuild a device-native index, and compare through real JNI."""
import json
from pathlib import Path
import time

from environment import ADB, ROOT, SDK, profile as production, run, sha
from native import NDK_VERSION, binary, library
from prepare import verify

REMOTE = "/data/local/tmp/tatmain-milli-prototype"
TARGET = "x86_64-linux-android"


def dex(output):
    verify(output)
    build = json.loads((output / "comparison-build.json").read_text())
    android_jars = [path for path in (Path(SDK) / "platforms").glob("android-37*/android.jar") if path.is_file()]
    if len(android_jars) != 1:
        raise RuntimeError("Expected one installed API 37 android.jar")
    directory = output / "dex"
    directory.mkdir(exist_ok=True)
    run([Path(SDK) / "build-tools/36.0.0/d8", "--release", "--min-api", "24", "--lib", android_jars[0], "--output", directory,
         output / "comparison.jar", output / "Base/profile.jar", *build["runtime"]], log=output / "dex.log", timeout=240)
    if len(list(directory.glob("*.dex"))) != 1:
        raise RuntimeError("Expected one dex file; inspect D8 output before running")
    print("Prepared one standalone Android comparison dex")


def device(serial):
    if not serial.startswith("emulator-"):
        raise RuntimeError("An explicit owned emulator serial is required")
    adb = [ADB, "-s", serial]
    name = run(adb + ["emu", "avd", "name"]).stdout.splitlines()[0]
    abi = run(adb + ["shell", "getprop", "ro.product.cpu.abi"]).stdout.strip()
    if name != "Pixel_8a" or abi != "x86_64":
        raise RuntimeError(f"Refusing prototype staging on unexpected AVD/ABI: {name}/{abi}")
    return adb


def wifi_enabled(adb):
    status = run(adb + ["shell", "cmd", "wifi", "status"]).stdout.splitlines()[0].strip().lower()
    if status not in ("wifi is enabled", "wifi is disabled"):
        raise RuntimeError("Unknown owned-AVD WiFi status; inspect before changing connectivity")
    return status.endswith("enabled")


def wifi(adb, enabled):
    run(adb + ["shell", "svc", "wifi", "enable" if enabled else "disable"])
    deadline = time.monotonic() + 10
    while wifi_enabled(adb) != enabled:
        if time.monotonic() >= deadline:
            raise RuntimeError(f"Owned-AVD WiFi did not reach requested state: enabled={enabled}")
        time.sleep(0.2)


def profile_android(output, serial, samples, rounds):
    verify(output)
    adb = device(serial)
    existing = run(adb + ["shell", f"if [ -e {REMOTE}/index ]; then echo exists; else echo absent; fi"]).stdout.strip()
    if existing != "absent":
        raise RuntimeError("Prototype index already exists on the owned AVD; use cleanup before a fresh comparison")
    for path in (binary(TARGET), library(TARGET), output / "dex/classes.dex"):
        if not path.is_file():
            raise RuntimeError(f"Required Android artifact missing: {path}")
    run(adb + ["shell", "mkdir", "-p", REMOTE])
    for path in (binary(TARGET), library(TARGET), output / "metadata.json", output / "documents.jsonl", output / "dex/classes.dex", output / "Base/corpus"):
        run(adb + ["push", path, REMOTE], timeout=180)
    cxx = Path(SDK) / f"ndk/{NDK_VERSION}/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/x86_64-linux-android/libc++_shared.so"
    if not cxx.is_file():
        raise RuntimeError("The selected NDK's Android C++ runtime is missing")
    run(adb + ["push", cxx, REMOTE])
    for path in (binary(TARGET), library(TARGET), cxx, output / "dex/classes.dex", output / "metadata.json", output / "documents.jsonl"):
        uploaded = run(adb + ["shell", "sha256sum", f"{REMOTE}/{path.name}"]).stdout.split()[0]
        if uploaded != sha(path):
            raise RuntimeError(f"Owned-AVD artifact differs after upload: {path.name}")
    executable = f"{REMOTE}/{binary(TARGET).name}"
    run(adb + ["shell", "chmod", "700", executable])
    # Disable radio connectivity only on this explicitly owned disposable AVD, and restore its state.
    original_airplane = run(adb + ["shell", "cmd", "connectivity", "airplane-mode"]).stdout.strip()
    if original_airplane not in ("enabled", "disabled"):
        raise RuntimeError(f"Unknown airplane state: {original_airplane}")
    original_wifi = wifi_enabled(adb)
    evidence = {"network": "owned AVD airplane mode enabled and WiFi disabled", "original_airplane": original_airplane, "original_wifi": original_wifi,
                "rounds": rounds, "samples_per_case": samples, "native_sha256": sha(binary(TARGET)), "library_sha256": sha(library(TARGET)),
                "library_bytes": library(TARGET).stat().st_size, "cxx_runtime_bytes": cxx.stat().st_size,
                "android_api": int(run(adb + ["shell", "getprop", "ro.build.version.sdk"]).stdout.strip()),
                "android_release": run(adb + ["shell", "getprop", "ro.build.version.release"]).stdout.strip(),
                "abi": "x86_64", "avd": "Pixel_8a", "runs": []}
    try:
        run(adb + ["shell", "cmd", "connectivity", "airplane-mode", "enable"])
        if run(adb + ["shell", "cmd", "connectivity", "airplane-mode"]).stdout.strip() != "enabled":
            raise RuntimeError("Airplane mode did not enable")
        wifi(adb, False)
        metadata = json.loads((output / "metadata.json").read_text())
        shell = f"LD_LIBRARY_PATH={REMOTE} {executable} build {REMOTE}/documents.jsonl {REMOTE}/index {metadata['data_sha256']}"
        run(adb + ["shell", shell], log=output / "android-index-build.jsonl", timeout=600)
        evidence["index_allocated_bytes"] = int(run(adb + ["shell", "du", "-sk", f"{REMOTE}/index"]).stdout.split()[0]) * 1024
        for round_no in range(rounds):
            backends = ["kotlin", "strict", "ranked"] if round_no % 2 == 0 else ["ranked", "strict", "kotlin"]
            for backend in backends:
                name = f"android-{round_no}-{backend}"
                config = {"corpus": f"{REMOTE}/corpus", "metadata": f"{REMOTE}/metadata.json", "backend": backend,
                          "samples": samples, "library": f"{REMOTE}/{library(TARGET).name}", "index": f"{REMOTE}/index"}
                path = output / f"{name}-config.json"
                path.write_text(json.dumps(config, indent=2) + "\n")
                run(adb + ["push", path, f"{REMOTE}/config.json"])
                command = f"LD_LIBRARY_PATH={REMOTE} CLASSPATH={REMOTE}/classes.dex app_process /system/bin quran.milli.PrototypeMain bench {REMOTE}/config.json"
                run(adb + ["shell", command], log=output / f"{name}.jsonl", timeout=900)
                evidence["runs"].append({"name": name, "backend": backend})
                print(f"Completed {name}", flush=True)
    finally:
        try:
            run(adb + ["shell", "cmd", "connectivity", "airplane-mode", "enable" if original_airplane == "enabled" else "disable"])
            if run(adb + ["shell", "cmd", "connectivity", "airplane-mode"]).stdout.strip() != original_airplane:
                raise RuntimeError("Original airplane mode was not restored")
        finally:
            wifi(adb, original_wifi)
        evidence["connectivity_restored"] = True
    (output / "android-environment.json").write_text(json.dumps(evidence, indent=2) + "\n")
    verify(output)


def cleanup(serial):
    run(device(serial) + ["shell", "rm", "-rf", REMOTE])
    print("Removed only the dedicated milli prototype folder from the owned AVD")
