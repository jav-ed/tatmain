#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Compare real Android decoder throughput, memory and baseline-relative APK bytes without product changes."""
import argparse
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parent / "Tools"))
from common import wait_for_idle  # noqa: E402
from build import build  # noqa: E402
from profile import profile, cleanup, start_avd  # noqa: E402
from report import report  # noqa: E402
from producer import build_tool, verify_tool, install_tool  # noqa: E402


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    prepare = commands.add_parser("build", help="pin decoder dependencies and build matched D8/R8 APKs")
    prepare.add_argument("--wait-idle", type=int, default=600)
    start = commands.add_parser("start", help="boot only the existing owned API 34 AVD")
    start.add_argument("--wait-lock", type=int, default=600, choices=range(1, 1801), metavar="1..1800")
    proof = commands.add_parser("profile", help="compare matched R8 hosts with rotated orders and independent memory passes")
    proof.add_argument("--serial", required=True)
    clean = commands.add_parser("cleanup", help="recover only receipt-owned decoder packages and optionally stop the owned AVD")
    clean.add_argument("--serial", required=True)
    clean.add_argument("--stop", action="store_true")
    commands.add_parser("report", help="archive complete timings, memory and matched APK deltas")
    tool_build = commands.add_parser("build-tool", help="build the shared Rust compressor candidate and run scoped compatibility checks")
    tool_build.add_argument("--project", type=Path, required=True)
    tool_build.add_argument("--within-host-scope", action="store_true", help=argparse.SUPPRESS)
    tool_proof = commands.add_parser("verify-tool", help="check native round trips, cache/report identity and default web outputs")
    tool_proof.add_argument("--compressor", type=Path, required=True)
    tool_proof.add_argument("--before", type=Path, required=True)
    tool_proof.add_argument("--within-host-scope", action="store_true", help=argparse.SUPPRESS)
    tool_install = commands.add_parser("install-tool", help="atomically install only a validated, committed shared-tool candidate")
    tool_install.add_argument("--link", type=Path, required=True)
    args = parser.parse_args()
    if args.command == "build":
        wait_for_idle(args.wait_idle)
        build()
    elif args.command == "start": start_avd(args.wait_lock)
    elif args.command == "profile": profile(args.serial)
    elif args.command == "cleanup": cleanup(args.serial, args.stop)
    elif args.command == "report": report()
    elif args.command == "build-tool": build_tool(args.project.resolve(), args.within_host_scope)
    elif args.command == "verify-tool": verify_tool(args.compressor.resolve(), args.before.resolve(), args.within_host_scope)
    elif args.command == "install-tool": install_tool(args.link.absolute())


if __name__ == "__main__":
    main()
