# /// script
# requires-python = ">=3.11"
# dependencies = ["numpy"]
# ///
"""Find the surahs of one voice whose opening is a separate recording (an inserted A'udhu Billah or Bismillah).
The sign is an edit: a pause near the start that falls to digital silence, which a reciter's own pause in a room
never does. A jump in loudness or tone across the edit says the two parts sound different. It names candidates;
the owner's ear decides.

Kinds, strongest first: "edit, sounds different", "edit, sounds alike", "jump only" (no edit, only a change in
loudness or tone: most likely the reciter's own between ayat, not yet heard), "" (nothing found).

Only the first 3 MB of each surah file is downloaded (about 2.5 minutes), into Scratch/Audit/Audio_Issues/<voice>/,
and kept as WAV for listening (delete the folder when done). A cut file has no size or SHA-256 to compare with the
evidence, so nothing here may be adopted: it only says where to listen. Needs ffmpeg.

    uv run Code/Development/Assets/Reciters/Audio_Issues/opening_check.py --voice nufais \
        --url https://cdn.mp3quran.net/audio/ahmad-nufais/r1/ [--surahs 2 36]

Method, numbers and what it cannot see: Project_Manag/Docs/Investigation/Recitation_Audio_Issues/inserted_Openings.md.
"""
import argparse
import csv
import re
import subprocess
import sys
import time
import urllib.request
from pathlib import Path

REPO = Path(__file__).resolve().parents[5]
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
import assets_library  # noqa: F401,E402  (puts the tools of Quran_Resources on the import path)
import numpy as np  # noqa: E402
from Sound.decode import RATE, samples  # noqa: E402

# Only the opening is needed: 3 MB is about 150 s at 160 kbps.
DOWNLOAD_BYTES = 3 * 1024 * 1024
POLITE_PAUSE_SECONDS = 0.5
# An inserted opening ends within the first pauses; the ayat come after it.
GAPS_TO_TRY = 3
SEARCH_SECONDS = 40.0
AFTER_SECONDS = 30.0
MIN_PIECE_SECONDS = 2.0
# A pause is the level 15 dB under the voice for 0.25 s, in 50 ms steps. Not true silence:
# reverb fills a reciter's pauses (Nufais's dip only 12 to 15 dB), an edit seam is true silence.
PAUSE_BELOW_VOICE_DB = 15.0
MIN_GAP_SECONDS = 0.25
FRAME_SECONDS = 0.05
# An edit is digital silence: the known seams fell 75 and 112 dB under the voice, a reciter's own pauses
# 12 to 45 dB (Nufais, 2026-12-07).
EDIT_BELOW_VOICE_DB = 50.0
# One session does not jump this much across one pause (Nufais 36: +2.7 dB, -4.3 dB; 2: -5.2 dB tone).
FLAG_LOUDNESS_DB = 2.0
FLAG_PRESENCE_DB = 3.0


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--voice", required=True, help="folder name for this voice under Scratch/Audit/Audio_Issues/")
    parser.add_argument("--url", required=True, help="folder with one file per surah, named 001.mp3 to 114.mp3")
    parser.add_argument("--surahs", type=int, nargs="*", default=list(range(1, 115)))
    arguments = parser.parse_args()
    work = REPO / "Scratch" / "Audit" / "Audio_Issues" / arguments.voice
    work.mkdir(parents=True, exist_ok=True)
    base_url = arguments.url.rstrip("/") + "/"
    rows = []
    for surah in arguments.surahs:
        rows.append(check(surah, fetch_opening(base_url, surah, work)))
        print(format_row(rows[-1]), flush=True)
    write_csv(rows, work / "openings.csv")
    for kind in ("edit, sounds different", "edit, sounds alike", "jump only"):
        surahs = [row["surah"] for row in rows if row["kind"] == kind]
        print(f"{kind}: {len(surahs)} {surahs}")
    print(f"Table: {work / 'openings.csv'}")


def fetch_opening(base_url: str, surah: int, work: Path) -> Path:
    wav = work / f"{surah:03d}.wav"
    if wav.exists():
        return wav
    url = f"{base_url}{surah:03d}.mp3"
    request = urllib.request.Request(url, headers={"Range": f"bytes=0-{DOWNLOAD_BYTES - 1}"})
    with urllib.request.urlopen(request, timeout=60) as response:
        if response.status not in (200, 206):
            raise RuntimeError(f"Surah {surah}: HTTP {response.status} from {url}")
        mp3_bytes = response.read()
    time.sleep(POLITE_PAUSE_SECONDS)
    mp3 = work / f"{surah:03d}.mp3"
    mp3.write_bytes(mp3_bytes)
    # A cut MP3 ends mid-frame; FFmpeg decodes up to there and says so, so only its exit code counts.
    done = subprocess.run(["ffmpeg", "-v", "error", "-nostdin", "-y", "-i", str(mp3), "-c:a", "pcm_f32le", str(wav)],
                          capture_output=True, text=True)
    if done.returncode:
        raise RuntimeError(f"Surah {surah}: ffmpeg could not decode the opening of {url}: {done.stderr[-2000:]}")
    mp3.unlink()
    return wav


