#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""A phone in German, on an emulator whose writes are thrown away: a new reader is asked for the language with German selected, and a reader of an older version keeps their translation and is offered the German one once.

    uv run Code/Development/Device_Checks/Updates/phone_language.py RELEASED.apk NEW.apk Scratch/Screenshots/Phone_Language --avd Tatmain_A8

The screen is read with Android's own uiautomator, so the `android` CLI is not needed. --session goes on with an emulator you started yourself with --read-only.
Both files carry the release key, so the new one goes over the old one as on a reader's phone. The language is set for the app alone (Android 13 and newer). It refuses to share a running emulator.
"""
import argparse
import re
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

import translation_update as update
from translation_update import APP, Check, adb, install, run, say

OFFER = "Es gibt auch eine Übersetzung auf Deutsch"


def screen(command, *words):
    """The two questions Check asks, in the form device.py answers them: `texts` lists what is said on the screen, `tap WORDS` presses the first node that says them."""
    dump = adb("exec-out", "uiautomator", "dump", "/dev/tty", seconds=30)
    if "</hierarchy>" not in dump:
        return ""
    tree = ET.fromstring(dump[dump.index("<?xml"):dump.rindex("</hierarchy>") + len("</hierarchy>")])
    said = [(node.get("text") or node.get("content-desc"), node.get("bounds")) for node in tree.iter("node")]
    said = [(text, bounds) for text, bounds in said if text]
    if command == "texts":
        return "\n".join(text for text, _ in said)
    fits = [bounds for text, bounds in said if text == words[0]] or [bounds for text, bounds in said if words[0] in text]
    if not fits:
        return ""
    left, top, right, bottom = map(int, re.findall(r"\d+", fits[0]))
    adb("shell", "input", "tap", str((left + right) // 2), str((top + bottom) // 2))
    return f"tap {words[0]}"


# Check asks through the name in its own module.
update.screen = screen


def speak(tag):
    adb("shell", "cmd", "locale", "set-app-locales", APP, "--user", "0", "--locales", tag)
    if tag not in (answer := adb("shell", "cmd", "locale", "get-app-locales", APP, "--user", "0")):
        sys.exit(f"The emulator did not take the language {tag}: {answer}")


def launch():
    adb("shell", "am", "force-stop", APP)
    adb("shell", "monkey", "-p", APP, "-c", "android.intent.category.LAUNCHER", "1")


def no_crash(check):
    lines = [line for line in adb("logcat", "-d", "-b", "crash").splitlines() if APP in line]
    if lines:
        check.fail("the app stopped:\n" + "\n".join(lines[:20]))
    say("ok  the app never stopped")


def clear_app():
    """The saved emulator may hold a test build with another key; only this throwaway copy loses it (--read-only). Uninstalled before the shared storage is ready, its folder stays behind
    with another owner, and the next app stops at its first write with EACCES (2026-12-27). So the storage is waited for and the folder is made sure to be gone."""
    folder = f"/sdcard/Android/data/{APP}"
    until = time.monotonic() + 40
    while "Android" not in adb("shell", "ls", "/sdcard"):
        if time.monotonic() > until:
            sys.exit("The shared storage of the emulator is not ready after 40 seconds.")
        time.sleep(1)
    adb("uninstall", APP)
    adb("shell", "rm", "-rf", folder)
    if "No such file" not in (answer := adb("shell", "ls", "-d", folder)):
        sys.exit(f"The folder of the old app is still there: {answer}")
    adb("logcat", "-b", "crash", "-c")


def new_reader(check, new):
    clear_app()
    install(new)
    speak("de-DE")
    launch()
    check.sees("Die Sprache deines Telefons", "a new reader is asked in German, and told why", 90)
    check.shot("new_1_language")
    check.tap("Weiter")
    check.sees("Überspringen", "the introduction is in German")
    check.shot("new_2_introduction")
    check.tap("Weiter")
    check.sees("Wähle deinen Hintergrund", "the background is asked for")
    time.sleep(6)
    check.shot("new_3_background")
    check.tap("Weiter")
    check.sees("Abu Rida", "the German translation came along", 40)
    check.shot("new_4_preferences")
    check.tap("Lesen beginnen")
    time.sleep(8)
    check.shot("new_5_reader")
    if OFFER in screen("texts"):
        check.fail("a new reader who reads German is offered German")


def old_reader(check, released, new):
    clear_app()
    install(released)
    launch()
    check.tap("Skip", 90)
    time.sleep(3)
    check.open("reader:2:5")
    time.sleep(8)
    check.shot("old_1_released")
    adb("shell", "am", "force-stop", APP)
    # A stop of the released version is not a finding about the new one, so the list starts empty with the update.
    if APP in adb("logcat", "-d", "-b", "crash"):
        say("note: the RELEASED version stopped before the update (adb logcat -b crash shows nothing of it from here on)")
    adb("logcat", "-b", "crash", "-c")
    install(new)
    speak("de-DE")
    check.open("reader:2:5")
    check.sees(OFFER, "a reader of the older version is offered the German translation", 60)
    check.shot("old_2_offer")
    check.tap("Auf Deutsch lesen")
    time.sleep(4)
    check.shot("old_3_taken")
    check.open("reader:2:5")
    time.sleep(8)
    check.shot("old_4_next_start")
    if OFFER in screen("texts"):
        check.fail("the offer came back")
    say("ok  the offer does not come back")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("released")
    parser.add_argument("new")
    parser.add_argument("out", type=Path)
    parser.add_argument("--avd", default=update.AVD)
    parser.add_argument("--session", help="the handle of an emulator you started yourself with --read-only; it stays up")
    args = parser.parse_args()
    args.out.mkdir(parents=True, exist_ok=True)
    update.AVD = args.avd
    session = args.session or update.start()
    try:
        check = Check(args.out)
        new_reader(check, args.new)
        no_crash(check)
        old_reader(check, args.released, args.new)
        no_crash(check)
    finally:
        if not args.session:
            run("uv", "run", update.DEVICE / "emulator.py", "stop", "--session", session)
    say(f"PASSED. Look at the pictures in {args.out}")


if __name__ == "__main__":
    main()
