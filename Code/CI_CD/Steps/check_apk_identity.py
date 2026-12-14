#!/usr/bin/env -S uv run --script
"""Check the package and version of an actual APK against its source checkout, before distribution."""
import argparse
import re
import subprocess
import tomllib
from pathlib import Path
from zipfile import ZipFile


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("--source", type=Path, default=Path(__file__).resolve().parents[3])
    parser.add_argument("--aapt2", type=Path, required=True)
    args = parser.parse_args()
    properties = dict(line.split("=", 1) for line in (args.source / "gradle.properties").read_text().splitlines() if line.startswith("tatmain."))
    android = tomllib.loads((args.source / "app_skills.toml").read_text())["android"]
    version = properties["tatmain.version"]
    major, minor, patch = map(int, version.split("."))
    expected = {
        "name": properties["tatmain.applicationId"],
        "versionName": version,
        "versionCode": str(major * 10000 + minor * 100 + patch),
    }
    output = subprocess.check_output([args.aapt2, "dump", "badging", args.apk], text=True)
    lines = output.splitlines()
    for prefix, fields in [("package", expected), ("launchable-activity", {"name": android["activity"]})]:
        matches = [line for line in lines if line.startswith(prefix + ":")]
        if len(matches) != 1:
            raise SystemExit(f"{args.apk}: expected exactly one {prefix} in aapt2 badging, found {len(matches)}")
        found = dict(re.findall(r"(\w+)='([^']*)'", matches[0]))
        for field, value in fields.items():
            if found.get(field) != value:
                raise SystemExit(f"{args.apk}: {prefix}.{field} is {found.get(field)!r}, expected {value!r} from {args.source}")
    # Older builds can share this version code. Check the packaged resources before accepting a release.
    with ZipFile(args.apk) as archive:
        retired = {"hafs-nastaleeq.json", "hafsnastaleeq_ver10.json"}
        for name in archive.namelist():
            if Path(name).name.lower() in retired:
                raise SystemExit(f"{args.apk}: retired Nastaleeq JSON found at {name}. Rebuild from the approved sources.")
    print(f"{args.apk}: verified {expected['name']} {version} ({expected['versionCode']}) and launcher {android['activity']}")


if __name__ == "__main__":
    main()
