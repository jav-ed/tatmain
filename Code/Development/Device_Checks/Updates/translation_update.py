#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""A reader's translation must survive an update of the app and a correction by its publisher. Proven on an emulator whose writes are thrown away, never on a phone.

    uv run Code/Development/Device_Checks/Updates/translation_update.py Scratch/Release/Published/tatmain-0.15.0.apk NEW.apk Scratch/Screenshots/Update_Test

1. The released app gets Sarwar from Tanzil and reads with it (needs the internet).
2. The new app is installed over it: Sarwar is still chosen, the notice stands at 26:50, and no update is offered.
3. A later release of our list is laid down that names another size for Sarwar: the held text stays, the card in the reader offers the new one, and the update waits in Downloads.
4. The update is taken and cannot arrive whole, because the publisher still has the old text: the held files are the same bytes as before.

Takes about four minutes once the machine has room for it (it waits for that, up to an hour), with the start of the emulator, which it refuses to share: a running one belongs to somebody else. --keep leaves it up for a look.
"""
import argparse
import re
import subprocess
import sys
import time
from pathlib import Path

REPO = Path(__file__).resolve().parents[4]
DEVICE = REPO / ".agents/skills/app-skills/Code/Device"
LIST = REPO.parent / "02_Quran_Resources/Code/Translations/app_list.txt"
SERIAL, APP, AVD = "emulator-5554", "com.javedab.tatmain", "Tatmain_Milli_Packs"
SILENT_AT_MOST = 4
ROOM_NEEDED, ROOM_WAIT_MINUTES = 0.45, 60
WRONG_WORDS, NOTICE = "I shall certainly cut off your hands", "These words belong to 26:49."


def run(*command, seconds=90):
    done = subprocess.run([str(part) for part in command], capture_output=True, text=True, timeout=seconds, cwd=REPO)
    return done.stdout + done.stderr


def adb(*command, seconds=90):
    return run("adb", "-s", SERIAL, *command, seconds=seconds)


def screen(*command):
    return run("uv", "run", DEVICE / "device.py", "--device", SERIAL, *command, seconds=40)


def say(words):
    print(time.strftime("[%H:%M:%S]"), words, flush=True)


class Check:
    def __init__(self, out):
        self.out = out

    def shot(self, name):
        with (self.out / f"{name}.png").open("wb") as picture:
            subprocess.run(["adb", "-s", SERIAL, "exec-out", "screencap", "-p"], stdout=picture, check=True, timeout=30)

    def fail(self, words):
        self.shot("failed")
        sys.exit(f"FAILED: {words}\nPicture: {self.out / 'failed.png'}\nOn the screen:\n{screen('texts')[:2500]}")

    def open(self, route):
        adb("shell", "am", "start", "-f", "0x10008000", "-n", f"{APP}/com.example.quran.MainActivity", "--es", "start_route", route)

    def ask(self, answered, seconds, *command):
        """Asks the screen until the answer fits or the time is over. A busy machine sometimes leaves a question without any answer: that says nothing about the app, so its time does not count, a few times at most."""
        until, silent = time.monotonic() + seconds, 0
        while time.monotonic() < until:
            asked = time.monotonic()
            try:
                if answered(screen(*command)):
                    return True
            except subprocess.TimeoutExpired:
                silent += 1
                if silent > SILENT_AT_MOST:
                    sys.exit(f"The emulator left {silent} questions in a row unanswered. The machine is too busy (see uptime) or the emulator hangs; this says nothing about the app.")
                say(f"no answer from the emulator, asked again ({silent})")
                until += time.monotonic() - asked
                continue
            silent = 0
            time.sleep(1)
        return False

    def sees(self, words, meaning, seconds=25):
        """Waits for the words, so a slow machine is no failure."""
        if self.ask(lambda answer: words in answer, seconds, "texts"):
            return say(f"ok  {meaning}")
        self.fail(f"{meaning}: '{words}' is not there")

    def tap(self, words, seconds=25):
        if self.ask(lambda answer: any(line.startswith("tap") for line in answer.splitlines()), seconds, "tap", words):
            return time.sleep(1.5)
        self.fail(f"nothing to tap says '{words}'")


def idle_share(seconds):
    """The share of the processors nobody used in these seconds."""
    def now():
        fields = [int(part) for part in Path("/proc/stat").read_text().splitlines()[0].split()[1:9]]
        return fields[3] + fields[4], sum(fields)
    (idle, total), _ = now(), time.sleep(seconds)
    later_idle, later_total = now()
    return (later_idle - idle) / (later_total - total)


def wait_for_room():
    """The emulator draws with the processor. Beside a big build of somebody else its screen stayed black for minutes and the check ended in the released app, four times on 2026-12-24."""
    until = time.monotonic() + ROOM_WAIT_MINUTES * 60
    while (idle := idle_share(20)) < ROOM_NEEDED:
        if time.monotonic() > until:
            sys.exit(f"NOT RUN: only {idle:.0%} of the processors are free after {ROOM_WAIT_MINUTES} minutes. Run it again when the other work is done; this says nothing about the app.")
        time.sleep(20)
    say(f"{idle:.0%} of the processors are free")


def start():
    wait_for_room()
    if "emulator-" in run("adb", "devices"):
        sys.exit("An emulator is already up and may be somebody else's. Wait until its owner is done, or name your own with --session.")
    started = run("uv", "run", DEVICE / "emulator.py", "start", AVD, "--read-only", "--wait-lock", "600", seconds=900)
    session = re.search(r"--session (\S+)", started)
    if not session:
        sys.exit(f"The emulator did not start: {started[-800:]}")
    # "Booted" is said while the system still works hard; its own "System UI isn't responding" then covered the app (2026-12-24).
    adb("shell", "settings", "put", "global", "hide_error_dialogs", "1")
    time.sleep(25)
    return session[1]


def install(apk):
    if "Success" not in (answer := adb("install", "-r", REPO / apk, seconds=180)):
        sys.exit(f"{apk} was not installed: {answer}")


def held():
    """The files of Sarwar on the device with their fingerprints."""
    files = adb("shell", f"find /sdcard/Android/data/{APP}/files -name '*en.sarwar*' -type f -exec md5sum {{}} +")
    if files.count("en.sarwar") < 2:
        sys.exit(f"Sarwar and its receipt are not on the device: {files}")
    return sorted(files.split("\n"))


def newer_list(folder):
    """Our present list as a later release, in which Sarwar has a newer version of another size. Only the list is made up, no text."""
    lines = LIST.read_text().splitlines()
    for number, line in enumerate(lines):
        fields = line.split("|")
        if fields[0] == "release":
            lines[number] = f"release|{int(fields[1]) + 1}"
        if fields[:2] == ["translation", "en.sarwar"]:
            fields[5], fields[6] = "December 1, 2099", str(int(fields[6]) + 1)
            lines[number] = "|".join(fields)
    (path := folder / "newer_list.txt").write_text("\n".join(lines) + "\n")
    return path


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("released", type=Path)
    parser.add_argument("new", type=Path)
    parser.add_argument("out", type=Path, help="folder for the pictures")
    parser.add_argument("--keep", action="store_true", help="leave the emulator up at the end")
    parser.add_argument("--session", help="the handle of an emulator you started yourself with --read-only, to go on with it")
    args = parser.parse_args()
    for apk in (args.released, args.new):
        if not (REPO / apk).is_file():
            sys.exit(f"There is no APK at {apk}")
    args.out.mkdir(parents=True, exist_ok=True)
    session = args.session or start()
    try:
        walk(args, Check(args.out))
        say("PASSED")
    finally:
        if args.keep:
            say(f"The emulator is up. Stop it with emulator.py stop --session {session}")
        else:
            say(run("uv", "run", DEVICE / "emulator.py", "stop", "--session", session).strip())


def walk(args, check):
    say(f"1 the released app, {args.released.name}")
    adb("uninstall", APP)
    install(args.released)
    check.open("downloads:translations")
    # Typed letters go nowhere while the field has no focus yet, so it is asked again until it holds them.
    for _ in range(4):
        # The first start after the boot: on a busy machine the screen was still black after a minute (2026-12-24).
        check.tap("Name, translator or language", seconds=180)
        adb("shell", "input", "text", "sarwar")
        if "Clear what you typed" in screen("texts"):
            break
    check.sees("876 KB", "Sarwar is offered")
    adb("shell", "input", "keyevent", "111")
    for words in ("Get", "Get it", "Read with it"):
        check.tap(words, seconds=60)
    check.open("reader:26:50")
    check.sees(WRONG_WORDS, "the released app reads with Sarwar")
    before = held()

    say(f"2 the new app over it, {args.new.name}")
    install(args.new)
    check.open("reader:26:50")
    check.sees(WRONG_WORDS, "Sarwar is still chosen", seconds=60)
    check.sees(NOTICE, "the notice stands at 26:50")
    check.shot("notice")
    check.tap(f"{NOTICE} Why?")
    check.sees("Why it is still here", "the explanation opens")
    check.open("downloads")
    check.sees("What you can add", "Downloads opens")
    if "'Update'" in screen("texts"):
        check.fail("an update is offered, though nothing is newer")

    say("3 a later list with another size")
    adb("shell", "am", "force-stop", APP)
    folder = f"/sdcard/Android/data/{APP}/files/Downloads/lists"
    adb("push", newer_list(args.out), "/data/local/tmp/newer_list.txt")
    adb("shell", f"mkdir -p {folder} && cp /data/local/tmp/newer_list.txt {folder}/translations_v2.txt")
    check.open("reader:26:50")
    check.sees(WRONG_WORDS, "the held Sarwar stays", seconds=60)
    check.sees("Your translation was corrected", "the card offers the new version while reading")
    check.sees(f"{NOTICE} Get the corrected text", "the line at the ayah leads to the corrected text")
    check.shot("card_offers")
    check.open("downloads")
    check.sees("'Update'", "the update waits in Downloads")
    check.shot("update_waits")

    say("4 an update that cannot arrive whole")
    check.tap("Update")
    check.sees("Try again", "the failure is said", seconds=60)
    check.shot("update_failed")
    check.open("reader:26:50")
    check.sees(WRONG_WORDS, "Sarwar is still there")
    # A fresh start offers it again; from here it is taken in the reader.
    check.tap("Get the latest version")
    check.sees("The latest version did not arrive", "the card in the reader says the failure", seconds=60)
    check.shot("card_failed")
    check.tap("Not now")
    check.open("reader:26:50")
    check.sees(f"{NOTICE} Get the corrected text", "the line at the ayah stays after a start")
    time.sleep(3)
    if "Your translation was corrected" in screen("texts"):
        check.fail("the card is back, though the reader closed it")
    say("ok  the closed card stays closed after a start")
    if held() != before:
        check.fail("the held files changed")
    if APP in adb("logcat", "-d", "-b", "crash"):
        check.fail("the app crashed, see adb logcat -b crash")


if __name__ == "__main__":
    main()
