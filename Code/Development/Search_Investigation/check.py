"""Repeat only the research type and documentation checks, without starting services."""

import subprocess

from common import HERE, OUTPUT, ROOT

subprocess.run(["uvx", "--from", "basedpyright==1.40.2", "basedpyright", "--pythonpath", str(OUTPUT / "Runtime/bin/python"),
    "--project", str(HERE / "pyrightconfig.json")], check=True, cwd=ROOT)
subprocess.run(["uv", "run", "--no-project", str(ROOT / ".agents/skills/app-skills/Code/Docs/check_links.py"),
    str(ROOT / "Project_Manag/Docs/Investigation/Search"), str(HERE / "readme.md"),
    str(ROOT / "Project_Manag/Docs/Descr/Features/Open/reading_And_Search.md"),
    str(ROOT / "Project_Manag/Docs/Setup/repos_List.md"),
    str(ROOT / "Project_Manag/Docs/Setup/internal_Repo_Paths.md")], check=True, cwd=ROOT)
