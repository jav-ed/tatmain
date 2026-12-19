#!/usr/bin/env -S uv run --script
"""Add the USB workload to a disposable source export. Never run this on a checkout or ship its APK."""
import argparse
from pathlib import Path
from shutil import copyfile

HERE = Path(__file__).resolve().parent


def prepare(root):
    root = root.resolve(strict=True)
    if not root.is_relative_to(Path("Scratch").resolve()) or (root / ".git").exists() or not (root / "gradlew").is_file():
        raise ValueError(f"Expected a disposable source export inside Scratch, got {root}")

    changes = {}

    def change(relative, old, new):
        path = (root / relative).resolve(strict=True)
        if not path.is_relative_to(root):
            raise ValueError(f"Benchmark source outside the export: {path}")
        original = path.read_text()
        if original.count(old) != 1 or new in original:
            raise ValueError(f"Expected exactly one unmodified {old!r} in {path}")
        changes[path] = original.replace(old, new)

    for name, prefix in [('Project_Manag/Docs/Setup/App_Skills/app_skills.toml', 'package = "'), ('gradle.properties', 'tatmain.applicationId=')]:
        package = prefix + "com.javedab.tatmain"
        change(name, package, package + ".scrollbench")
    change("androidApp/src/main/res/values/strings.xml", 'name="app_name">Tatmain<', 'name="app_name">Scroll check<')
    source = Path("androidApp/src/main/kotlin/com/example/quran")
    change(source / "QuranApplication.kt", "DownloadSupport(folder.absolutePath, downloadFetcher,",
           "DownloadSupport(folder.absolutePath, ScrollFetcher(downloadFetcher),")
    change(source / "MainActivity.kt", "        setContent {", "        prepareScrollBench()\n        setContent {")
    target = root / source / "ScrollBench.kt"
    if target.exists() or target.is_symlink():
        raise ValueError(f"Refusing to overwrite {target}")
    copyfile(HERE / "ScrollBench.kt", target)
    for path, content in changes.items():
        path.write_text(content)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("export", type=Path)
    prepare(parser.parse_args().export)
