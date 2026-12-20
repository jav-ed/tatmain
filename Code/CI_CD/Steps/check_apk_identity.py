#!/usr/bin/env -S uv run --script
"""Check the package and version of an actual APK against its source checkout, before distribution."""
import argparse
import re
import subprocess
import tomllib
from pathlib import Path
from zipfile import ZipFile

from apk_version import apk_version


ANDROID = "http://schemas.android.com/apk/res/android:"


def manifest_tree(aapt2: Path, apk: Path) -> dict:
    """The packaged manifest as nested elements, read from `aapt2 dump xmltree` (attributes by their android: name)."""
    output = subprocess.check_output([aapt2, "dump", "xmltree", "--file", "AndroidManifest.xml", apk], text=True)
    root = {"tag": "root", "attrs": {}, "children": []}
    stack = [(-1, root)]
    for line in output.splitlines():
        depth = len(line) - len(line.lstrip())
        text = line.strip()
        if text.startswith("E: "):
            while stack[-1][0] >= depth:
                stack.pop()
            element = {"tag": text[3:].split(" ")[0], "attrs": {}, "children": []}
            stack[-1][1]["children"].append(element)
            stack.append((depth, element))
        elif text.startswith("A: " + ANDROID):
            name = text[len("A: " + ANDROID):].split("(")[0]
            value = re.search(r'=(?:"([^"]*)"|(\S+))', text)
            stack[-1][1]["attrs"][name] = value.group(1) if value.group(1) is not None else value.group(2)
    return root


def walk(element: dict):
    yield element
    for child in element["children"]:
        yield from walk(child)


def check_launcher(aapt2: Path, apk: Path, direct_activity: str) -> str:
    """Exactly one launcher entry enabled by default (an activity, or since 2026-12-14 the alias of the chosen app icon),
    pointing at a declared activity; and the activity the scripts start directly is declared."""
    tree = manifest_tree(aapt2, apk)
    activities = {e["attrs"].get("name") for e in walk(tree) if e["tag"] == "activity"}
    if direct_activity not in activities:
        raise SystemExit(f"{apk}: {direct_activity} (android.activity of app_skills.toml) is not declared in the manifest")
    launchers = []
    for entry in walk(tree):
        if entry["tag"] not in ("activity", "activity-alias") or entry["attrs"].get("enabled") in ("false", "0x0"):
            continue
        filters = [f for f in entry["children"] if f["tag"] == "intent-filter"]
        if any({"android.intent.action.MAIN"} <= {c["attrs"].get("name") for c in f["children"] if c["tag"] == "action"}
               and "android.intent.category.LAUNCHER" in {c["attrs"].get("name") for c in f["children"] if c["tag"] == "category"} for f in filters):
            launchers.append(entry)
    if len(launchers) != 1:
        raise SystemExit(f"{apk}: expected exactly one launcher entry enabled by default, found {len(launchers)}: {[e['attrs'].get('name') for e in launchers]}")
    target = launchers[0]["attrs"].get("targetActivity", launchers[0]["attrs"].get("name"))
    if target not in activities:
        raise SystemExit(f"{apk}: the launcher {launchers[0]['attrs'].get('name')} points at {target}, which the manifest does not declare")
    return launchers[0]["attrs"].get("name")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("--source", type=Path, default=Path(__file__).resolve().parents[3])
    parser.add_argument("--aapt2", type=Path, required=True)
    parser.add_argument("--dev-build")
    parser.add_argument("--after-release", action="store_true")
    args = parser.parse_args()
    properties = dict(line.split("=", 1) for line in (args.source / "gradle.properties").read_text().splitlines() if line.startswith("tatmain."))
    android = tomllib.loads((args.source / "Project_Manag/Docs/Setup/App_Skills/app_skills.toml").read_text())["android"]
    version, code = apk_version(properties["tatmain.version"], args.dev_build, args.after_release)
    expected = {
        "name": properties["tatmain.applicationId"],
        "versionName": version,
        "versionCode": str(code),
    }
    output = subprocess.check_output([args.aapt2, "dump", "badging", args.apk], text=True)
    lines = output.splitlines()
    for prefix, fields in [("package", expected)]:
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
    launcher = check_launcher(args.aapt2, args.apk, android["activity"])
    print(f"{args.apk}: verified {expected['name']} {version} ({expected['versionCode']}), launcher {launcher}, direct start {android['activity']}")


if __name__ == "__main__":
    main()
