"""Lease only new, explicitly inventoried preview folders; never change Caddy or the live release."""
import hashlib
import json
import re
import secrets
import shlex

from context import run, sha, write, read
from compression import OPT

SSH = ["ssh", "-o", "ClearAllForwardings=yes", "-o", "BatchMode=yes", "-o", "ConnectTimeout=12", "g12"]
PUBLIC_ROOT = "/srv/hosting/tatmain/preview/store/public/objects"

# Fixed host/root and an ownership marker bound to the exact local inventory constrain remote mutations.
REMOTE = """
import hashlib, json, os, re, socket, stat, sys
from pathlib import Path
action, ident = sys.argv[1:]
receipt = json.load(sys.stdin)
spec = receipt["files"]
if not re.fullmatch("[0-9a-f]{32}", receipt["owner"]):
    raise SystemExit("Invalid preview ownership token")
if socket.gethostname() != "mail.zetunweb.com" or not re.fullmatch("[0-9a-f]{64}", ident):
    raise SystemExit("Unexpected module-preview host or identity")
root = Path("/srv/hosting/tatmain/preview/store/public/objects")
if root.resolve() != root or root.stat().st_uid != os.getuid():
    raise SystemExit("Preview object root is not the inspected operator-owned directory")
staged, published = root / (".milli-probe-stage-" + ident), root / ident
if not spec or len(spec) > 5 or hashlib.sha256(json.dumps(spec, sort_keys=True).encode()).hexdigest() != ident:
    raise SystemExit("Preview inventory does not match its immutable identity")
for row in spec:
    if not re.fullmatch("[A-Za-z0-9][A-Za-z0-9._-]*", row["name"]) or not 0 < row["bytes"] <= 40000000 or not re.fullmatch("[0-9a-f]{64}", row["sha256"]):
        raise SystemExit("Invalid preview inventory")
folder = staged if staged.exists() else published
marker = folder / ".milli-probe-owned"
if action == "stage":
    if staged.exists() or published.exists():
        raise SystemExit("Preview candidate already exists; refusing overwrite")
    folder = staged
    folder.mkdir(mode=0o750)
    (folder / marker.name).write_text(json.dumps(receipt, sort_keys=True))
    print(json.dumps({"created": ident}))
    raise SystemExit(0)
if action == "remove" and not staged.exists() and not published.exists():
    print(json.dumps({"already_absent": ident}))
    raise SystemExit(0)
if staged.exists() and published.exists():
    raise SystemExit("Both staged and published candidates exist; inspect before mutation")
if folder.resolve() != folder or folder.stat().st_uid != os.getuid() or not stat.S_ISREG(marker.lstat().st_mode) or json.loads(marker.read_text()) != receipt:
    raise SystemExit("Preview folder ownership differs; refusing mutation")
names = {row["name"] for row in spec}
for path in folder.iterdir():
    if path.name not in names | {marker.name} or not stat.S_ISREG(path.lstat().st_mode):
        raise SystemExit("Unexpected preview entry; refusing cleanup")
if action == "publish":
    if folder != staged:
        raise SystemExit("Candidate is not staged; refusing publication")
    if {p.name for p in folder.iterdir()} != names | {marker.name}:
        raise SystemExit("Incomplete preview upload")
    for row in spec:
        path = folder / row["name"]
        with path.open("rb") as stream:
            digest = hashlib.file_digest(stream, "sha256").hexdigest()
        if path.stat().st_size != row["bytes"] or digest != row["sha256"]:
            raise SystemExit("Preview upload checksum mismatch")
    staged.rename(published)
    print(json.dumps({"verified": len(spec), "bytes": sum(row["bytes"] for row in spec), "atomic_publish": True}))
elif action == "remove":
    for path in folder.iterdir():
        if path != marker:
            path.unlink()
    marker.unlink()
    folder.rmdir()
    print(json.dumps({"removed": ident}))
else:
    raise SystemExit("Unknown preview operation")
"""


def remote(action, lease):
    import subprocess
    command = SSH + [shlex.join(["python3", "-c", REMOTE, action, lease["id"]])]
    result = subprocess.run(command, input=json.dumps({"files": lease["files"], "owner": lease["owner"]}), capture_output=True, text=True, timeout=45)
    if result.returncode:
        raise RuntimeError(f"Fixed preview {action} failed: {result.stderr.strip()}")
    return json.loads(result.stdout)


def publish(output=OPT, variants=("good", "bad-compressed-hash", "bad-decoded-size")):
    receipt = output / "edge-leases.json"
    if receipt.exists() and any(not row.get("removed") for row in read(receipt)):
        raise RuntimeError("An earlier preview lease is still active; run edge-cleanup before retrying")
    leases = []
    write(receipt, leases)
    try:
        for kind in variants:
            folder = output / "Serve" / kind
            rows = []
            for path in sorted(folder.iterdir()):
                if path.is_symlink() or not path.is_file() or not re.fullmatch("[A-Za-z0-9][A-Za-z0-9._-]*", path.name):
                    raise RuntimeError("Only explicit regular preview payload files may be transferred")
                rows.append({"name": path.name, "bytes": path.stat().st_size, "sha256": sha(path)})
            ident = hashlib.sha256(json.dumps(rows, sort_keys=True).encode()).hexdigest()
            lease = {"kind": kind, "id": ident, "files": rows, "owner": secrets.token_hex(16)}
            leases.append(lease); write(receipt, leases)
            remote("stage", lease)
            run(["rsync", "-r", "--no-perms", "--no-owner", "--no-group", "--quiet", "-e", shlex.join(SSH[:-1]),
                 str(folder) + "/", f"g12:{PUBLIC_ROOT}/.milli-probe-stage-{ident}/"], timeout=180)
            lease["uploaded"] = remote("publish", lease)
            write(receipt, leases)
        return leases
    except BaseException:
        remove(output)
        raise


def remove(output=OPT):
    leases = read(output / "edge-leases.json")
    removed = []
    for lease in leases:
        if not lease.get("removed"):
            remote("remove", lease)
            lease["removed"] = True
            write(output / "edge-leases.json", leases)
        removed.append(lease["id"])
    return removed
