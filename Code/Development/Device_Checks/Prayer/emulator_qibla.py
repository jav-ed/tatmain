#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = ["geographiclib==2.1", "pygeomag==1.1.0"]
# ///
"""Exercise a city already selected in Tatmain on a disposable Android 14 emulator."""
import argparse
import datetime
import math
import re
import subprocess
import sys
import time
from pathlib import Path

from geographiclib.geodesic import Geodesic
from pygeomag import GeoMag

from qibla import KAABA

ROOT = Path(__file__).resolve().parents[4]
sys.path.insert(0, str(ROOT / ".agents/skills/app-skills/Code/Device"))
import device  # noqa: E402


def reference(city, country):
    places = ROOT / "shared/src/commonMain/composeResources/files/places/cities.tsv"
    rows = [line.split("\t") for line in places.read_text().splitlines() if line.startswith(f"{city}\t{country}\t")]
    if len(rows) != 1:
        raise ValueError(f"Expected one offline entry for {city}, {country}. Found {len(rows)}.")
    lat, lon = map(float, rows[0][2:4])
    result = Geodesic(6371000, 0).Inverse(lat, lon, *KAABA)
    day = datetime.date.today()
    year = day.year + (day.timetuple().tm_yday - 1) / 365.25
    field = GeoMag().calculate(glat=lat, glon=lon, alt=0, time=year)
    return result["azi1"] % 360, result["s12"] / 1000, field


def screen(serial):
    _, _, window = device.snapshot(serial, argparse.Namespace())
    return "\n".join(filter(None, (device.label(n) for n in device.walk(window, visible=True))))


def pose(serial, field, heading, tilt=0, ratio=1):
    # Rotate the model field into device axes. The screen faces up when tilt is zero.
    t = math.radians(tilt)
    h = math.radians(heading - field.d)
    y, z = field.h / 1000 * math.cos(h), -field.z / 1000
    acceleration = (0, 9.80665 * math.sin(t), 9.80665 * math.cos(t))
    magnetic = (-field.h / 1000 * math.sin(h), y*math.cos(t) + z*math.sin(t), z*math.cos(t) - y*math.sin(t))
    for sensor, values in (("acceleration", acceleration), ("magnetic-field", [ratio*v for v in magnetic])):
        for suffix in ("", "-uncalibrated"):
            data = ":".join(f"{v:.5f}" for v in values)
            status = subprocess.check_output(["adb", "-s", serial, "emu", "sensor", "set", sensor + suffix, data], text=True)
            if status.strip() != "OK":
                raise RuntimeError(f"Cannot set {sensor}{suffix}: {status}")


def check(serial, bearing, heading, expected):
    deadline = time.monotonic() + 30
    turn = (bearing - heading + 180) % 360 - 180
    while time.monotonic() < deadline:
        text = screen(serial)
        match = re.search(r"Turn (left|right) (?:about )?(\d+)°", text)
        if expected:
            fixed = expected != "Close to the Qibla"
            mode = "Fixed diagram" if fixed else "Live compass"
            if mode in text and expected in text and not match and "Facing the Qibla" not in text and f"{round(bearing) % 360}°" in text:
                print(f"{heading:.1f}°: {expected}", flush=True)
                return
        elif match:
            delta = int(match[2]) * (-1 if match[1] == "left" else 1)
            if abs(delta - turn) <= 3 and "Approximate direction" in text:
                print(f"{heading:.1f}°: expected {turn:+.2f}°, saw {match[0]}", flush=True)
                return
        time.sleep(.5)
    raise RuntimeError(f"Expected {expected or f'{turn:+.2f}°'} at {heading:.1f}°. Last layout:\n{text}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", required=True)
    parser.add_argument("city")
    parser.add_argument("country", help="Two-letter country code from cities.tsv")
    parser.add_argument("--sweep", action="store_true", help="Also test field loss, recovery, tilt and north crossing.")
    args = parser.parse_args()
    serial = args.device
    if not re.fullmatch("emulator-[0-9]+", serial) or device.adb(serial, "shell", "getprop", "ro.kernel.qemu").strip() != "1":
        parser.error("Use a disposable emulator started with --read-only.")
    bearing, distance, field = reference(args.city, args.country)
    page = screen(serial)
    # The preview keeps sampling. Opening the full diagram stops the sensors.
    sampling = "View diagram" in page
    if not sampling or not any(line.startswith(f"Saved · {args.city},") for line in page.splitlines()):
        raise ValueError(f"Open the live Qibla page with {args.city} selected.")
    reference_line = f"{round(bearing) % 360}°\nFrom true north\n{round(distance):,} km"
    if "Live compass" not in page:
        pose(serial, field, bearing - 45)
        check(serial, bearing, bearing - 45, None)
        page = screen(serial)
    if reference_line not in page:
        raise AssertionError(f"Expected {reference_line}. Got:\n{page}")
    print(f"{args.city}: verified {reference_line}", flush=True)
    cases = [(bearing, 0, 1, "Close to the Qibla"), (bearing - 45, 0, 1, None), (bearing + 45, 0, 1, None)]
    if args.sweep:
        cases += [
            (bearing + 45, 0, .71, "Move away from magnets"),
            (bearing + 45, 0, .81, "Move away from magnets"),
            (bearing + 45, 0, 1, None),
            (bearing + 45, 55, 1, "Hold your phone flat"),
            (bearing + 45, 0, 1, None),
            (359, 0, 1, None), (1, 0, 1, None),
        ]
    for heading, tilt, ratio, expected in cases:
        pose(serial, field, heading, tilt, ratio)
        # A step change in magnetic north takes time to reach the emulator's fused heading.
        time.sleep(2 if ratio != 1 else 5)
        check(serial, bearing, heading, expected)


if __name__ == "__main__":
    main()
