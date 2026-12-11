"""Actual HTTP delivery to a separate installed app, followed by an offline process restart."""
import functools
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
import json
from pathlib import Path
import shutil
import subprocess
import threading
import time

from context import ROOT, HERE, REPO, BASE, SDK, ADB, AVD, PACKAGE, BUILD_LOCK, acquire_build_lock, read, write, run, sha, verify_base
from android import wifi, wifi_enabled


def create_avd():
    marker = ROOT / "owned-avd.json"
    manager = Path(SDK) / "cmdline-tools/latest/bin/avdmanager"
    home_ini = Path.home() / f".android/avd/{AVD}.ini"
    folder = ROOT / "Avd"
    if home_ini.exists():
        if not marker.exists() or read(marker) != {"name": AVD, "path": str(folder)}:
            raise RuntimeError("AVD already exists without this probe's ownership marker; refusing to reuse it")
        return
    if folder.exists():
        raise RuntimeError("Unregistered probe AVD directory exists; inspect it before retrying")
    ROOT.mkdir(parents=True, exist_ok=True)
    run([manager, "create", "avd", "--name", AVD, "--package", "system-images;android-34;google_apis;x86_64",
         "--device", "pixel_7", "--path", folder], log=ROOT / "create-avd.log", timeout=120)
    config = folder / "config.ini"
    lines = config.read_text().splitlines()
    values = {"disk.dataPartition.size": "8G", "hw.ramSize": "1536", "hw.cpu.ncore": "2"}
    lines = [line for line in lines if line.split("=", 1)[0].strip() not in values]
    config.write_text("\n".join([*lines, *(f"{key}={value}" for key, value in values.items())]) + "\n")
    write(marker, {"name": AVD, "path": str(folder)})
    print(f"Created owned {AVD} API 34 non-Play AVD with a separate data partition")


def device(serial):
    if not serial.startswith("emulator-") or not (ROOT / "owned-avd.json").is_file():
        raise RuntimeError("Explicit probe-owned emulator serial/marker required")
    adb = [ADB, "-s", serial]
    names = run(adb + ["emu", "avd", "name"]).stdout.splitlines()
    if len(names) != 2 or names[-1] != "OK" or not names[0]:
        raise RuntimeError(f"Cannot establish delivery AVD ownership for {serial}: incomplete name/OK reply. Wait for boot/shutdown to settle and retry; no device was changed")
    name = names[0]
    abi = run(adb + ["shell", "getprop", "ro.product.cpu.abi"]).stdout.strip()
    if name != AVD or abi != "x86_64":
        raise RuntimeError(f"Unexpected delivery AVD or ABI: {name}/{abi}")
    return adb


def start_avd(wait_seconds=60):
    create_avd()
    with open(BUILD_LOCK, "a") as lock:
        acquire_build_lock(lock, wait_seconds)
        devices = [line.split()[0] for line in run([ADB, "devices"]).stdout.splitlines()[1:] if line.startswith("emulator-")]
        if devices:
            if len(devices) != 1:
                raise RuntimeError("More than one emulator is running; inspect ownership")
            device(devices[0]); print(devices[0]); return
        with (ROOT / "emulator.log").open("w") as log:
            subprocess.Popen([str(Path(SDK) / "emulator/emulator"), "-avd", AVD, "-no-window", "-gpu", "swiftshader_indirect",
                              "-no-snapshot", "-no-audio", "-no-boot-anim"], stdin=subprocess.DEVNULL, stdout=log, stderr=subprocess.STDOUT, start_new_session=True)
        deadline = time.monotonic() + 420
        while time.monotonic() < deadline:
            devices = [line.split()[0] for line in run([ADB, "devices"]).stdout.splitlines()[1:] if line.startswith("emulator-") and line.endswith("device")]
            if len(devices) == 1 and run([ADB, "-s", devices[0], "shell", "getprop", "sys.boot_completed"]).stdout.strip() == "1":
                device(devices[0]); print(f"Booted delivery probe: {devices[0]}"); return
            time.sleep(3)
        raise RuntimeError("Probe AVD boot timed out; inspect its log")


