#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.10"
# dependencies = []
# ///
"""Verify the single enabled Tatmain launcher entry for the current Android user without changing it."""
import argparse
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[4]
sys.path.insert(0, str(ROOT / ".agents/skills/app-skills/Code/Device"))
from adb_tools import adb, pick_serial  # noqa: E402
from machine import app  # noqa: E402


def main():
    name = "{http://schemas.android.com/apk/res/android}name"
    manifest = ET.parse(ROOT / "androidApp/src/main/AndroidManifest.xml")
    aliases = [alias.attrib[name] for alias in manifest.findall("./application/activity-alias")
               if any(item.get(name) == "android.intent.category.LAUNCHER" for item in alias.findall("intent-filter/category"))]
    namespace = app("android", "activity").rsplit(".", 1)[0]
    entries = {alias.split(".")[-1]: namespace + alias if alias.startswith(".") else alias for alias in aliases}
    if not entries or len(entries) != len(aliases):
        raise SystemExit(f"Expected distinct launcher names in AndroidManifest.xml, found {aliases}")
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", help="adb device serial, required if more than one device is connected")
    parser.add_argument("--expect", choices=entries, help="also check which design is active")
    parser.add_argument("--open", action="store_true", help="open through the selected launcher entry, preserving the app task")
    args = parser.parse_args()
    serial = pick_serial(args.serial)
    package = app("android", "package")
    user = adb(serial, "shell", "am", "get-current-user").strip()
    if not user.isdecimal():
        raise SystemExit(f"Cannot identify Android user on {serial}: {user!r}")
    intent = ["--user", user, "-a", "android.intent.action.MAIN", "-c", "android.intent.category.LAUNCHER", "-p", package]
    report = adb(serial, "shell", "cmd", "package", "query-activities", "--components", *intent)
    components = report.strip().splitlines()
    if len(components) != 1 or not components[0].startswith(package + "/"):
        raise SystemExit(f"Expected one launcher entry for {package} on {serial} user {user}. Received {report!r}")
    component = components[0].split("/", 1)[1]
    result = next((label for label, target in entries.items() if component == target), None)
    if not result or (args.expect and result != args.expect):
        raise SystemExit(f"Expected {args.expect or list(entries)}, found {component} on {serial} user {user}")
    print(f"One Tatmain launcher entry active: {result}")
    if args.open:
        from adb_tools import ensure_awake
        ensure_awake(serial)
        # Launch the exact entry we verified. Package-only MAIN can fail to resolve on Samsung even with a valid alias.
        response = adb(serial, "shell", "am", "start", "-W", *intent[:-2], "-n", components[0])
        if "Status: ok" not in response:
            raise SystemExit(f"Android failed to launch {component}: {response}")
        print(response.strip())


if __name__ == "__main__":
    main()
