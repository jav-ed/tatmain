#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Capture a real Android pinch across redraws on an open reader. Requires the local scrcpy 5.0.1 server."""
import argparse
from contextlib import contextmanager, closing
from pathlib import Path
import re
import secrets
import socket
import struct
import subprocess
import sys
import time

ROOT = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(ROOT / ".agents/skills/app-skills/Code/Device"))
from adb_tools import ensure_awake
from device import focused_window, label, layout, walk
from Install.update import select
from machine import ADB, app


def reader_window(device):
    # A full window dump can also contain focus records from an earlier ANR.
    windows = re.findall(r"mCurrentFocus=Window\{([^}]+)}", device.shell("dumpsys", "window", "displays"))
    if len(windows) != 1 or f" {app('android', 'package')}/" not in windows[0]:
        raise RuntimeError(f"Tatmain must be the focused app on {device.serial}. No further gestures sent.")
    return windows[0]


@contextmanager
def control(device, server):
    """Use a private, control-only scrcpy session. No stream, clipboard sync or power changes."""
    session = f"{secrets.randbits(31):08x}"
    remote = f"/data/local/tmp/scrcpy-{session}.jar"
    device.adb("push", str(server.resolve()), remote)
    try:
        port = int(device.adb("forward", "tcp:0", f"localabstract:scrcpy_{session}"))
        try:
            command = [ADB, "-t", device.transport, "shell", f"CLASSPATH={remote}", "app_process", "/",
                       "com.genymobile.scrcpy.Server", "5.0.1", f"scid={session}", "tunnel_forward=true",
                       "control=true", "audio=false", "video=false", "send_device_meta=false", "send_dummy_byte=true",
                       "clipboard_autosync=false", "power_on=false", "cleanup=false"]
            with subprocess.Popen(command, stdin=subprocess.DEVNULL) as process:
                try:
                    for _ in range(50):
                        if process.poll() is not None:
                            raise RuntimeError(f"scrcpy server stopped on {device.serial} with exit {process.returncode}")
                        time.sleep(.1)
                        with closing(socket.create_connection(("127.0.0.1", port), timeout=3)) as connection:
                            if connection.recv(1) == b"\0":
                                yield connection
                                return
                    raise TimeoutError(f"No scrcpy control handshake on {device.serial}")
                finally:
                    try:
                        process.wait(timeout=5)
                    except subprocess.TimeoutExpired:
                        process.terminate()
        finally:
            device.adb("forward", "--remove", f"tcp:{port}")
    finally:
        device.adb("shell", "rm", "-f", remote)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", required=True, help="serial of the device open on the reader")
    parser.add_argument("--server", required=True, type=Path, help="trusted scrcpy-server from the 5.0.1 installation")
    parser.add_argument("out", type=Path, help="new directory below Scratch/Screenshots")
    args = parser.parse_args()
    if not args.server.is_file() or not args.out.resolve().is_relative_to(ROOT / "Scratch/Screenshots"):
        parser.error("Supply the local server file and a destination below Scratch/Screenshots")
    device = select(args.device)
    ensure_awake(device.serial)
    window = reader_window(device)
    tree = focused_window(layout(device.serial))
    if not any(" ayat · " in (label(node) or "") for node in walk(tree, visible=True)):
        parser.error("Open a reading page with the surah header visible before running this check")
    args.out.mkdir(parents=True, exist_ok=False)

    def capture(step):
        device.confirm()
        if reader_window(device) != window:
            raise RuntimeError("The active Tatmain window changed during the zoom check")
        png = subprocess.check_output([ADB, "-t", device.transport, "exec-out", "screencap", "-p"], timeout=15)
        if reader_window(device) != window or not png.startswith(b"\x89PNG\r\n\x1a\n"):
            raise RuntimeError(f"Cannot verify the reader capture at {step}")
        dimensions = struct.unpack(">II", png[16:24])
        (args.out / f"{step}.png").write_bytes(png)
        return dimensions

    width, height = capture("start")
    if width >= height:
        parser.error("Use a portrait device for this check")
    with control(device, args.server) as connection:
        def point(action, finger, radius):
            # scrcpy 5.0.1 control_msg.c, INJECT_TOUCH_EVENT. The server combines the two finger IDs.
            x = round(width * (0.5 + (1 if finger else -1) * radius))
            connection.sendall(struct.pack(">BBQiiHHHII", 2, action, finger, x, height // 2, width, height, 65535, 0, 0))

        if reader_window(device) != window:
            raise RuntimeError("Reader lost focus before the gesture")
        down, move, cancel = 0, 2, 3
        point(down, 0, .16)
        try:
            point(down, 1, .16)
            for start, end, phase in ((.16, .19, "partial"), (.19, .23, "spread"), (.23, .12, "reverse")):
                for step in range(1, 9):
                    time.sleep(.05)
                    for finger in (0, 1):
                        point(move, finger, start + (end - start) * step / 8)
                time.sleep(.3)
                if capture(phase) != (width, height):
                    raise RuntimeError("Screen rotated during the gesture")
        finally:
            # Android cancellation is consumed. A normal lift here would save the last preview.
            point(cancel, 0, .12)
        time.sleep(.6)
        capture("cancel")


if __name__ == "__main__":
    main()
