#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = ["geographiclib==2.1", "pygeomag==1.1.0"]
# ///
"""Cross-check a stationary Samsung in natural portrait. Coordinates stay in memory."""
import argparse
import datetime
import getpass
import re
import subprocess
from math import atan2, cos, degrees, hypot, sin
from statistics import mean

from geographiclib.geodesic import Geodesic
from pygeomag import GeoMag

# Same destination and spherical radius as Tatmain, solved independently by GeographicLib.
KAABA = (21.4225241, 39.8261818)


def recent(dump, sensor, now):
    block = re.search(rf"^{re.escape(sensor)}: last \d+ events\s*\n((?:\s*\d+ \(ts=.*\n)+)", dump, re.M)
    if not block:
        raise ValueError(f"No {sensor} history. Open the live compass on a supported Samsung.")
    rows = []
    for timestamp, values in re.findall(r"ts=([\d.]+),.*?\) (.+)", block[1]):
        if 0 <= now - float(timestamp) < 4:
            rows.append([float(v) for v in values.strip(", ").split(", ")])
    if len(rows) < 5:
        raise ValueError(f"Only {len(rows)} recent {sensor} readings. Keep the live compass open.")
    return rows


def report_heading(source, samples, declination, bearing):
    angle = atan2(mean(sin(v) for v in samples), mean(cos(v) for v in samples))
    heading = (degrees(angle) + declination) % 360
    turn = (bearing - heading + 180) % 360 - 180
    print(f"{source}: true heading {heading:.1f}°, turn {abs(turn):.1f}° {'left' if turn < 0 else 'right'}")


def compare(serial, latitude, longitude):
    def shell(*args):
        return subprocess.check_output(["adb", "-s", serial, "shell", *args], text=True)

    if not re.search(r"^\s*mRotation=0\b", shell("dumpsys", "window"), re.M):
        raise ValueError("This diagnostic requires the display in its natural portrait orientation.")
    if not -90 < latitude < 90 or not -180 <= longitude <= 180:
        raise ValueError("Invalid coordinates for a compass check.")
    sphere = Geodesic(6371000, 0).Inverse(latitude, longitude, *KAABA)
    if min(sphere["a12"], 180 - sphere["a12"]) < .001:
        raise ValueError("Too near the destination or its antipode for a reference direction.")
    ellipsoid = Geodesic.WGS84.Inverse(latitude, longitude, *KAABA)
    bearing = sphere["azi1"] % 360
    print(f"Sphere {bearing:.3f}°, {sphere['s12']/1000:.2f} km. WGS84 {ellipsoid['azi1']%360:.3f}°.")
    date = datetime.date.today()
    year = date.year + (date.timetuple().tm_yday - 1) / 365.25
    model = GeoMag().calculate(glat=latitude, glon=longitude, alt=0, time=year)
    dump = shell("dumpsys", "sensorservice")
    now = float(shell("cat", "/proc/uptime").split()[0])
    rotations = recent(dump, "Samsung Rotation Vector", now)
    magnetic = recent(dump, "AK09918C Magnetometer", now)
    gravity = recent(dump, "LSM6DSVTR Accelerometer", now)
    print(f"Rotation vector: {len(rotations)} samples, {sum(row[4] < 0 for row in rotations)} missing angular accuracy.")
    print(f"Magnetometer status: {sorted(set(int(row[3]) for row in magnetic))}")
    x, y, z = [mean(axis) for axis in list(zip(*gravity))[:3]]
    length = hypot(x, y, z)
    if not 9 < length < 11 or z / length < .95:
        raise ValueError("Rest the phone flat, screen facing up, and check again.")
    x, y, z = x / length, y / length, z / length
    # Project magnetic north into the horizontal plane using measured gravity.
    raw, strength = [], []
    for u, v, w, *_ in magnetic:
        vertical = u*x + v*y + w*z
        strength.append(hypot(u, v, w))
        raw.append(atan2(w*x - u*z, v - y*vertical))
    expected = model.f / 1000
    ratio = mean(strength) / expected
    print(f"Measured {min(strength):.1f}–{max(strength):.1f} µT. WMM-2025 {expected:.1f} µT ({ratio-1:+.1%}), declination {model.d:+.2f}°.")
    if abs(ratio - 1) > .20:
        print("Magnetic interference suspected. The following calculations are diagnostics only.")
    fused = [atan2(2*(i*j - k*w), 1 - 2*(i*i + k*k)) for i, j, k, w, _ in rotations]
    report_heading("Rotation vector", fused, model.d, bearing)
    report_heading("Accelerometer and magnetometer", raw, model.d, bearing)
    print("Both estimates use the local magnetic field. Check against an independent physical reference.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", required=True)
    args = parser.parse_args()
    point = getpass.getpass("Prayer place latitude and longitude, separated by a space: ")
    lat, lon = map(float, point.split())
    compare(args.device, lat, lon)
