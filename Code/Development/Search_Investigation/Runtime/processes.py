"""Owned child processes and Linux RSS snapshots; never touch an existing listener."""

import contextlib
import json
import os
import socket
import subprocess
import time
import urllib.error
import urllib.request
from pathlib import Path


def rss_tree(pid):
    rows, pending = [], [pid]
    while pending:
        current = pending.pop()
        try:
            status = dict(line.split(":", 1) for line in Path(f"/proc/{current}/status").read_text().splitlines())
            children = Path(f"/proc/{current}/task/{current}/children").read_text().split()
        except FileNotFoundError:
            continue
        rows.append({"pid": current, "name": status["Name"].strip(),
            "rss_mib": int(status.get("VmRSS", "0 kB").split()[0]) / 1024,
            "high_water_mib": int(status.get("VmHWM", "0 kB").split()[0]) / 1024})
        pending.extend(int(child) for child in children)
    return {"processes": rows, "resident_total_mib": sum(r["rss_mib"] for r in rows)}


@contextlib.contextmanager
def service(command, port, log_path, health="/health", env=None):
    with socket.socket() as probe:
        probe.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        probe.bind(("127.0.0.1", port))
    with log_path.open("wb") as log:
        child = subprocess.Popen(command, env=env, stdout=log, stderr=log, start_new_session=True)
        try:
            deadline = time.monotonic() + 45
            while True:
                if child.poll() is not None:
                    raise RuntimeError(f"Service exited {child.returncode}; inspect {log_path}")
                try:
                    with urllib.request.urlopen(f"http://127.0.0.1:{port}{health}", timeout=1) as response:
                        if response.status == 200:
                            break
                except (urllib.error.URLError, TimeoutError):
                    pass
                if time.monotonic() >= deadline:
                    raise TimeoutError(f"Service not healthy within 45s; inspect {log_path}")
                time.sleep(0.15)
            yield child
        finally:
            # Signal only this Popen child/session, then reap it, including on experiment failure.
            if child.poll() is None:
                os.killpg(child.pid, __import__("signal").SIGTERM)
                child.wait(timeout=30)
