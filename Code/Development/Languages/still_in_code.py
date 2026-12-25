# /// script
# requires-python = ">=3.11"
# ///
"""Lists the texts that are still in the Kotlin code instead of the word files, by subject, so the next one to move can be chosen.

    uv run Code/Development/Languages/still_in_code.py            the count per subject
    uv run Code/Development/Languages/still_in_code.py prayer     the lines of one subject

It guesses: a literal that starts with a capital letter or holds a space counts as text. Error messages, comments, imports and the marks of the code are left out. So a count is a size, not a proof,
and "0" for a subject is worth a look at its screens.
"""
import re
import sys
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
PACKAGE = ROOT / "shared/src/commonMain/kotlin/com/example/quran"
LITERAL = re.compile(r'"((?:[^"\\]|\\.)*)"')
# What only a developer reads, or no one: errors, logs, names of keys, animation labels, paths of drawings.
NOT_SHOWN = re.compile(r'\b(error|require|requireNotNull|check|checkNotNull|println|Json|Regex|stroke|fill|lucideIcon|SerialName|\w*PreferencesKey|Suppress|OptIn)\s*[({]|label = "|Exception\(|^\s*(//|\*|/\*|import |package |@)')


def is_text(literal: str) -> bool:
    plain = re.sub(r"\$\{[^}]*\}|\$\w+", "", literal)
    if not re.search(r"[A-Za-z]{2}", plain) or re.search(r"https?:|[/_]\w|\.\w{2,4}$", plain):
        return False
    return " " in plain.strip() or bool(re.match(r"[A-Z][a-z]", plain))


def subject(path: Path) -> str:
    parts = path.relative_to(PACKAGE).parts
    return parts[1] if parts[0] in ("feature", "core", "entries") and len(parts) > 2 else parts[0].removesuffix(".kt")


wanted = sys.argv[1] if len(sys.argv) > 1 else None
counts: Counter[str] = Counter()
for file in sorted(PACKAGE.rglob("*.kt")):
    name = subject(file)
    for number, line in enumerate(file.read_text(encoding="utf-8").splitlines(), 1):
        if NOT_SHOWN.search(line) or not any(is_text(found) for found in LITERAL.findall(line)):
            continue
        counts[name] += 1
        if name == wanted:
            print(f"{file.relative_to(ROOT)}:{number}: {line.strip()[:160]}")
if wanted and wanted not in counts:
    sys.exit(f"No text found for the subject '{wanted}'. Subjects with text: {', '.join(sorted(counts))}")
if not wanted:
    for name, count in counts.most_common():
        print(f"{count:5} {name}")
    print(f"{counts.total():5} lines in all, about")
