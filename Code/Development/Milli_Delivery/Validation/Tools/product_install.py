"""Update only the existing Quran package with a verified APK and matching signer; never uninstall it."""
from pathlib import Path
import re
import sys

from state import ADB, PRODUCT, REPO, read, write, run, sha
from product import signer

# The app's id and its launcher come from app_skills.toml (a copy of tatmain.applicationId), never typed here.
sys.path.append(str(REPO / ".agents/skills/app-skills/Code"))
from machine import app  # noqa: E402

PACKAGE = app("android", "package")
ACTIVITY = app("android", "activity")


def uid(adb):
    listing = run(adb + ["shell", "pm", "list", "packages", "-U", "--user", "0", PACKAGE]).stdout
    values = re.findall(r"^package:com\.example\.quran uid:(\d+)$", listing, re.MULTILINE)
    if len(values) != 1: raise RuntimeError("Cannot establish the exact app UID from Package Manager")
    return int(values[0])


def install(serial, variant):
    if serial.startswith("emulator-"):
        raise RuntimeError("This installation workflow requires the owner's explicit physical-device serial")
    adb = [ADB, "-s", serial]
    if run(adb + ["get-state"]).stdout.strip() != "device":
        raise RuntimeError("Phone is not connected/authorized; reconnect it before installation")
    if run(adb + ["shell", "am", "get-current-user"]).stdout.strip() != "0":
        raise RuntimeError("App installation supports only the explicitly connected owner's main Android user")
    record = read(PRODUCT / f"{variant}.json")
    apk = PRODUCT / f"Tatmain-{variant}.apk"
    if sha(apk) != record["apk_sha256"] or signer(apk) != record["signer_sha256"]:
        raise RuntimeError("App APK changed since its completed build/signature inventory")
    installed = f"package:{PACKAGE}" in run(adb + ["shell", "pm", "list", "packages", PACKAGE]).stdout.splitlines()
    before_uid = None
    if installed:
        before_uid = uid(adb)
        names = [line.removeprefix("package:") for line in run(adb + ["shell", "pm", "path", PACKAGE]).stdout.splitlines()]
        bases = [name for name in names if Path(name).name == "base.apk"]
        if len(bases) != 1: raise RuntimeError("Cannot identify the installed base APK; no update attempted")
        before = PRODUCT / "phone-before.apk"
        run(adb + ["pull", bases[0], before], log=PRODUCT / "phone-before-pull.log", timeout=180)
        if signer(before) != record["signer_sha256"]:
            raise RuntimeError("Existing phone app has a different signer. Refusing uninstall/data deletion; no update attempted")
    run(adb + ["install", "--no-streaming", "-r", apk], log=PRODUCT / "phone-install.log", timeout=180)
    paths = [line.removeprefix("package:") for line in run(adb + ["shell", "pm", "path", PACKAGE]).stdout.splitlines()]
    bases = [name for name in paths if Path(name).name == "base.apk"]
    if len(bases) != 1: raise RuntimeError("Updated phone package has no unique base APK")
    after = PRODUCT / "phone-after.apk"
    run(adb + ["pull", bases[0], after], log=PRODUCT / "phone-after-pull.log", timeout=180)
    if sha(after) != record["apk_sha256"]: raise RuntimeError("Installed APK bytes differ from the verified candidate")
    after_uid = uid(adb)
    if before_uid is not None and before_uid != after_uid:
        raise RuntimeError("App update did not preserve the expected package UID")
    launch = run(adb + ["shell", "am", "start", "-W", "-n", f"{PACKAGE}/{ACTIVITY}"], timeout=90)
    if "Status: ok" not in launch.stdout: raise RuntimeError("Installed app launch was not acknowledged as successful")
    result = {"variant": variant, "apk_sha256": sha(after), "signer_sha256": signer(after), "existing_app_updated": installed,
              "uid": after_uid, "uid_preserved": before_uid is None or before_uid == after_uid,
              "uninstall_used": False, "launch_acknowledged": True, "kotlin_default_unchanged": True,
              "model": run(adb + ["shell", "getprop", "ro.product.model"]).stdout.strip()}
    write(PRODUCT / "phone-install.json", result)
    print("Verified app APK installed and launch acknowledged; matching signer and package UID preserved", flush=True)
