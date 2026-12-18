#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""End to end on a ROOTABLE emulator: a test build types the throwaway password of a local gated HTTPS server in "Test access", picks the three photographs, gets them and shows them on the phone.

    gated_download_e2e.py --experiment Scratch/Audit/Asset_Host/E2E_Gate [--device emulator-5554]

Before it: `publish.py --into <experiment>` once, `serve.py --experiment <experiment> --https --gate` running (both are Quran_Resources's, Code/Publication/), a debug APK built WITHOUT --origin (its origin is https://127.0.0.1:18470), the rootable
emulator (Tatmain_A8_Root) started, and `trust_cert.py <experiment>/runtime/tls/localhost.crt` run once per emulator boot. This script does `adb reverse`, wipes the app's data, installs the APK, types the
password from the experiment's own file (a throwaway made by serve.py, never the real preview password) and walks the screens by their words. It stops with the screen's texts when a step finds nothing.
Recipe and findings: Project_Manag/Docs/Setup/asset_Hosting.md (end-to-end test of a test build).
"""
import argparse
import subprocess
import sys
import time
from pathlib import Path

# The generic phone tools stay in the app-skills skill; this check is the app's own.
SKILL_CODE = Path(__file__).resolve().parents[3] / ".agents/skills/app-skills/Code"
sys.path.extend([str(SKILL_CODE)])
from machine import ADB, REPO, app  # noqa: E402

DEVICE = SKILL_CODE / "Device/device.py"
PACKAGE = app("android", "package")
ACTIVITY = app("android", "activity")
APK = REPO / app("build", "debug_apk")


class Phone:
    def __init__(self, serial: str):
        self.serial = serial

    def adb(self, *args) -> str:
        return subprocess.run([ADB, "-s", self.serial, *args], check=True, capture_output=True, text=True).stdout

    def dev(self, *args) -> str:
        done = subprocess.run([sys.executable, str(DEVICE), "--device", self.serial, *args], capture_output=True, text=True)
        return done.stdout + done.stderr

    def texts(self) -> str:
        return self.dev("texts")

    def wait_for(self, text: str, seconds: int = 60) -> None:
        deadline = time.monotonic() + seconds
        while time.monotonic() < deadline:
            if text in self.texts():
                return
            self.dev("tap", "Wait")  # the system's "isn't responding" dialog of a cold emulator; harmless when it is not there
            time.sleep(2)
        sys.exit(f"Waited {seconds} s for '{text}'. On screen:\n{self.texts()}")

    def tap(self, text: str) -> None:
        out = self.dev("tap", text)
        if "tapped" not in out:
            sys.exit(f"Could not tap '{text}':\n{out}\nOn screen:\n{self.texts()}")
        time.sleep(1.5)

    def scroll_to(self, text: str, swipes: int = 8) -> None:
        for _ in range(swipes):
            if text in self.texts():
                return
            self.adb("shell", "input", "swipe", "540", "1900", "540", "500", "300")
            time.sleep(1)
        sys.exit(f"'{text}' never came into view. On screen:\n{self.texts()}")


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--experiment", type=Path, required=True)
    parser.add_argument("--device", default="emulator-5554")
    args = parser.parse_args()
    password = (args.experiment / "runtime/gate/password.txt").read_text(encoding="utf-8").strip()
    phone = Phone(args.device)
    phone.adb("reverse", "tcp:18470", "tcp:18470")
    phone.adb("install", "-r", str(APK))
    phone.adb("shell", "pm", "clear", PACKAGE)
    phone.adb("shell", "am", "start", "-n", f"{PACKAGE}/{ACTIVITY}")
    deadline = time.monotonic() + 90
    while time.monotonic() < deadline and not any(word in phone.texts() for word in ("Skip", "Settings")):
        phone.dev("tap", "Wait")
        time.sleep(2)
    if "Skip" in phone.texts():
        phone.tap("Skip")
    phone.wait_for("Settings")
    phone.tap("Settings")
    phone.scroll_to("Downloads")
    phone.tap("Downloads")
    phone.scroll_to("Test access")
    phone.tap("Add")
    phone.tap("The password you were given")
    phone.adb("shell", "input", "text", password)
    time.sleep(1)
    phone.tap("Save")
    phone.wait_for("Password saved on this phone", 10)
    print("1. the password was typed and saved on the phone")
    phone.adb("shell", "input", "keyevent", "KEYCODE_BACK")
    time.sleep(1.5)
    phone.scroll_to("Downloads")
    phone.tap("Downloads")
    phone.wait_for("Photographs")
    phone.tap("Photographs")
    phone.wait_for("Select")
    phone.tap("Select")
    phone.tap("Select all")
    phone.tap("Get 3")
    phone.wait_for("in total from", 10)
    phone.tap("Get 3")
    phone.wait_for("3 of 3 on this phone", 60)
    print("2. three photographs were fetched through the password gate, checked and are on the phone")
    phone.tap("Maher Al-Muaiqly")
    phone.tap("View photographs")
    phone.wait_for("Photograph 1 of 4", 20)
    print("3. a downloaded photograph is shown with its credit")


if __name__ == "__main__":
    main()