def check(surah: int, wav: Path) -> dict:
    length = duration(wav)
    gaps = pauses(wav, min(length, SEARCH_SECONDS))
    # The file's own silence before the first sound is no seam.
    start = gaps[0][1] if gaps and gaps[0][0] <= 0.05 else 0.0
    inner = [gap for gap in gaps if gap[0] > start + MIN_PIECE_SECONDS][:GAPS_TO_TRY]
    result = {"surah": surah, "seam": None, "before": None, "after": None, "depth": None,
              "loudness_jump": 0.0, "presence_jump": 0.0, "edit": False, "flag": False, "kind": "", "note": ""}
    compared = 0
    for gap_start, gap_end, depth in inner:
        after_end = min(length, gap_end + AFTER_SECONDS)
        if after_end - gap_end < MIN_PIECE_SECONDS:
            continue
        compared += 1
        before = loudness(wav, start, gap_start)
        after = loudness(wav, gap_end, after_end)
        presence_before = loudness(wav, start, gap_start, presence=True) - before
        presence_after = loudness(wav, gap_end, after_end, presence=True) - after
        edit = depth >= EDIT_BELOW_VOICE_DB
        jump = {"seam": (gap_start, gap_end), "before": before, "after": after, "depth": depth, "edit": edit,
                "loudness_jump": before - after, "presence_jump": presence_before - presence_after}
        flagged = abs(jump["loudness_jump"]) >= FLAG_LOUDNESS_DB or abs(jump["presence_jump"]) >= FLAG_PRESENCE_DB
        # The app needs where the inserted part ends: an A'udhu Billah and a Bismillah both inserted jump at
        # both pauses (Nufais 2: 3.6 s and 7.0 s), so the last pause of the strongest kind wins.
        if rank(edit, flagged) >= rank(result["edit"], result["flag"]):
            result.update(jump, flag=flagged)
    if compared == 0:
        result["note"] = "no pause to compare across (short surah or recited in one flow)"
        return result
    result["kind"] = {(True, True): "edit, sounds different", (True, False): "edit, sounds alike",
                      (False, True): "jump only", (False, False): ""}[(result["edit"], result["flag"])]
    return result


def rank(edit: bool, flagged: bool) -> int:
    return 2 * edit + flagged


def pauses(wav: Path, within: float) -> list[tuple[float, float, float]]:
    """Stretches where the 50 ms level stays PAUSE_BELOW_VOICE_DB under the voice (the 90th percentile of the
    levels), with how deep their quietest step falls under it. A pause still running at the end of the window is
    left out: it is no seam."""
    sound = samples(wav, start=0.0, length=within)
    step = int(RATE * FRAME_SECONDS)
    frames = sound[: len(sound) // step * step].reshape(-1, step).astype(np.float64)
    levels = 10 * np.log10(np.mean(frames**2, axis=1) + 1e-12)
    voice = np.percentile(levels, 90)
    quiet = levels < voice - PAUSE_BELOW_VOICE_DB
    found, run = [], None
    for index, is_quiet in enumerate(quiet):
        if is_quiet:
            run = index if run is None else run
            continue
        if run is not None and (index - run) * FRAME_SECONDS >= MIN_GAP_SECONDS:
            found.append((run * FRAME_SECONDS, index * FRAME_SECONDS, float(voice - levels[run:index].min())))
        run = None
    return found


def loudness(wav: Path, start: float, end: float, presence: bool = False) -> float:
    """Integrated loudness (EBU R128) of [start, end); with presence, of 2 to 5 kHz only (the tone of a voice)."""
    chain = "highpass=f=2000,lowpass=f=5000," if presence else ""
    done = subprocess.run(["ffmpeg", "-nostdin", "-nostats", "-v", "info", "-ss", f"{start:.3f}", "-t", f"{end - start:.3f}",
                           "-i", str(wav), "-af", f"{chain}ebur128=framelog=quiet", "-f", "null", "-"],
                          capture_output=True, text=True)
    values = re.findall(r"I:\s+(-?\d+(?:\.\d+)?) LUFS", done.stderr)
    if done.returncode or not values:
        raise RuntimeError(f"No loudness from ffmpeg for {wav} {start:.2f}-{end:.2f} s: {done.stderr[-1000:]}")
    return float(values[-1])


def duration(wav: Path) -> float:
    done = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(wav)],
                          capture_output=True, text=True)
    if done.returncode or not done.stdout.strip():
        raise RuntimeError(f"ffprobe could not read the length of {wav}: {done.stderr}")
    return float(done.stdout)


def format_row(row: dict) -> str:
    if row["seam"] is None:
        return f"{row['surah']:03d}        {row['note']}"
    return (f"{row['surah']:03d}  {row['kind']:22s}  pause {row['seam'][0]:6.2f}-{row['seam'][1]:6.2f} s, "
            f"{row['depth']:4.0f} dB deep  loudness {row['loudness_jump']:+5.1f} dB  tone {row['presence_jump']:+5.1f} dB")


def write_csv(rows: list[dict], path: Path) -> None:
    with path.open("w", newline="") as handle:
        writer = csv.writer(handle)
        writer.writerow(["surah", "kind", "pause_start_s", "pause_end_s", "pause_depth_db", "before_lufs",
                         "after_lufs", "loudness_jump_db", "presence_jump_db", "note"])
        for row in rows:
            seam = row["seam"] or (None, None)
            depth = None if row["depth"] is None else round(row["depth"], 1)
            writer.writerow([row["surah"], row["kind"], seam[0], seam[1], depth, row["before"], row["after"],
                             round(row["loudness_jump"], 2), round(row["presence_jump"], 2), row["note"]])


if __name__ == "__main__":
    main()
