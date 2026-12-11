#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Investigate source-owned native pack delivery, with Kotlin default and no Play runtime."""
import argparse
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parent / "Tools"))
from artifacts import build_native  # noqa: E402
from packs import prepare_pack  # noqa: E402
from apk import build_apk  # noqa: E402
from device import create_avd, start_avd, prove, cleanup, archive  # noqa: E402
from context import ROOT, compilation_guard, wait_for_idle  # noqa: E402
from compression import measure  # noqa: E402
from compression import OPT  # noqa: E402
from compressed import prepare_compressed  # noqa: E402
from brotli import prepare_brotli, OUT as BROTLI_OUT  # noqa: E402
from Edge import proof as edge_proof, store as edge_store  # noqa: E402


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    native = commands.add_parser("native", help="build the separate JNI import adapter against the pinned milli core")
    native.add_argument("--target", choices=["x86_64-linux-android", "aarch64-linux-android"], default="x86_64-linux-android")
    prepare = commands.add_parser("prepare", help="build native adapter, signed pack and base APK under one shared lock")
    prepare.add_argument("--wait-idle", type=int, choices=range(0, 1801), default=0, metavar="0..1800")
    commands.add_parser("sizes", help="measure copy-only LLVM stripping and lossless gzip/zstd/xz/Brotli compression")
    compressed = commands.add_parser("compressed", help="sign an XZ/shared-producer Brotli pack and build its base-only APK")
    compressed.add_argument("--format", choices=["xz", "brotli"], default="xz")
    compressed.add_argument("--shrink", choices=["d8", "r8"], default="d8")
    compressed.add_argument("--wait-idle", type=int, choices=range(0, 1801), default=0, metavar="0..1800")
    compressed.add_argument("--wait-lock", type=int, choices=range(0, 601), default=60, metavar="0..600")
    edge = commands.add_parser("edge-prove", help="verify Caddy HTTPS download and offline search, then remove owned temporary objects/APK")
    edge.add_argument("--serial", required=True)
    edge.add_argument("--format", choices=["xz", "brotli"], default="xz")
    for name, help_text in (("edge-cleanup", "recover only inventory-owned temporary Caddy preview objects"),
                            ("edge-archive", "archive complete compressed HTTPS/offline evidence")):
        operation = commands.add_parser(name, help=help_text)
        operation.add_argument("--format", choices=["xz", "brotli"], default="xz")
    apk = commands.add_parser("apk", help="rebuild only the base host for an existing pack")
    apk.add_argument("--format", choices=["raw", "xz", "brotli"], default="raw")
    apk.add_argument("--shrink", choices=["d8", "r8"], default="d8")
    apk.add_argument("--wait-idle", type=int, choices=range(0, 1801), default=0, metavar="0..1800")
    apk.add_argument("--wait-lock", type=int, choices=range(0, 601), default=60, metavar="0..600")
    for name, help_text in (("pack", "sign the local test pack and corrupt variants"),
                            ("avd", "create the separately owned API 34 AVD"), ("start", "boot only the owned probe AVD"),
                            ("archive", "save successful numeric proof and source hashes in docs")):
        commands.add_parser(name, help=help_text)
    proof = commands.add_parser("prove", help="perform actual HTTP native delivery and offline component proof")
    proof.add_argument("--serial", required=True)
    clean = commands.add_parser("cleanup", help="uninstall only the delivery probe and optionally stop its AVD")
    clean.add_argument("--serial", required=True)
    clean.add_argument("--stop", action="store_true")
    args = parser.parse_args()
    if args.command == "native":
        build_native(args.target)
    elif args.command == "prepare":
        wait_for_idle(args.wait_idle)
        with compilation_guard():
            build_native("x86_64-linux-android"); prepare_pack(); build_apk()
    elif args.command == "pack": prepare_pack()
    elif args.command == "sizes": measure()
    elif args.command == "compressed":
        wait_for_idle(args.wait_idle)
        (prepare_compressed if args.format == "xz" else prepare_brotli)()
        build_apk(OPT if args.format == "xz" else BROTLI_OUT, args.shrink, args.wait_lock)
    elif args.command in ("edge-prove", "edge-cleanup", "edge-archive"):
        output = OPT if args.format == "xz" else BROTLI_OUT
        if args.command == "edge-prove": edge_proof.prove(args.serial, output)
        elif args.command == "edge-cleanup": edge_store.remove(output)
        else: edge_proof.archive(output)
    elif args.command == "apk":
        wait_for_idle(args.wait_idle)
        build_apk({"raw": ROOT, "xz": OPT, "brotli": BROTLI_OUT}[args.format], args.shrink, args.wait_lock)
    elif args.command == "avd": create_avd()
    elif args.command == "start": start_avd()
    elif args.command == "prove": prove(args.serial)
    elif args.command == "cleanup": cleanup(args.serial, args.stop)
    elif args.command == "archive": archive()


if __name__ == "__main__":
    main()
