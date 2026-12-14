"""Inventory Tatmain feature UI and flag new local style or interaction decisions for review."""

import argparse
import re
import subprocess
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
FEATURE = "shared/src/commonMain/kotlin/com/example/quran/feature"
# Keep the original line numbers, and never print screen copy or string literals in diagnostics.
NON_CODE = re.compile(r'""".*?"""|"(?:[^"\\]|\\.)*"|/\*.*?\*/|//[^\n]*', re.S)
DP = r"(?<![\w.])(?:[1-9]\d*(?:\.\d+)?|0\.\d+)\.dp\b"
RULES = {
    "color": r"\bColor\s*\(\s*0[xX][\da-fA-F_]+|\bColor\.(?!Transparent|Unspecified)[A-Z]\w*",
    "type": r"(?<![\w.])\d+(?:\.\d+)?\.sp\b",
    "dimension": DP,
    "motion": r"\b(?:tween|motionSpec)(?:<\w+>)?\(\s*(?:\w+\s*=\s*)?\d+",
    "interaction": r"\.(?:clickable|combinedClickable|selectable|toggleable)\s*[(\{]",
    "primitive": r"\bBasicTextField\s*\(|\bcom\.composeunstyled\.\w+",
}
USAGE = {
    "shared component": r"com\.example\.quran\.core\.design\.components\.",
    "shared spacing": r"\bSpacing\.",
    "theme": r"\bQuranTheme\.",
    "literal spacing": r"\b(?:padding|spacedBy|PaddingValues)\s*\([^()]*?" + DP,
    "literal corners": r"\bRoundedCornerShape\s*\([^()]*?" + DP,
}


def git(*args):
    return subprocess.check_output(["git", *args], cwd=ROOT, text=True)


def code(text):
    return NON_CODE.sub(lambda m: "\n" * m[0].count("\n"), text)


def findings(source):
    for rule, pattern in RULES.items():
        for match in re.finditer(pattern, source):
            yield (rule, re.sub(r"\s+", "", match[0])), source.count("\n", 0, match.start()) + 1


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--since", metavar="REF", help="report new occurrences compared with a Git revision")
    parser.add_argument("--details", action="store_true", help="show file and line for each candidate")
    args = parser.parse_args()
    files = git("ls-files", "-co", "--exclude-standard", "--", FEATURE).splitlines()
    current = {f: code((ROOT / f).read_text()) for f in files if f.endswith(".kt") and (ROOT / f).is_file()}
    ui = {f: s for f, s in current.items() if "@Composable" in s}
    if not ui:
        parser.error(f"No composables found under {FEATURE}. Check the source path before trusting the audit.")
    screens = {f: s for f, s in ui.items() if f.endswith("Screen.kt")}
    print(f"Feature files containing @Composable ({len(ui)}) and *Screen.kt subset ({len(screens)})")
    for name, pattern in {**USAGE, **RULES}.items():
        counts = [sum(bool(re.search(pattern, s)) for s in fileset.values()) for fileset in (ui, screens)]
        print(f"{name:20} {counts[0]:4} {counts[1]:4}")

    existing = set()
    if args.since:
        rev = git("rev-parse", "--verify", "--end-of-options", args.since + "^{commit}").strip()
        existing = set(git("ls-tree", "-r", "--name-only", rev, "--", FEATURE).splitlines())
        changed = set(git("diff", "--name-only", rev, "--", FEATURE).splitlines())
        print(f"New candidates since {rev[:10]} (includes untracked features)")
    # Compare per-file occurrences so reformatting and line moves do not need a baseline file.
    locations = defaultdict(list)
    for path, source in sorted(current.items()):
        prior = Counter()
        if path in existing:
            if path not in changed:
                continue
            prior.update(key for key, _ in findings(code(git("show", f"{rev}:{path}"))))
        for key, line in findings(source):
            if prior[key]:
                prior[key] -= 1
                continue
            locations[key].append((path, line))

    for (rule, value), hits in sorted(locations.items()):
        if args.details or args.since:
            for path, line in hits:
                print(f"{path}:{line}  {rule}  {value}")
        elif len({path for path, _ in hits}) >= 3:
            print(f"{rule:16} {value:24} {len(hits)} uses")
    print("Review shared patterns by purpose. Local drawings, export geometry and special gestures can be intentional.")
    return int(bool(args.since and locations))


if __name__ == "__main__":
    raise SystemExit(main())
