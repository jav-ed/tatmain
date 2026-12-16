#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Install exact selected adhan bytes and receipts on an explicit emulator, with the app stopped.

This is decoder/seek fixture setup, not proof of a network download. It refuses phones,
changed existing files and APKs that differ from the current reviewed catalogue.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import shlex
import subprocess
import sys
import tempfile

# The generic phone tools stay in the app-skills skill; this check is the app's own.
SKILL_CODE = Path(__file__).resolve().parents[4] / ".agents/skills/app-skills/Code"
sys.path.extend([str(SKILL_CODE), str(SKILL_CODE / "Device")])
from adb_tools import adb, remote_file_sha256, verify_installed_apk
from machine import ADB, REPO, app

# The adhan catalogue and the manifest tools are in the Quran_Resources repo beside this one.
sys.path.insert(0, str(REPO.parent / "02_Quran_Resources/Code"))
from Adhan.catalog import publication_entries
from assets_manifest import sha256_file

PACKAGE = app("android", "package")
ROOT = f"/sdcard/Android/data/{PACKAGE}/files"


def present(serial, path, expected_bytes):
    result = subprocess.run([ADB, "-s", serial, "shell", "test", "-e", shlex.quote(path)], capture_output=True, text=True, timeout=30)
    if result.returncode == 1 and not result.stderr.strip():
        return None
    if result.returncode or result.stdout.strip() or result.stderr.strip():
        raise ValueError(f"Cannot inspect emulator fixture: device={serial}, path={path}, exit={result.returncode}, error={result.stderr!r}")
    return remote_file_sha256(serial, path, expected_bytes)


def publish(serial, source, target, expected):
    expected_bytes = source.stat().st_size
    found = present(serial, target, expected_bytes)
    if found is not None:
        if found != expected:
            raise ValueError(f"Changed existing emulator fixture; no overwrite: device={serial}, path={target}, expected={expected}, found={found}")
        return
    staged = f"{target}.fixture-part"
    if present(serial, staged, expected_bytes) is not None:
        raise ValueError(f"An earlier fixture transfer is unfinished; inspect it before retrying: {serial}:{staged}")
    print(adb(serial, "push", str(source), staged).strip(), flush=True)
    if present(serial, staged, expected_bytes) != expected:
        raise ValueError(f"Emulator fixture SHA-256 mismatch; no ready receipt published: {serial}:{staged}")
    adb(serial, "shell", "chmod", "a+r", staged)
    adb(serial, "shell", "mv", staged, target)
    # Android's media provider can restart mid-rename. Verify the final name too, especially for the ready receipt.
    if present(serial, target, expected_bytes) != expected:
        raise ValueError(f"Emulator did not publish the verified fixture at its final path: {serial}:{target}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", required=True, help="explicit emulator serial; phones are refused")
    parser.add_argument("--apk", type=Path, required=True, help="exact already-installed APK from the completed build")
    parser.add_argument("--voice", action="append", required=True, help="selected voice ID; repeat for more")
    parser.add_argument("--assets", type=Path, default=REPO.parent / "02_Quran_Resources")
    parser.add_argument("--report", type=Path, required=True, help="new JSON audit output")
    args = parser.parse_args()
    if not re.fullmatch(r"emulator-\d+", args.device) or adb(args.device, "shell", "getprop", "ro.kernel.qemu").strip() != "1":
        parser.error("Fixture installation is limited to an explicitly selected emulator")
    if args.report.exists() or args.report.is_symlink():
        parser.error(f"Fixture evidence must not overwrite an earlier report: {args.report}")
    if len(args.voice) != len(set(args.voice)):
        parser.error("Select each voice only once")
    subprocess.run([sys.executable, str(REPO.parent / "02_Quran_Resources/Code/Adhan/check_apk.py"), str(args.apk)], check=True)
    apk_hash = verify_installed_apk(args.device, args.apk, PACKAGE)
    entries = {entry["voice_id"]: entry for entry in publication_entries()}
    chosen = []
    for voice in args.voice:
        if voice not in entries:
            parser.error(f"Voice is outside the reviewed selection: {voice}")
        entry = entries[voice]
        source = args.assets / entry["source"]
        if source.is_symlink() or not source.is_file() or source.stat().st_size != entry["bytes"] or sha256_file(source) != entry["sha256"]:
            parser.error(f"Held source differs from the reviewed fixture identity: {source}")
        chosen.append((entry, source))
    # Receipts are written last while no DownloadStore instance is running or caching readiness.
    adb(args.device, "shell", "am", "force-stop", PACKAGE)
    folders = [f"{ROOT}/Downloads", f"{ROOT}/Downloads/adhan", f"{ROOT}/Downloads/ready"]
    adb(args.device, "shell", "mkdir", "-p", *folders)
    adb(args.device, "shell", "chmod", "a+rwx", *folders)
    records = []
    with tempfile.TemporaryDirectory(prefix="quran-adhan-fixture-") as temporary:
        for entry, source in chosen:
            relative = f"Downloads/adhan/{source.name}"
            target = f"{ROOT}/{relative}"
            publish(args.device, source, target, entry["sha256"])
            size = int(adb(args.device, "shell", "stat", "-c", "%s", target).strip())
            if size != entry["bytes"]:
                raise ValueError(f"Emulator fixture size mismatch: {target}: expected={entry['bytes']}, found={size}")
            receipt = Path(temporary) / f"adhan_{entry['voice_id']}.ok"
            receipt.write_text(f"{relative}|{entry['sha256']}|{entry['bytes']}\n", encoding="utf-8")
            receipt_path = f"{ROOT}/Downloads/ready/{receipt.name}"
            publish(args.device, receipt, receipt_path, sha256_file(receipt))
            records.append({"voice": entry["voice_id"], "path": relative, "bytes": size, "sha256": entry["sha256"], "receipt": receipt.name})
    args.report.parent.mkdir(parents=True, exist_ok=True)
    args.report.write_text(json.dumps({"schema": 1, "purpose": "emulator-adhan-fixture", "device": args.device,
                                      "apk_sha256": apk_hash, "network_download_proved": False, "files": records}, indent=2) + "\n")
    print(f"Verified {len(records)} emulator fixtures; app remains stopped: {args.report}")


if __name__ == "__main__":
    main()
