#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Asks QuranEnc for every ayah file of a reading: is it there, how big is it, at which bitrate and so how long does it last. Reads only the head of each, 8 KB or as far as its tag goes. Ten requests a second at most; goes on where it stopped.

    quranenc_files.py OUT KEY [KEY ...]     writes OUT/<key>.txt: ayah in the whole Quran|SSSAAA|status|bytes|kbps|seconds

The seconds are bytes without the tag at the bitrate of the first frame, so they are close and not exact. A size alone says nothing here: one reading mixes 128, 192 and 320 kbps.
"""
import http.client
import queue
import sys
import threading
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]
TEXT = ROOT / "shared/build/generated/appResources/files/quran/translations/en.sahih.txt"  # only for how many ayat a surah has
KBPS = {1: (0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320), 2: (0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160)}  # layer 3 of MPEG 1 and 2
EVERY = 0.1  # seconds between two requests, all connections together


def frame(head):
    """Bytes of the tag before the sound and the bitrate of the first frame, None when the frame lies behind the bytes we have."""
    tag = 10 + sum(byte << shift for byte, shift in zip(head[6:10], (21, 14, 7, 0))) if head[:3] == b"ID3" else 0
    for i in range(tag, len(head) - 3):
        if head[i] == 0xFF and head[i + 1] & 0xE6 == 0xE2:
            step = head[i + 2] >> 4
            if 0 < step < 15:
                return i, KBPS[1 if head[i + 1] >> 3 & 3 == 3 else 2][step]
    return tag, None


def part(line, key, name, length):
    line.request("GET", f"/data/audio/{key}/{name}.mp3", headers={"User-Agent": "audio-check/1.0", "Range": f"bytes=0-{length - 1}"})
    reply = line.getresponse()
    if reply.status == 200:
        raise OSError("the server sends the whole file and not the part that was asked for")
    return reply, reply.read()


def main():
    out, keys = Path(sys.argv[1]), sys.argv[2:]
    out.mkdir(parents=True, exist_ok=True)
    names = ["".join(part.zfill(3) for part in line.split("|", 2)[:2]) for line in TEXT.read_text().splitlines() if line[:1].isdigit()]
    if len(names) != 6236:
        sys.exit(f"{TEXT} holds {len(names)} ayat and not 6236. Build the app once.")
    todo, lock, free = queue.Queue(), threading.Lock(), [time.monotonic()]
    for key in keys:
        file = out / f"{key}.txt"
        had = {line.split("|")[1] for line in file.read_text().splitlines()} if file.exists() else set()
        for number, name in enumerate(names, 1):
            if name not in had:
                todo.put((key, number, name))
    failed = []

    def work():
        line = None
        while True:
            try:
                key, number, name = todo.get_nowait()
            except queue.Empty:
                return
            for _ in range(6):
                with lock:
                    at = free[0] = max(free[0] + EVERY, time.monotonic())
                time.sleep(max(0, at - time.monotonic()))
                try:
                    line = line or http.client.HTTPSConnection("d.quranenc.com", timeout=20)
                    reply, head = part(line, key, name, 8192)
                    if reply.status == 429 or reply.status >= 500:
                        raise ConnectionError(reply.status)
                    size = int((reply.getheader("Content-Range") or "/0").split("/")[1])
                    tag, kbps = frame(head) if reply.status == 206 else (0, None)
                    if tag and not kbps:  # a long tag, such as one with a picture
                        reply, head = part(line, key, name, tag + 2048)
                        tag, kbps = frame(head)
                    with lock, (out / f"{key}.txt").open("a") as file:
                        file.write(f"{number}|{name}|{reply.status}|{size}|{kbps or ''}|{(size - tag) / kbps / 125:.2f}\n" if kbps else f"{number}|{name}|{reply.status}|{size}||\n")
                    if reply.status != 206:
                        line = None
                    break
                except (OSError, http.client.HTTPException):
                    line = None
                    time.sleep(5)
            else:
                failed.append(f"{key} {name}")

    threads = [threading.Thread(target=work) for _ in range(6)]
    for thread in threads:
        thread.start()
    for thread in threads:
        thread.join()
    if failed:
        sys.exit(f"{len(failed)} files gave no answer, run it again: {failed[:10]}")
    print("every file asked:", *keys)


if __name__ == "__main__":
    main()
