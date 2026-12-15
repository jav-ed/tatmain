#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Print a private, deterministic inventory of downloaded audio for the checked APK updater."""
import argparse
import hashlib
from pathlib import Path
import subprocess
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[3] / ".agents/skills/app-skills/Code/Device"))
from adb_tools import current_user, pick_serial  # noqa: E402
from machine import ADB, app  # noqa: E402


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", required=True)
    parser.add_argument("--package", required=True, choices=[app("android", "package")])
    parser.add_argument("--user", required=True, type=int)
    args = parser.parse_args()
    serial = pick_serial(args.device)
    if current_user(serial) != args.user:
        parser.error(f"Foreground Android user changed on {serial}. No inventory read.")
    root = f"/storage/emulated/{args.user}/Android/data/{args.package}/files"
    # Check the parent first. A readable folder without Audio is a valid empty library.
    query = (f"cd {root} && ls -a . >/dev/null || exit 1; "
             "if test -e Audio; then cd Audio && find . -type f -exec stat -c '%s %n' {} +; fi")
    result = subprocess.run([ADB, "-s", serial, "shell", query], capture_output=True, timeout=100)
    if result.returncode or result.stderr:
        sys.exit(f"Audio inventory unavailable on {serial}, user {args.user}. Check storage access.")
    rows = sorted(result.stdout.splitlines())
    if any(not row.partition(b" ")[0].isdigit() for row in rows):
        sys.exit("Unexpected audio inventory format. Cannot compare the downloaded files.")
    # Keep filenames out of logs. This measures file names and lengths, not the contents of a recitation.
    fingerprint = hashlib.sha256(b"\n".join(rows)).hexdigest()
    print(f"{len(rows)} files, inventory sha256 {fingerprint}")


if __name__ == "__main__":
    main()
