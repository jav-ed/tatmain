"""Prove static index delivery and local retained data separately from a search API."""

import argparse
import hashlib
import json
import os
import time
import urllib.request
from pathlib import Path

from common import OUTPUT, fixtures, load_vectors, save
from Runtime.processes import service

parser = argparse.ArgumentParser()
parser.add_argument("--binary", type=Path, required=True)
args = parser.parse_args()
folder = OUTPUT / "Caddy" / str(time.time_ns())
folder.mkdir(parents=True)
docs, _ = fixtures()
pack = folder / "pack.json"
pack.write_text(json.dumps({"documents": docs, "vectors": load_vectors()["documents"]}, ensure_ascii=False))
digest = hashlib.sha256(pack.read_bytes()).hexdigest()
config = folder / "Caddyfile"
config.write_text("{\n admin off\n auto_https off\n}\nhttp://127.0.0.1:19544 {\n root * " + str(folder) + "\n file_server\n}\n")
env = {**os.environ, "XDG_CONFIG_HOME": str(folder / "Config"), "XDG_DATA_HOME": str(folder / "Data")}
with service([str(args.binary), "run", "--config", str(config), "--adapter", "caddyfile"],
    19544, folder / "server.log", health="/pack.json", env=env):
    with urllib.request.urlopen("http://127.0.0.1:19544/pack.json") as response:
        downloaded = response.read()
    request = urllib.request.Request("http://127.0.0.1:19544/pack.json", headers={"Range": "bytes=0-63"})
    with urllib.request.urlopen(request) as response:
        range_status, segment = response.status, response.read()
if hashlib.sha256(downloaded).hexdigest() != digest or range_status != 206 or segment != downloaded[:64]:
    raise RuntimeError("Caddy static pack contract failed: full hash or byte range mismatch")
local = json.loads(downloaded)
if local["documents"] != docs:
    raise RuntimeError("Retained local pack lost source text after server shutdown")
save("caddy", {"full_download_sha256": digest, "pack_bytes": len(downloaded), "range_status": range_status,
    "exact_source_after_server_stop": True, "scope": "static synthetic vector pack, not mobile app or production TLS"})
print("Caddy static pack: hash, range download and retained exact sources passed")
