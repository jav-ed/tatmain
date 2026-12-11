"""Drive only the owned decoder hosts and AVD; alternate timing order and isolate memory passes."""
import json
from pathlib import Path
import shlex
import subprocess

from common import HERE, OUT, REPO, OPT, PREFIX, KINDS, inputs, read, write, run, sha
from device import device, start_avd


def installed(adb):
    rows = run(adb + ["shell", "pm", "list", "packages", PREFIX]).stdout.splitlines()
    return {row.removeprefix("package:") for row in rows if row.startswith("package:")}


def action(adb, codec, operation, label, mode="write"):
    package = f"{PREFIX}.{codec}"
    run(adb + ["shell", "am", "force-stop", package])
    result = run(adb + ["shell", "am", "instrument", "-w", "-r", "-e", "codec", codec, "-e", "action", operation,
                        "-e", "mode", mode, f"{package}/quran.codecs.Probe"], timeout=600).stdout
    rows = [line.removeprefix("INSTRUMENTATION_RESULT: proof=") for line in result.splitlines() if line.startswith("INSTRUMENTATION_RESULT: proof=")]
    if len(rows) != 1:
        (OUT / "unexpected.log").write_text(result)
        raise RuntimeError("Decoder host did not return one numeric report; inspect Codecs/unexpected.log")
    report = json.loads(rows[0])
    write(OUT / "Results" / f"{label}.json", report)
    if not report.get("ok"):
        raise RuntimeError(f"Decoder component rejected {codec}/{operation}: {report}")
    print(f"Completed {label}", flush=True)
    return report


def stage(adb, codec, rows):
    package = f"{PREFIX}.{codec}"
    run(adb + ["shell", "run-as", package, "mkdir", "-p", "files/inputs"])
    for row in rows:
        if row["codec"] != codec: continue
        command = shlex.join(["run-as", package, "sh", "-c", f"cat > {shlex.quote('files/inputs/' + row['name'])}"])
        with (OPT / "Codecs" / codec / row["name"]).open("rb") as source:
            result = subprocess.run(adb + ["shell", command], stdin=source, stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=60)
        if result.returncode:
            raise RuntimeError(f"Could not stage verified {codec} fixture into the private probe UID")


def profile(serial):
    rows, build = inputs(), read(OUT / "build.json")
    for path, digest in build["source_sha256"].items():
        if "/Android/" in path and sha(REPO / path) != digest:
            raise RuntimeError("Android comparison source changed after compilation; rebuild")
    adb = device(serial)
    packages = {f"{PREFIX}.{codec}" for codec in KINDS}
    if packages & installed(adb):
        raise RuntimeError("A comparison package is already installed; explicit cleanup is required before a fresh run")
    evidence = {"date": "2026-10-27", "abi": "x86_64", "android_api": int(run(adb + ["shell", "getprop", "ro.build.version.sdk"]).stdout),
                "avd": "Tatmain_Milli_Packs", "build": build, "timings": [], "memory": [],
                "proof_source_sha256": {str(path.relative_to(REPO)): sha(path) for path in sorted(HERE.rglob("*")) if path.suffix in (".py", ".java")}}
    owned = []
    try:
        for codec in KINDS:
            record = build["variants"][codec]["r8"]["x86_64"]
            if sha(record["path"]) != record["sha256"]:
                raise RuntimeError("Comparison APK changed after recorded packaging")
            run(adb + ["install", "--no-streaming", record["path"]], log=OUT / f"install-{codec}.log", timeout=120)
            owned.append(f"{PREFIX}.{codec}"); write(OUT / "owned-packages.json", owned)
            stage(adb, codec, rows)
        evidence["baseline"] = action(adb, "baseline", "idle", "baseline")
        orders = [("xz", "brotli", "zstd"), ("brotli", "zstd", "xz"), ("zstd", "xz", "brotli")]
        for round_number, order in enumerate(orders):
            for mode in ("discard", "write"):
                for codec in order:
                    report = action(adb, codec, "timing", f"timing-{round_number}-{mode}-{codec}", mode)
                    evidence["timings"].append({"round": round_number, "mode": mode, **report})
                    write(OUT / "profile.json", evidence)
        for round_number, order in enumerate(orders):
            for codec in order:
                report = action(adb, codec, "memory", f"memory-{round_number}-{codec}")
                evidence["memory"].append({"round": round_number, **report})
                write(OUT / "profile.json", evidence)
        if len({row["pid"] for row in evidence["timings"] + evidence["memory"]}) != 27:
            raise RuntimeError("Every timing and memory pass must use a fresh process")
        evidence["complete"] = True
    finally:
        errors = []
        for package in owned:
            try:
                run(adb + ["uninstall", package], timeout=60)
            except BaseException as error:
                errors.append({"package": package, "class": type(error).__name__})
        evidence["cleanup_errors"] = errors
        evidence["packages_removed"] = not errors and not (packages & installed(adb))
        write(OUT / "profile.json", evidence)
        if errors or not evidence["packages_removed"]:
            raise RuntimeError("Comparison cleanup failed; inspect Codecs/profile.json and owned-packages.json")
    print("All decoder identities passed; isolated comparison packages/data removed", flush=True)


def cleanup(serial, stop):
    adb = device(serial)
    for package in read(OUT / "owned-packages.json"):
        if package not in {f"{PREFIX}.{codec}" for codec in KINDS}:
            raise RuntimeError("Unexpected package in ownership receipt")
        if package in installed(adb): run(adb + ["uninstall", package])
    if stop: run(adb + ["emu", "kill"])
    print("Comparison-owned packages removed" + ("; owned AVD stopped" if stop else ""), flush=True)
