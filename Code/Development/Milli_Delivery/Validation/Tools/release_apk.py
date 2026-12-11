"""Build and statically inspect the obfuscated host without claiming a physical runtime result."""
import re

from state import ARM, read, write, sha
from apk import build_apk
from native_pack import abi_case


def build(wait_seconds):
    abi_case()
    build_apk(ARM, "r8", wait_seconds, release=True)
    audit()


def audit():
    record = read(ARM / "apk-build.json")
    apk = ARM / "Apk/probe.apk"
    if sha(apk) != record["apk_sha256"] or not record["r8_obfuscation"] or record["debuggable"] or not record["https_only"]:
        raise RuntimeError("Release candidate hash/obfuscation/debug/transport gate failed")
    mapping = ARM / "Apk/mapping.txt"
    entries = dict(re.findall(r"^(\S+) -> (\S+):$", mapping.read_text(), re.MULTILINE))
    fixed = ("quran.delivery.Probe", "quran.delivery.ShellCredentialInput", "quran.milli.JniBridge", "quran.milli.ImportBridge",
             "org.brotli.dec.Dictionary", "org.brotli.dec.DictionaryData")
    if any(entries.get(name) != name for name in fixed):
        raise RuntimeError("R8 changed an entry point, JNI name or computed dictionary lookup name")
    changed = {name: target for name, target in entries.items() if name.startswith("quran.") and name != target}
    if not changed: raise RuntimeError("R8 output does not demonstrate obfuscation of reachable prototype code")
    write(ARM / "release-audit.json", {"complete": True, "apk_sha256": sha(apk), "mapping_sha256": sha(mapping),
          "fixed_class_names": list(fixed), "obfuscated_prototype_classes": changed, "debuggable": False, "https_only": True,
          "physical_runtime_verified": False, "development_signature_only": True,
          "test_instrumentation_and_shell_input_present": True,
          "source_sha256": record["source_sha256"]})
    print(f"Obfuscated non-debuggable candidate audited; {len(changed)} prototype classes renamed; physical run remains pending", flush=True)
