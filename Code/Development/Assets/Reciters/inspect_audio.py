"""Verify complete source audio and measure timing fit without reading or changing Quran text."""
import hashlib
import json
import math
from pathlib import Path
import re
import subprocess
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import assets_library  # noqa: F401  (puts the tools of Quran_Resources on the import path)
from check_timings import assess, loudness
from fetch_mp3quran import check_times
from Reciters.lead_in_row import without_lead_in


def inspect(path, receipt, raw_times, surah, ayah_count):
    sha, md5 = hashlib.sha256(), hashlib.md5()
    with path.open("rb") as source:
        while chunk := source.read(1024 * 1024):
            sha.update(chunk)
            md5.update(chunk)
    tag = (receipt["etag"] or "").strip('"')
    if re.fullmatch(r"[a-f0-9]{32}", tag) and md5.hexdigest() != tag:
        raise ValueError(f"Source CDN checksum differs: surah={surah}, ETag={tag}, MD5={md5.hexdigest()}")
    probe = subprocess.run(["ffprobe", "-v", "error", "-show_streams", "-show_format", "-of", "json", str(path)], capture_output=True, text=True)
    if probe.returncode < 0:
        raise RuntimeError(f"Source audio probe was terminated; inspect the host before retrying: surah={surah}, exit={probe.returncode}")
    if probe.returncode != 0 or probe.stderr:
        raise ValueError(f"Source audio probe reported a media error: surah={surah}, exit={probe.returncode}, {probe.stderr[:2000]}")
    media = json.loads(probe.stdout)
    streams = [row for row in media["streams"] if row["codec_type"] == "audio"]
    if len(streams) != 1 or streams[0]["codec_name"] != "mp3":
        raise ValueError(f"Source must contain exactly one MP3 audio stream: surah={surah}")
    seconds = float(media["format"]["duration"])
    if not math.isfinite(seconds) or seconds <= 0:
        raise ValueError(f"Source audio has no positive finite duration: surah={surah}, seconds={seconds}")
    envelope = loudness(path)  # Decodes the entire file in bounded PCM blocks, rejecting decoder errors.
    # The verdict that decides whether a surah can start at an ayah in the app: the build writes every rejected surah into the voice's withoutTimes (GenerateReciterCatalogue.kt).
    # The gates run in this order and the first that fails wins: no table; the count and the order of the rows (check_times of Quran_Resources: a table it refuses never reaches
    # the next two gates, so timing_fit stays null); the end of the table against the end of the file; the pauses. Catalogue/timing_gaps.py reads these four wordings and stops on a new one.
    # What the rejections are, how many, and what is open: Project_Manag/Docs/Assets/Reciters/known_Issues.md ("A surah that plays whole").
    # A lead-in row numbered 0 is the only row that is ever set aside (the owner's word, 2026-11-30), and by the one rule of lead_in_row.py that the app has too: Project_Manag/Docs/Assets/Reciters/timing_Lead_In_Row.md.
    reason = "No exact timing source in the verified provider snapshot." if raw_times is None else check_times(surah, ayah_count, raw_times)
    fit = None
    if reason is None:
        times = without_lead_in(json.loads(raw_times))
        gap = seconds - times[-1]["end_time"] / 1000
        if not -2 <= gap <= 30:
            reason = f"Last timing does not fit recording length: gap={gap:.3f}s"
        else:
            _, boundaries, actual, control, verdict = assess(envelope, times, surah)
            fit = {"boundaries": boundaries, "actual": actual, "control": control, "verdict": verdict}
            if verdict == "no match":
                reason = "Published timing boundaries do not match this recording's pauses"
    return {"sha256": sha.hexdigest(), "bytes": receipt["bytes"], "etag": receipt["etag"],
            "seconds": seconds, "bitrate": int(streams[0]["bit_rate"]),
            "timing_sha256": hashlib.sha256(raw_times).hexdigest() if raw_times is not None else None, "timing_bytes": len(raw_times) if raw_times is not None else 0,
            "timing_rejected": reason, "timing_fit": fit}
