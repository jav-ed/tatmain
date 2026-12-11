"""Bound a speech-timing pilot to one explicit short PCM clip; originals are never converted or changed here."""
import hashlib
import io
from pathlib import Path
import wave


def clip(path: Path, maximum_seconds=30):
    if maximum_seconds not in (30, 45, 180, 300):
        raise ValueError('Explicit pilot duration must be 30, 45, 180 or 300 seconds')
    maximum_bytes = (2 if maximum_seconds in (30, 45) else 10) * 1024 * 1024
    if path.is_symlink() or not path.is_file() or not 44 < path.stat().st_size <= maximum_bytes:
        raise ValueError(f'Use a regular analysis WAV within {maximum_bytes} bytes and {maximum_seconds} seconds')
    with path.open('rb') as source:
        raw = source.read(maximum_bytes + 1)
    if len(raw) > maximum_bytes:
        raise ValueError('WAV grew beyond the explicit pilot byte bound while reading')
    try:
        audio = wave.open(io.BytesIO(raw), 'rb')
    except (wave.Error, EOFError):
        raise ValueError('The clip is not a complete PCM WAV container') from None
    with audio:
        if (audio.getnchannels(), audio.getsampwidth(), audio.getframerate(), audio.getcomptype()) != (1, 2, 16000, 'NONE'):
            raise ValueError('The pilot needs a separate mono 16 kHz signed 16-bit PCM WAV clip; preserve the original')
        frames = audio.getnframes()
        if not 0 < frames <= maximum_seconds * 16000:
            raise ValueError(f'The pilot is limited to 0..{maximum_seconds} seconds: frames={frames}, sample_rate=16000')
        if len(audio.readframes(frames + 1)) != frames * 2:
            raise ValueError('WAV frame count differs from the available PCM bytes')
    return raw, {'sha256': hashlib.sha256(raw).hexdigest(), 'bytes': len(raw), 'frames': frames,
                 'sample_rate': 16000, 'duration_seconds': frames / 16000}
