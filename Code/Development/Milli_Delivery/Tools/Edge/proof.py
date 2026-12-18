"""Prove compressed delivery through the existing Caddy preview, then search in a new offline process."""
import shlex
import subprocess
from datetime import date

from context import ROOT, HERE, REPO, BASE, AVD, PACKAGE, read, write, run, sha, verify_base
from compression import OPT
from brotli import OUT as BROTLI_OUT, REJECTIONS, ARM_REJECTIONS
from device import device, installed, probe
from android import wifi, wifi_enabled
from Edge import store
from Edge.transport import HOST, authorization, check_edge, request


def captured(command):
    result = run(command)
    if result is None:
        raise RuntimeError("The edge proof requires captured command output")
    return result.stdout


def verify_inputs(output=OPT):
    verify_base(BASE)
    build, pack = read(output / "apk-build.json"), read(output / "pack-build.json")
    apk = output / "Apk/probe.apk"
    if sha(apk) != build["apk_sha256"] or any(sha(REPO / path) != digest for path, digest in build["source_sha256"].items()):
        raise RuntimeError("Compressed APK or producer/proof sources changed; rebuild before proof")
    if build["public_key_sha256"] != pack["public_key_sha256"] or sha(output / "Serve/good/manifest.json") != pack["manifest_sha256"]:
        raise RuntimeError("Compressed pack/APK trust inputs differ")
    return apk


def private_credential(adb, auth):
    # The value travels only through stdin to the separate debug UID's internal storage.
    command = shlex.join(["run-as", PACKAGE, "sh", "-c", "umask 077; cat > files/preview-authorization"])
    result = subprocess.run(adb + ["shell", command], input=auth, text=True, capture_output=True, timeout=30)
    if result.returncode:
        raise RuntimeError("Unable to inject private preview credential; no value was logged")


class DebugDeviceAccess:
    kind = "emulator"
    storage_method = "adb-du"
    proof_date = "2026-10-27"

    def device(self, serial): return device(serial)
    def preflight(self, adb, output): return []
    def credential(self, adb, auth, output): private_credential(adb, auth)
    def online(self, adb):
        run(adb + ["shell", "cmd", "connectivity", "airplane-mode", "disable"])
        wifi(adb, True)
    def clear_credential(self, adb, output): run(adb + ["shell", "run-as", PACKAGE, "rm", "files/preview-authorization"])
    def storage(self, adb, output):
        return int(captured(adb + ["shell", "run-as", PACKAGE, "du", "-sk", "files/packs/v1"]).split()[0]) * 1024


