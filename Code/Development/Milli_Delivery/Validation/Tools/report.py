"""Archive verified build/static evidence without turning a deferred physical run into a claimed success."""
from state import ARM, OUT, PRODUCT, ROOT, REPO, TARGET, read, write, sha, verify_base, BASE
from elf import require_arm64


def archive():
    verify_base(BASE)
    built = read(ROOT / f"build-{TARGET}.json")
    library = ROOT / TARGET / "libtatmain_milli_delivery.so"
    if sha(library) != built["library_sha256"]: raise RuntimeError("ARM64 native artifact changed after its build inventory")
    pack = read(ARM / "pack-build.json")
    apk = read(ARM / "apk-build.json")
    release = read(ARM / "release-audit.json")
    if sha(ARM / "Apk/probe.apk") != apk["apk_sha256"] or release["apk_sha256"] != apk["apk_sha256"] or not release["complete"]:
        raise RuntimeError("Release host audit does not describe the exact completed APK")
    if any(sha(REPO / path) != digest for path, digest in apk["source_sha256"].items()):
        raise RuntimeError("Release host/proof source changed; rebuild packaging before archiving its static readiness")
    for entry in pack["files"]:
        if sha(ARM / "Stage" / entry["name"]) != entry["sha256"] or sha(ARM / "Serve/good" / entry["download"]["name"]) != entry["download"]["sha256"]:
            raise RuntimeError("Signed ARM64 pack bytes changed")
    native = [require_arm64(ARM / "Stripped" / entry["name"]) for entry in pack["files"] if entry["name"].endswith(".so")]
    product = {name: read(PRODUCT / f"{name}.json") for name in ("debug", "release")}
    for name, record in product.items():
        if sha(PRODUCT / f"Tatmain-{name}.apk") != record["apk_sha256"] or not record["native_16k_alignment"]:
            raise RuntimeError("Product APK changed or failed the static alignment gate")
    installed = read(PRODUCT / "phone-install.json")
    if not installed["uid_preserved"] or installed["uninstall_used"] or installed["apk_sha256"] != product[installed["variant"]]["apk_sha256"]:
        raise RuntimeError("Phone installation receipt does not match the verified data-preserving update")
    cases = read(OUT / "ElfCases/evidence.json")
    if not cases["complete"] or cases["copies_executed"]: raise RuntimeError("ELF gate calibration is incomplete")
    result = {"schema": 1, "date": "2026-10-27", "build_static_checks_complete": True, "native": built,
              "native_elf": native, "sizes": read(ARM / "sizes.json"), "pack": pack, "host_apk": apk, "release_audit": release,
              "elf_gate_cases": cases, "product": product, "phone_install": installed,
              "native_phone_run": {"status": "deferred_by_owner", "runtime_verified": False, "probe_installed": False,
                                   "phone_connectivity_changed": False}, "kotlin_default_unchanged": True,
              "six_original_inputs_verified": True, "physical_16k_kernel_tested": False}
    destination = REPO / "Project_Manag/Docs/Investigation/Rust_Delivery/Validation/arm64_Static_2026-10-27.json"
    write(destination, result)
    print("Archived ARM64/release static checks and completed app installation; native phone run explicitly deferred", flush=True)
