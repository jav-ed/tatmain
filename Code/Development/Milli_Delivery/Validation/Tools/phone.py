"""Operate only an explicitly selected physical ARM64 phone and the separate release-like test package."""
import subprocess
from datetime import date

from state import ADB, ABI, run
from context import PACKAGE
from device import probe


class ReleasePhoneAccess:
    kind = "physical"
    storage_method = "in-process-lstat-blocks"

    def __init__(self, proof_date):
        self.proof_date = date.fromisoformat(proof_date).isoformat()
        if self.proof_date != proof_date: raise RuntimeError("Use an explicit ISO client date YYYY-MM-DD for the physical proof")

    def device(self, serial):
        if serial.startswith("emulator-"): raise RuntimeError("Physical ARM64 validation requires an explicit phone serial")
        adb = [ADB, "-s", serial]
        if run(adb + ["get-state"]).stdout.strip() != "device": raise RuntimeError("Phone is disconnected or unauthorized")
        if run(adb + ["shell", "getprop", "ro.product.cpu.abi"]).stdout.strip() != ABI: raise RuntimeError("Phone is not ARM64")
        if run(adb + ["shell", "am", "get-current-user"]).stdout.strip() != "0": raise RuntimeError("Validation supports only the explicitly connected owner's main Android user")
        return adb

    def preflight(self, adb, output):
        result = probe(adb, "environment", output=output)
        if result["debuggable"] or not result["process_64bit"] or ABI not in result["device_abis"].split(","):
            raise RuntimeError("Installed validation host is not a non-debuggable 64-bit ARM64 process")
        denied = subprocess.run(adb + ["shell", "run-as", PACKAGE, "id"], capture_output=True, text=True, timeout=20)
        if denied.returncode == 0 or "not debuggable" not in (denied.stdout + denied.stderr).lower():
            raise RuntimeError("Expected run-as to be rejected specifically because this host is non-debuggable")
        result["run_as_rejected"] = True
        return [result, probe(adb, "provider-reject", output=output)]

    def credential(self, adb, auth, output):
        if not 7 <= len(auth) <= 1024 or "\n" in auth or "\r" in auth:
            raise RuntimeError("Private preview input violates its bounded format")
        command = adb + ["shell", "content", "write", "--uri", f"content://{PACKAGE}.validation/auth"]
        result = subprocess.run(command, input=auth, text=True, capture_output=True, timeout=30)
        if result.returncode or "[ERROR]" in result.stdout or "Error" in result.stderr:
            raise RuntimeError("Private release-test input failed; no credential value was logged")
        probe(adb, "credential-check", output=output)

    def online(self, adb):
        # Preserve the phone's current Wi-Fi/mobile-data choice; enable no new radio or network.
        run(adb + ["shell", "cmd", "connectivity", "airplane-mode", "disable"])

    def clear_credential(self, adb, output): probe(adb, "credential-clear", output=output)

    def storage(self, adb, output):
        return probe(adb, "storage", output=output)["details"]["allocated_bytes"]
