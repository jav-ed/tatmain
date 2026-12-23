"""How loud each voice comes out of the phone while Tatmain plays, by the level Android itself logs. Touches nothing on the phone: start the player first, with the voices to compare.

uv run Code/Development/Device_Checks/Player/heard_level.py --device SERIAL [--seconds 50]

Android logs a level per second (`dumpsys media.audio_flinger`, "Signal power history") and the media session names who is heard. A second counts only when the same ayah and voice were named around it, and
a pause (20 dB below the loudest second) does not count. The level is plain power, not what the ear hears (LUFS), and it holds the volume of the phone: compare two voices of one run, never two runs.
"""
import argparse
import collections
import datetime
import math
import re
import subprocess
import sys
import time

APP = "com.javedab.tatmain"


def shell(device, command):
    return subprocess.run(["adb", "-s", device, "shell", command], capture_output=True, text=True, check=True).stdout


def who_is_heard(device):
    """The second on the phone's clock and what the media session names, such as "Yaseen · ayah 11, Ahmad Al Nufais, Quran"."""
    now, _, session = shell(device, "date +%s.%N; dumpsys media_session").partition("\n")
    named = re.search(rf"{re.escape(APP)}/.*?description=(.*?)\n", session, re.S)
    if not named:
        sys.exit(f"{APP} has no media session on {device}: start the player first")
    ayah, _, voice = named[1].removesuffix(", Quran").partition(", ")
    return float(now[:14]), (ayah, voice)


def levels(text, start, end):
    """The levels per second between two moments, of the output that logged the most of them. The phone logs in its own local time, so its zone must be the computer's."""
    most = []
    for block in text.split("Signal power history (resolution: 1000.0 ms):")[1:]:
        found = []
        for line in block.split("\n")[1:]:
            row = re.match(r"\s+(\d\d-\d\d \d\d:\d\d:\d\d\.\d+): (.*)", line)
            if not row:
                break
            at = datetime.datetime.strptime(f"{datetime.date.today().year}-{row[1]}", "%Y-%m-%d %H:%M:%S.%f").timestamp()
            found += [(at + i, float(level)) for i, level in enumerate(re.findall(r"-?\d+\.\d", row[2].split("sum")[0]))]
        found = [one for one in found if start <= one[0] <= end]
        most = max(most, found, key=len)
    if not most:
        sys.exit("Android logged no level for this time: did the player play, and is the phone in the time zone of this computer?")
    return most


def by_voice(heard, logged):
    voices = collections.defaultdict(list)
    for at, level in logged:
        around = {what for moment, what in heard if at - 1.6 <= moment <= at + 0.9}
        if len(around) == 1:
            voices[around.pop()].append(level)
    return voices


def mean(found):
    loud = [level for level in found if level > max(found) - 20]
    return 10 * math.log10(sum(10 ** (level / 10) for level in loud) / len(loud)), len(loud)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--device", required=True)
    parser.add_argument("--seconds", type=int, default=50)
    asked = parser.parse_args()
    heard, end = [], time.monotonic() + asked.seconds
    while time.monotonic() < end:
        heard.append(who_is_heard(asked.device))
        time.sleep(0.3)
    voices = by_voice(heard, levels(shell(asked.device, "dumpsys media.audio_flinger"), heard[0][0], heard[-1][0]))
    for (ayah, voice), found in voices.items():
        print("{:24} {:40} {:6.1f} dB over {} s".format(ayah, voice, *mean(found)))
    for voice in dict.fromkeys(voice for _, voice in voices):
        print("{:24} {:40} {:6.1f} dB over {} s".format("all", voice, *mean([level for key, found in voices.items() if key[1] == voice for level in found])))


if __name__ == "__main__":
    main()
