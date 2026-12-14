"""Check the two local RML fixtures with the official CLI and compile with OpenRive offline."""
from hashlib import sha256
from pathlib import Path
import shutil
import subprocess
import sys
import tarfile
import tempfile

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parents[1]))
from Rive.CLI.preview import ARCHIVE, DIGEST, run
from dawn_rml import write

ROOT = HERE.parents[4]
SCRATCH = ROOT / "Scratch/Investigation"
SOURCE = SCRATCH / "Animation_Options/openrive"
NANOID = Path.home() / ".bun/install/cache/nanoid@5.1.16@@@1"


def prepare(work):
    # Check every source against the pinned Git object IDs before executing third-party code.
    for row in (HERE / "sources.tsv").read_text().splitlines():
        name, size, oid = row.split("\t")
        path = Path(name.removeprefix("packages/rive/"))
        source = SOURCE / path
        if not source.is_file() or source.stat().st_size != int(size):
            raise ValueError(f"Missing or unexpected OpenRive source {source}, expected {size} bytes")
        actual = subprocess.check_output(["git", "hash-object", source], text=True).strip()
        if actual != oid:
            raise ValueError(f"Unexpected OpenRive source {source}, expected Git object {oid}")
        (work / path).parent.mkdir(exist_ok=True, parents=True)
        shutil.copyfile(source, work / path)
    if not ARCHIVE.is_file() or sha256(ARCHIVE.read_bytes()).hexdigest() != DIGEST:
        raise ValueError(f"Expected approved Rive CLI 1.14.1 archive at {ARCHIVE}")
    with tarfile.open(ARCHIVE) as package:
        entry = package.getmember("rive")
        if not entry.isfile():
            raise ValueError("Invalid archive entry for rive")
        package.extract(entry, work, filter="data")
    for folder in ("home", "runtime", "Dawn"):
        (work / folder).mkdir(mode=0o700)
    shutil.copytree(NANOID, work / "node_modules/nanoid")
    shutil.copyfile(HERE / "compile.ts", work / "compile.ts")
    shutil.copytree(HERE.parent / "CLI/Markup", work / "Harbour")
    write(work / "Dawn/rive.yaml")


def main():
    work = Path(tempfile.mkdtemp(dir=SCRATCH, prefix="OpenRive-"))
    prepare(work)
    run(work, "rive", "analytics", "off")
    for name in ("Harbour", "Dawn"):
        run(work, "rive", name, "--verify")
    run(work, "/usr/local/bin/bun", "--no-install", "compile.ts")
    for name in ("Harbour", "Dawn"):
        output = work / f"{name}.riv"
        print(output, sha256(output.read_bytes()).hexdigest())


if __name__ == "__main__":
    main()