def probe(adb, action, *, output=ROOT, **arguments):
    run(adb + ["shell", "am", "force-stop", PACKAGE])
    command = adb + ["shell", "am", "instrument", "-w", "-r", "-e", "action", action]
    for key, value in arguments.items():
        command += ["-e", key, str(value)]
    transcript = run(command + [f"{PACKAGE}/quran.delivery.Probe"], timeout=600).stdout
    rows = [line.removeprefix("INSTRUMENTATION_RESULT: proof=") for line in transcript.splitlines() if line.startswith("INSTRUMENTATION_RESULT: proof=")]
    if len(rows) != 1:
        (output / "unexpected-instrumentation.log").write_text(transcript)
        raise RuntimeError("Probe did not return one redacted report; inspect unexpected-instrumentation.log")
    result = json.loads(rows[0])
    write(output / f"step-{action}{'-' + arguments['expected'] if 'expected' in arguments else ''}.json", result)
    if not result.get("ok"):
        raise RuntimeError(f"Installed probe failed: {result}")
    print(f"Verified app-sandbox action: {action}", flush=True)
    return result


def installed(adb):
    # API 34 pm path returns exit 1 for an absent package; absence is expected before this proof.
    return f"package:{PACKAGE}" in run(adb + ["shell", "pm", "list", "packages", PACKAGE]).stdout.splitlines()


class PackServer(SimpleHTTPRequestHandler):
    def log_message(self, *_):
        pass

    def copyfile(self, source, outputfile):
        count = 0
        while block := source.read(65536):
            outputfile.write(block); count += len(block)
        self.server.transfers.append({"path": self.path, "bytes": count})


