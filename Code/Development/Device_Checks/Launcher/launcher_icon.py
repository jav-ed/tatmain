#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Verify the single enabled Tatmain launcher entry for the current Android user without changing it."""
import argparse
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[4]
sys.path.insert(0, str(ROOT / ".agents/skills/app-skills/Code/Device"))
from Install.update import launcher_component, launch, select  # noqa: E402
from adb_tools import pick_serial  # noqa: E402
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
    device = select(serial)
    entry = launcher_component(device, package)
    component = entry.split("/", 1)[1]
    result = next((label for label, target in entries.items() if component == target), None)
    if not result or (args.expect and result != args.expect):
        raise SystemExit(f"Expected {args.expect or list(entries)}, found {component} on {serial} user {device.user}")
    print(f"One Tatmain launcher entry active: {result}")
    if args.open:
        print(launch(device, package, expected_component=entry))


if __name__ == "__main__":
    main()
