"""Decode audio on its original playback clock and pick voiced analysis windows. Windows are a diagnostic sample, not a speech detector."""
import subprocess

import numpy as np

RATE = 16000
WINDOW = 4 * RATE  # long enough for a stable voice vector, short enough to localise a change
HOP = 2 * RATE
FRAME = RATE // 40  # 25 ms
VOICED_RATIO = 0.8


def decode_bytes(data):
    """Decode any audio container held in memory to mono float32 at 16 kHz."""
    result = subprocess.run(
        ['ffmpeg', '-hide_banner', '-loglevel', 'error', '-nostdin', '-i', 'pipe:0',
         '-map', '0:a:0', '-vn', '-ac', '1', '-ar', str(RATE), '-f', 'f32le', 'pipe:1'],
        input=data, check=True, capture_output=True, timeout=900)
    samples = np.frombuffer(result.stdout, dtype='<f4')
    if samples.size < WINDOW:
        raise ValueError('Decoded audio is shorter than one analysis window')
    return samples


def decode(path):
    return decode_bytes(path.read_bytes())


def voiced_starts(samples):
    """Sample offsets of every window whose 25 ms frames are mostly above a level 20 dB under the loud part."""
    frames = samples[:samples.size // FRAME * FRAME].reshape(-1, FRAME)
    level = np.sqrt((frames.astype(np.float64) ** 2).mean(axis=1))
    threshold = np.percentile(level, 90) * 0.1
    if not threshold > 0:
        raise ValueError('Audio has no measurable level; no voiced windows can be chosen')
    voiced = level > threshold
    per_window = WINDOW // FRAME
    starts = [start for start in range(0, samples.size - WINDOW + 1, HOP)
              if voiced[start // FRAME:start // FRAME + per_window].mean() >= VOICED_RATIO]
    if not starts:
        raise ValueError('No voiced analysis window found in this audio')
    return np.array(starts)


def evenly(starts, count):
    """At most `count` window starts spread over the whole list, so a sample covers the whole recording."""
    picks = np.linspace(0, len(starts) - 1, min(count, len(starts))).round().astype(int)
    return starts[picks]