def prove(serial):
    verify_base(BASE)
    build = read(ROOT / "apk-build.json")
    apk = ROOT / "Apk/probe.apk"
    apk_sources = {path: digest for path, digest in build["source_sha256"].items() if "/Android/" in path}
    if sha(apk) != build["apk_sha256"] or any(sha(REPO / path) != digest for path, digest in apk_sources.items()):
        raise RuntimeError("Delivery APK or its sources changed; rebuild before proof")
    pack = read(ROOT / "pack-build.json")
    if build["public_key_sha256"] != pack["public_key_sha256"] or sha(ROOT / "Serve/good/manifest.json") != pack["manifest_sha256"]:
        raise RuntimeError("Pack/APK trust inputs differ")
    adb = device(serial)
    if installed(adb):
        raise RuntimeError("Probe is already installed; use the explicit cleanup command before a fresh proof")
    run(adb + ["install", "--no-streaming", apk], log=ROOT / "install-apk.log", timeout=180)
    original_airplane = run(adb + ["shell", "cmd", "connectivity", "airplane-mode"]).stdout.strip()
    if original_airplane not in ("enabled", "disabled"):
        raise RuntimeError("Unrecognised airplane state; refusing connectivity changes")
    original_wifi = wifi_enabled(adb)
    server = ThreadingHTTPServer(("127.0.0.1", 0), functools.partial(PackServer, directory=str(ROOT / "Serve")))
    server.transfers = []
    server.daemon_threads = True
    thread = threading.Thread(target=server.serve_forever, daemon=True); thread.start()
    port = server.server_address[1]
    reverse = f"tcp:{port}"
    run(adb + ["reverse", reverse, reverse])
    evidence = {"date": "2026-10-27", "avd": AVD, "abi": "x86_64", "android_api": int(run(adb + ["shell", "getprop", "ro.build.version.sdk"]).stdout),
                "android_release": run(adb + ["shell", "getprop", "ro.build.version.release"]).stdout.strip(), "steps": [],
                "proof_source_sha256": {str(path.relative_to(REPO)): sha(path) for path in [HERE / "run.py", *sorted((HERE / "Tools").glob("*.py"))]}}
    server_stopped = False
    try:
        evidence["steps"].append(probe(adb, "missing"))
        url = f"http://127.0.0.1:{port}"
        for variant, expected in (("bad-signature", "SIGNATURE"), ("bad-payload", "PAYLOAD_HASH")):
            evidence["steps"].append(probe(adb, "reject", url=f"{url}/{variant}", expected=expected))
        evidence["steps"].append(probe(adb, "install", url=f"{url}/good"))
        evidence["steps"].append(probe(adb, "native"))
        evidence["http_transfers"] = list(server.transfers)
        if not any(item["path"] == "/good/libtatmain_milli_delivery.so" and item["bytes"] > 10000000 for item in server.transfers):
            raise RuntimeError("HTTP server did not actually transmit the native engine")
        server.shutdown(); thread.join(timeout=5); server.server_close(); server_stopped = True
        run(adb + ["reverse", "--remove", reverse])
        run(adb + ["shell", "cmd", "connectivity", "airplane-mode", "enable"])
        wifi(adb, False)
        if run(adb + ["shell", "cmd", "connectivity", "airplane-mode"]).stdout.strip() != "enabled":
            raise RuntimeError("Airplane mode did not enable")
        offline = probe(adb, "offline"); evidence["steps"].append(offline)
        previous = next(step for step in evidence["steps"] if step["action"] == "native")
        if previous["pid"] == offline["pid"] or previous["details"]["cases"] != offline["details"]["cases"]:
            raise RuntimeError("Offline proof must use a new process and reproduce all native cases")
        evidence["offline_conditions"] = {"server_stopped": True, "adb_reverse_removed": True, "airplane": "enabled", "wifi": "disabled", "app_active_network": False}
        evidence["installed_pack_allocated_bytes"] = int(run(adb + ["shell", "run-as", PACKAGE, "du", "-sk", "files/packs/v1"]).stdout.split()[0]) * 1024
        evidence["steps"].append(probe(adb, "kotlin"))
        evidence["steps"].append(probe(adb, "remove"))
        evidence["steps"].append(probe(adb, "stale"))
        evidence["steps"].append(probe(adb, "kotlin"))
        evidence["complete"] = True
    finally:
        if not server_stopped:
            server.shutdown(); thread.join(timeout=5); server.server_close()
            run(adb + ["reverse", "--remove", reverse])
        try:
            run(adb + ["shell", "cmd", "connectivity", "airplane-mode", "enable" if original_airplane == "enabled" else "disable"])
            if run(adb + ["shell", "cmd", "connectivity", "airplane-mode"]).stdout.strip() != original_airplane:
                raise RuntimeError("Probe original airplane state was not restored")
        finally:
            wifi(adb, original_wifi)
        evidence["connectivity_restored"] = True
        write(ROOT / "device-proof.json", evidence)
    verify_base(BASE)
    print("Actual app-private native download, offline restart, explicit Kotlin selection and removal proved")


def cleanup(serial, stop):
    adb = device(serial)
    run(adb + ["shell", "am", "force-stop", PACKAGE])
    if installed(adb):
        run(adb + ["uninstall", PACKAGE])
    if stop:
        run(adb + ["emu", "kill"])
    print("Removed only the separate probe APK/data" + (" and stopped its owned AVD" if stop else ""))


def archive():
    evidence = read(ROOT / "device-proof.json")
    if not evidence.get("complete") or not evidence.get("connectivity_restored"):
        raise RuntimeError("Refusing to archive an incomplete delivery proof as successful")
    destination = REPO / "Project_Manag/Docs/Investigation/Rust_Delivery/native_Pack_2026-10-27.json"
    write(destination, {"schema": 1, "device": evidence, "apk": read(ROOT / "apk-build.json"), "pack": read(ROOT / "pack-build.json"),
          "native": read(ROOT / "build-x86_64-linux-android.json"), "upstream_core_evidence": "../Search/milli_Prototype_2026-10-27.json"})
    print(f"Archived numeric/source-hash evidence: {destination.relative_to(REPO)}")
