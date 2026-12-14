"""Check for CLI preview artifacts in a private Linux sandbox. Never signs in or publishes."""
from hashlib import sha256
from pathlib import Path
import shutil
import subprocess
import sys
import tarfile
import tempfile

HERE = Path(__file__).resolve().parent
SCRATCH = HERE.parents[4] / "Scratch" / "Investigation" / "Rive_CLI_1_14_1"
ARCHIVE = SCRATCH / "rive-linux-x64.tar.gz"
DIGEST = "017c67c11c2148165ed1cc2aaee787aa671074c04713b53fe2fe9df7d3848041"


def run(directory, *args):
    # No host home, display, credentials or network. A virtual display handles the live preview.
    subprocess.run([
        "bwrap", "--die-with-parent", "--unshare-all", "--clearenv",
        "--ro-bind", "/usr", "/usr", "--ro-bind", "/etc", "/etc",
        "--symlink", "usr/lib", "/lib", "--symlink", "usr/lib", "/lib64",
        "--symlink", "usr/bin", "/bin", "--dev", "/dev", "--proc", "/proc",
        "--tmpfs", "/tmp", "--bind", str(directory), "/work", "--chdir", "/work",
        "--setenv", "XDG_RUNTIME_DIR", "/work/runtime", "--setenv", "HOME", "/work/home",
        "--setenv", "LANG", "C.UTF-8", "--setenv", "PATH", "/work:/usr/bin",
        "--setenv", "LIBGL_ALWAYS_SOFTWARE", "1", "--", *args,
    ], check=True, timeout=25)


def check():
    if not ARCHIVE.is_file() or sha256(ARCHIVE.read_bytes()).hexdigest() != DIGEST:
        sys.exit(f"Expected the approved Rive CLI 1.14.1 Linux archive at {ARCHIVE} with SHA-256 {DIGEST}")
    directory = Path(tempfile.mkdtemp(dir=SCRATCH, prefix="check-"))
    print(f"Output under {directory}", flush=True)
    (directory / "runtime").mkdir(mode=0o700)
    (directory / "home").mkdir()
    with tarfile.open(ARCHIVE) as package:
        binary = package.getmember("rive")
        if not binary.isfile():
            sys.exit("Archive member rive must be a regular file")
        package.extract(binary, directory, filter="data")
    run(directory, "rive", "analytics", "off")
    for mode in ("Markup", "Script"):
        shutil.copytree(HERE / mode, directory / mode)
        run(directory, "rive", mode, "--verify")
        for frame in (0, 60, 120):
            run(directory, "rive", mode, f"--advance={frame}", f"--screenshot={mode}-{frame}.png")
        start, middle, end = [(directory / f"{mode}-{t}.png").read_bytes() for t in (0, 60, 120)]
        if start != end or start == middle:
            sys.exit(f"{mode} expected a moving sun and a matching loop boundary")
    # Change only the disposable copy and require the watcher to rebuild it.
    watcher = directory / "watch.sh"
    watcher.write_text("""#!/bin/bash
set -eu
cd /work
rive Markup >watch.log 2>&1 &
pid=$!
trap 'kill "$pid" 2>/dev/null || true' EXIT
await_build() {
    for attempt in {1..80}; do
        kill -0 "$pid"
        if [[ $(grep -c 'showing Harbour' watch.log) -ge "$1" ]]; then return; fi
        sleep .1
    done
    cat watch.log >&2
    exit 1
}
await_build 1
find /work -name '*.riv' >live-files
sed -i s/FFFFDA85/FFFFDD95/ Markup/scene.rml
await_build 2
find /work -name '*.riv' >>live-files
touch finished
""")
    watcher.chmod(0o700)
    run(directory, "dbus-run-session", "--", "kwin_wayland", "--virtual", "--width", "900",
        "--height", "640", "--no-lockscreen", "--no-kactivities", "--exit-with-session", "/work/watch.sh")
    if not (directory / "finished").is_file():
        sys.exit(f"Preview or hot reload failed. Check {directory}/watch.log")
    files = sorted(directory.rglob("*.riv"))
    during = (directory / "live-files").read_text().splitlines()
    if files or during:
        sys.exit(f"Revisit preview behavior. Files while live: {during}. Files after preview: {files}")
    print("Both loops rendered. Markup preview rebuilt on edit. No .riv was saved.")


if __name__ == "__main__":
    check()
