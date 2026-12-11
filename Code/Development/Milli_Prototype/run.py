#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Build and compare an isolated offline milli library with the optimized production Kotlin engine."""
import argparse
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parent / "Tools"))
from environment import ROOT  # noqa: E402
from native import build  # noqa: E402
from prepare import prepare, verify  # noqa: E402
from benchmark import profile  # noqa: E402
from comparison import compare  # noqa: E402
from android import dex, profile_android, cleanup  # noqa: E402
from evidence import archive  # noqa: E402


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    compile = sub.add_parser("build", help="bounded release build of the pinned Rust library")
    compile.add_argument("--target", choices=["x86_64-linux-android", "aarch64-linux-android"])
    prep = sub.add_parser("prepare", help="verify original files, compile Kotlin harness, export only derived keys")
    prep.add_argument("--output", type=Path, default=ROOT / "Bundled")
    prep.add_argument("--expanded", action="store_true")
    prep.add_argument("--reuse-profile", type=Path)
    check = sub.add_parser("verify", help="recheck sources, derived inputs and compiled Kotlin binaries")
    check.add_argument("--output", type=Path, default=ROOT / "Bundled")
    bench = sub.add_parser("profile", help="network-isolated, CPU-pinned, alternating fresh-process comparison")
    bench.add_argument("--output", type=Path, default=ROOT / "Bundled")
    bench.add_argument("--samples", type=int, default=20)
    bench.add_argument("--rounds", type=int, default=2)
    bench.add_argument("--reuse-index", action="store_true")
    report = sub.add_parser("compare", help="report result differences and archive numeric evidence")
    report.add_argument("--output", type=Path, default=ROOT / "Bundled")
    report.add_argument("--runtime", choices=["desktop", "android"], default="desktop")
    android_dex = sub.add_parser("dex", help="prepare the standalone Android harness without an APK")
    android_dex.add_argument("--output", type=Path, default=ROOT / "Bundled")
    android = sub.add_parser("android", help="compare on an explicitly owned Pixel_8a with airplane mode restored afterwards")
    android.add_argument("--output", type=Path, default=ROOT / "Bundled")
    android.add_argument("--device", required=True)
    android.add_argument("--samples", type=int, default=8)
    android.add_argument("--rounds", type=int, default=2)
    clean = sub.add_parser("cleanup", help="remove only this prototype's dedicated emulator folder")
    clean.add_argument("--device", required=True)
    durable = sub.add_parser("archive", help="preserve complete numeric comparisons and verify native artifact provenance")
    durable.add_argument("--destination", type=Path, required=True)
    args = parser.parse_args()
    if args.command == "build":
        build(args.target)
    elif args.command == "prepare":
        prepare(args.output.resolve(), args.expanded, args.reuse_profile.resolve() if args.reuse_profile else None)
    elif args.command == "profile":
        if args.samples < 3 or args.rounds < 1:
            parser.error("At least three samples and one round required")
        profile(args.output.resolve(), args.samples, args.rounds, args.reuse_index)
    elif args.command == "compare":
        compare(args.output.resolve(), args.runtime)
    elif args.command == "dex":
        dex(args.output.resolve())
    elif args.command == "android":
        if args.samples < 3 or args.rounds < 1:
            parser.error("At least three samples and one round required")
        profile_android(args.output.resolve(), args.device, args.samples, args.rounds)
    elif args.command == "cleanup":
        cleanup(args.device)
    elif args.command == "archive":
        archive(args.destination.resolve())
    else:
        verify(args.output.resolve())


if __name__ == "__main__":
    main()
