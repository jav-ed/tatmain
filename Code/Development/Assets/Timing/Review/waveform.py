"""Bounded, original-clock waveform evidence for the local review player; never derives or repairs an ayah boundary."""
from array import array
import subprocess
import sys


def envelope(sources, start_ms, end_ms):
    if not 0 <= start_ms < end_ms <= sources.metadata['duration_ms'] or end_ms - start_ms > 180_000:
        raise ValueError('Waveform needs an original-clock interval of at most three minutes')
    result = subprocess.run(['ffmpeg', '-hide_banner', '-loglevel', 'error', '-nostdin',
                             '-ss', str(start_ms / 1000), '-i', str(sources.audio), '-t', str((end_ms - start_ms) / 1000),
                             '-map', '0:a:0', '-vn', '-ac', '1', '-ar', '8000', '-f', 's16le', '-'],
                            capture_output=True, check=True, timeout=30)
    values = array('h'); values.frombytes(result.stdout)
    if sys.byteorder != 'little': values.byteswap()
    if not values:
        raise ValueError('Original-clock waveform decoder returned no samples')
    hop = 400  # Fifty-millisecond peaks stay lightweight and are only visual listening aids.
    return {'start_ms': start_ms, 'end_ms': end_ms, 'hop_ms': 50,
            'peaks': [round(max(abs(v) for v in values[i:i + hop]) / 32768, 5)
                      for i in range(0, len(values), hop)], 'boundary_approval': False}
