#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Prove physical ARM64 and obfuscated non-debuggable delivery, and install the shrunk Quran app."""
import argparse
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parent / "Tools"))
from state import ARM, inventory
from native_pack import prepare, stage
from product import build as build_product, audit as audit_product
from product_install import install as install_product
from elf_cases import verify as verify_elf_cases
from release_apk import build as build_release_apk
from phone import ReleasePhoneAccess
from Edge import proof as edge_proof
from Edge import store as edge_store
from report import archive as archive_static


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("inventory", help="read device counts and laptop power without exposing phone serials")
    native = commands.add_parser("native", help="cross-build, audit 16 KiB ELF alignment, strip and sign the ARM64 Brotli pack")
    native.add_argument("--wait-ready", type=int, choices=range(0, 601), default=600, metavar="0..600")
    staging = commands.add_parser("stage", help="reuse the verified ARM64 build after a post-build staging failure")
    staging.add_argument("--wait-ready", type=int, choices=range(0, 601), default=600, metavar="0..600")
    product = commands.add_parser("product", help="build the committed Quran app before device installation")
    product.add_argument("--variant", choices=["debug", "release"], required=True)
    product.add_argument("--origin", required=True)
    product.add_argument("--wait-ready", type=int, choices=range(0, 601), default=600, metavar="0..600")
    install = commands.add_parser("install", help="install the prepared Quran app, preserving its existing signer/data")
    install.add_argument("--device", required=True)
    install.add_argument("--variant", choices=["debug", "release"], required=True)
    audit = commands.add_parser("product-audit", help="audit existing exact APK bytes without rebuilding the app")
    audit.add_argument("--variant", choices=["debug", "release"], required=True)
    commands.add_parser("elf-check", help="check the safety gate using a real isolated RELRO and two faulty copies")
    apk = commands.add_parser("apk", help="build the obfuscated, non-debuggable ARM64 validation host")
    apk.add_argument("--wait-ready", type=int, choices=range(0, 601), default=600, metavar="0..600")
    proof = commands.add_parser("prove", help="installed physical ARM64 HTTPS/offline proof; restores connectivity and removes its probe")
    proof.add_argument("--device", required=True)
    proof.add_argument("--date", required=True, help="the client date of the actual physical run, YYYY-MM-DD")
    commands.add_parser("device-archive", help="archive only a complete physical proof with successful cleanup")
    commands.add_parser("edge-cleanup", help="recover only this ARM64 candidate's receipt-owned preview objects after interruption")
    commands.add_parser("static-archive", help="record static checks and app installation, explicitly deferring the native phone run")
    args = parser.parse_args()
    if args.command == "inventory": inventory()
    elif args.command == "native": prepare(args.wait_ready)
    elif args.command == "stage": stage(args.wait_ready)
    elif args.command == "product": build_product(args.variant, args.wait_ready, args.origin)
    elif args.command == "install": install_product(args.device, args.variant)
    elif args.command == "product-audit": audit_product(args.variant)
    elif args.command == "elf-check": verify_elf_cases()
    elif args.command == "apk": build_release_apk(args.wait_ready)
    elif args.command == "prove": edge_proof.prove(args.device, ARM, ReleasePhoneAccess(args.date))
    elif args.command == "device-archive": edge_proof.archive(ARM)
    elif args.command == "edge-cleanup": edge_store.remove(ARM)
    elif args.command == "static-archive": archive_static()


if __name__ == "__main__": main()
