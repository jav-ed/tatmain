#!/usr/bin/env -S uv run --script
"""Run the shared installer against a loopback-only Caddy serving the locally selected timing publication."""
import os
import socket
import ssl
import subprocess
import sys
import tempfile
import time
from pathlib import Path
from urllib.request import Request, urlopen

sys.path.append(str(Path(__file__).resolve().parents[3] / ".agents/skills/app-skills/Code"))
from Build.bounded_gradle import run_gradle
from machine import REPO, app

publication = (REPO / app("hosting", "publication_code")).resolve()
sys.path.insert(0, str(publication))
from Tls.provision import PASSWORD, provision

CONFIG = """{
    admin off
    persist_config off
    auto_https off
    skip_install_trust
}
https://127.0.0.1:{$QURAN_ASSET_PORT} {
    bind 127.0.0.1
    tls "{$QURAN_ASSET_CERT}" "{$QURAN_ASSET_KEY}"
    handle_path /adhan/timings/* {
        root * "{$QURAN_ASSET_ROOT}"
        file_server {
            precompressed br
        }
    }
}
"""


def verify_web(folder, port, cert):
    ctx = ssl.create_default_context(cafile=str(cert))
    for source in sorted(folder.glob("*.json")):
        if source.name == "brotli.json":
            continue
        sidecar = source.with_suffix(".json.br")
        for path, accept, expected, coding in [(source, "br", sidecar, "br"), (source, "identity", source, None),
                                                (sidecar, "identity", sidecar, None)]:
            url = f"https://127.0.0.1:{port}/adhan/timings/{path.name}"
            with urlopen(Request(url, headers={"Accept-Encoding": accept}), context=ctx, timeout=5) as response:
                if (response.status != 200 or response.url != url or response.headers.get("Content-Encoding") != coding
                        or response.read() != expected.read_bytes()):
                    raise ValueError(f"{path.name}: wrong representation for {accept}")
    print("Caddy verified browser, original and explicit Brotli bytes", flush=True)


def main():
    producer = publication.parent / "Static_Hosting/timing_brotli.py"
    created = subprocess.run(["uv", "run", str(producer)], check=True, stdout=subprocess.PIPE, text=True)
    stage = Path(created.stdout.splitlines()[-1])
    print(created.stdout, end="", flush=True)
    with tempfile.TemporaryDirectory(dir=REPO / "Scratch") as tmp:
        runtime = Path(tmp)
        cert, key, trust = provision(runtime)
        with socket.socket() as sock:
            sock.bind(("127.0.0.1", 0))
            port = sock.getsockname()[1]
        config = runtime / "Caddyfile"
        config.write_text(CONFIG)
        env = dict(os.environ, QURAN_ASSET_CERT=str(cert), QURAN_ASSET_KEY=str(key),
                   QURAN_ASSET_ROOT=str(stage / "public"), QURAN_ASSET_PORT=str(port))
        server = subprocess.Popen(["caddy", "run", "--config", str(config)], env=env)
        try:
            for _ in range(100):
                if server.poll() is not None:
                    raise RuntimeError(f"Local Caddy exited with {server.returncode}")
                try:
                    with socket.create_connection(("127.0.0.1", port), timeout=.5):
                        break
                except OSError:
                    time.sleep(.05)
            verify_web(stage / "public", port, cert)
            return run_gradle([":shared:brotliReview"], extra=[
                "--no-configuration-cache", f"-Pquran.review.port={port}", f"-Pquran.review.stage={stage}",
                f"-Pquran.review.trust={trust}", f"-Pquran.review.trustPassword={PASSWORD}",
            ], ready_wait_seconds=550)
        finally:
            server.terminate()
            server.wait(timeout=10)


if __name__ == "__main__":
    sys.exit(main())
