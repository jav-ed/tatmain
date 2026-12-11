#!/usr/bin/env python3
# /// script
# requires-python = ">=3.11"
# ///
"""Prints where the website's features page and the app's feature catalogue disagree.

    uv run Code/Development/Features/website_drift.py

Two directions. The ids the page names are checked against the catalogue by the website's own
Code/Check/features_Sync.py, which is run as it is, so there is one set of rules. Added here is the other
way round: rows the catalogue calls built or partly built that the page does not name. The website is
only read, never written. Exit 1 when either list has a line.
"""
import re
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parents[3]
REPO_PATHS = REPO / "Project_Manag/Docs/Setup/internal_Repo_Paths.md"


def website() -> Path:
    # Sibling repositories are named by shortcut and resolved in one table, never by a path written here.
    match = re.search(r"^\| `Tatmain_Web` \| `([^`]+)` \|", REPO_PATHS.read_text(), re.M)
    if not match:
        raise SystemExit(f"website_drift: {REPO_PATHS} has no row for `Tatmain_Web`.")
    root = Path(match[1])
    if not (root / "Code/Check/features_Sync.py").is_file():
        raise SystemExit(f"website_drift: no Code/Check/features_Sync.py under {root}; the website moved or its check was renamed.")
    return root


def main() -> int:
    sys.path.insert(0, str(website() / "Code/Check"))
    # An import must not leave a __pycache__ in the website's repository.
    sys.dont_write_bytecode = True
    import catalogue
    import features_Sync

    print("The page against the catalogue:", flush=True)
    page_drift = features_Sync.main()

    named = {ident for ids in features_Sync.ids_by_group(features_Sync.TXT.read_text()).values() for ident in ids}
    # Q rows are standards every feature has to meet, not things a visitor is offered.
    unnamed = [row for row in catalogue.read() if row["status"] != "open" and row["id"] not in named and not row["id"].startswith("Q")]
    print("\nBuilt or partly built in the catalogue, not named on the page:")
    for row in unnamed:
        print(f"{row['id']:5} {row['status']:7} {row['name']}  ({row['page']})", flush=True)
    print(f"{len(unnamed)} rows", file=sys.stderr)
    return 1 if page_drift or unnamed else 0


if __name__ == "__main__":
    sys.exit(main())