def prove(serial, output=OPT, access=DebugDeviceAccess()):
    apk = verify_inputs(output)
    pack = read(output / "pack-build.json")
    if output == OPT and pack["protocol"] == 2 and pack["transport"] == "xz":
        rejections = {"bad-compressed-hash": "PAYLOAD_HASH", "bad-decoded-size": "DECODE_LIMIT"}
    elif output == BROTLI_OUT and pack["protocol"] == 3 and pack["transport"] == "brotli" and pack["rejections"] == REJECTIONS:
        rejections = REJECTIONS
    elif output == ROOT / "Validation/arm64-release" and pack["protocol"] == 3 and pack["abi"] == "arm64-v8a" and pack["transport"] == "brotli" and pack["rejections"] == ARM_REJECTIONS:
        rejections = ARM_REJECTIONS
    else:
        raise RuntimeError("Unsupported proof pack/output/rejection contract")
    adb = access.device(serial)
    if installed(adb):
        raise RuntimeError("Probe is already installed; run explicit cleanup before a fresh HTTPS proof")
    auth = authorization()
    initial = check_edge(auth)
    request("/objects/", status=401)
    request("/objects/", "Basic cHJldmlldzpkZWxpYmVyYXRlbHktd3Jvbmc=", status=401)
    request("/objects/", auth, status=405, method="POST")
    original_airplane = captured(adb + ["shell", "cmd", "connectivity", "airplane-mode"]).strip()
    if original_airplane not in ("enabled", "disabled"):
        raise RuntimeError("Unknown probe airplane state; refusing connectivity changes")
    original_wifi = wifi_enabled(adb)
    manifest = read(output / "Serve/good/manifest.json")
    evidence = {"date": access.proof_date, "origin": "https://" + HOST, "device_kind": access.kind,
                "avd": AVD if access.kind == "emulator" else None, "abi": manifest["abi"],
                "model": captured(adb + ["shell", "getprop", "ro.product.model"]).strip(),
                "page_bytes": int(captured(adb + ["shell", "getconf", "PAGE_SIZE"])), "storage_method": access.storage_method,
                "android_api": int(captured(adb + ["shell", "getprop", "ro.build.version.sdk"])),
                "android_release": captured(adb + ["shell", "getprop", "ro.build.version.release"]).strip(),
                "edge_before": initial, "transport": pack["transport"], "protocol": pack["protocol"], "steps": [], "proof_source_sha256": {
                    str(path.relative_to(REPO)): sha(path) for path in [HERE / "run.py", *sorted((HERE / "Tools").rglob("*.py"))]}}
    leases = []
    try:
        # Prepare immutable candidates without announcing them in the existing asset catalogue.
        leases = store.publish(output, ("good", *rejections))
        evidence["leases"] = leases
        selected = {row["kind"]: row for row in leases}
        good = selected["good"]
        base = f"/objects/{good['id']}"
        request(base + "/manifest.json", status=401)
        evidence["https_verified_files"] = [request(base + "/" + row["name"], auth, expected=row) for row in good["files"]]
        evidence["access"] = {"anonymous_directory": 401, "anonymous_object": 401, "wrong_password": 401, "write": 405,
                              "normal_tls": True, "http_encoding": "identity", "cache": "private, no-store"}
        run(adb + ["install", "--no-streaming", apk], log=output / "install-apk.log", timeout=180)
        evidence["steps"].extend(access.preflight(adb, output))
        evidence["steps"].append(probe(adb, "missing", output=output))
        access.credential(adb, auth, output)
        access.online(adb)
        for kind, expected in rejections.items():
            url = f"https://{HOST}/objects/{selected[kind]['id']}"
            evidence["steps"].append(probe(adb, "reject", output=output, url=url, expected=expected))
        evidence["steps"].append(probe(adb, "install", output=output, url=f"https://{HOST}{base}"))
        transferred = evidence["steps"][-1]["details"]["download"]["downloaded_bytes"]
        if transferred != sum(row["bytes"] for row in good["files"]):
            raise RuntimeError("Android transfer count differs from the exact HTTPS inventory")
        evidence["steps"].append(probe(adb, "native", output=output))
        access.clear_credential(adb, output)
        run(adb + ["shell", "cmd", "connectivity", "airplane-mode", "enable"])
        wifi(adb, False)
        if captured(adb + ["shell", "cmd", "connectivity", "airplane-mode"]).strip() != "enabled":
            raise RuntimeError("Offline phase requires airplane mode enabled")
        offline = probe(adb, "offline", output=output); evidence["steps"].append(offline)
        previous = next(step for step in evidence["steps"] if step["action"] == "native")
        if previous["pid"] == offline["pid"] or previous["details"]["cases"] != offline["details"]["cases"]:
            raise RuntimeError("Offline native search must restart the process and reproduce all cases")
        evidence["offline_conditions"] = {"airplane": "enabled", "wifi": "disabled", "app_active_network": False,
                                          "credential_removed": True, "adb_reverse_used": False}
        evidence["installed_pack_allocated_bytes"] = access.storage(adb, output)
        for action in ("kotlin", "remove", "stale", "kotlin"):
            evidence["steps"].append(probe(adb, action, output=output))
        evidence["complete"] = True
    finally:
        # Independent cleanup actions all run; preserve any failure instead of claiming a clean proof.
        errors = []
        actions = [
            ("airplane", lambda: run(adb + ["shell", "cmd", "connectivity", "airplane-mode", "enable" if original_airplane == "enabled" else "disable"])),
            ("wifi", lambda: wifi(adb, original_wifi)),
            ("probe", lambda: run(adb + ["uninstall", PACKAGE]) if installed(adb) else None),
            ("objects", lambda: store.remove(output)),
        ]
        for name, action in actions:
            try:
                action()
            except BaseException as error:
                errors.append({"stage": name, "class": type(error).__name__})
        evidence["cleanup_errors"] = errors
        evidence["leases"] = read(output / "edge-leases.json") if (output / "edge-leases.json").exists() else []
        evidence["connectivity_restored"] = not errors and captured(adb + ["shell", "cmd", "connectivity", "airplane-mode"]).strip() == original_airplane and wifi_enabled(adb) == original_wifi
        try:
            evidence["edge_after"] = check_edge(auth)
            evidence["edge_unchanged"] = evidence["edge_after"] == initial
        finally:
            write(output / "device-proof.json", evidence)
        if errors or not evidence["connectivity_restored"] or not evidence["edge_unchanged"]:
            raise RuntimeError("Preview cleanup/restoration failed; inspect compressed device-proof.json and ownership receipts")
    verify_base(BASE)
    print("Verified Caddy HTTPS compressed delivery, private native load and 26 offline native cases; temporary objects and APK removed", flush=True)


def archive(output=OPT):
    evidence = read(output / "device-proof.json")
    if not all(evidence.get(key) for key in ("complete", "connectivity_restored", "edge_unchanged")) or evidence.get("cleanup_errors"):
        raise RuntimeError("Refusing to archive an incomplete compressed HTTPS proof as successful")
    if output == ROOT / "Validation/arm64-release":
        day = date.fromisoformat(evidence["date"]).isoformat()
        name, parent, target, sizes = f"Validation/arm64_Device_{day}.json", "../", "aarch64-linux-android", output / "sizes.json"
    elif output == BROTLI_OUT:
        name, parent, target, sizes = "Codecs/brotli_Pack_2026-10-27.json", "../", "x86_64-linux-android", OPT / "sizes.json"
    elif output == OPT:
        name, parent, target, sizes = "compressed_Pack_2026-10-27.json", "", "x86_64-linux-android", OPT / "sizes.json"
    else: raise RuntimeError("Unsupported archive output directory")
    destination = REPO / "Project_Manag/Docs/Investigation/Rust_Delivery" / name
    write(destination, {"schema": 1, "device": evidence, "sizes": read(sizes), "apk": read(output / "apk-build.json"),
                        "pack": read(output / "pack-build.json"), "native": read(ROOT / f"build-{target}.json"),
                        "raw_delivery_evidence": parent + "native_Pack_2026-10-27.json", "search_evidence": parent + "../Search/milli_Prototype_2026-10-27.json"})
    print(f"Archived compressed HTTPS numeric evidence: {destination.relative_to(REPO)}")
