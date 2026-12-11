"""Reference sets that show what the same reciter, other reciters and a codec change score on these models."""
from pathlib import Path
import subprocess
import sys

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from reference import recorded
from decode import WINDOW, decode, decode_bytes, evenly, voiced_starts

# Other surahs of the same MP3Quran set (221): the same voice, a different day and text.
KURDI_SURAHS = (36, 55, 67)
KURDI_WINDOWS = 150

# Eight other reciters, one per-ayah edition each. Surah 5 ayahs 1 to 20 serve only as audio of a
# different voice; no text is read.
CLOUD_EDITIONS = ('ar.abdurrahmaansudais', 'ar.ahmedajamy', 'ar.alafasy', 'ar.hudhaify',
                  'ar.husary', 'ar.mahermuaiqly', 'ar.saoodshuraym', 'ar.shaatree')
CLOUD_AYAHS = range(1, 21)
CLOUD_WINDOWS = 60

CODEC_SURAH = 67


def kurdi_path(surah):
    return recorded(f'Audio/MP3Quran/raad-kurdi-r1/{surah:03}.mp3')[0]


def same_voice():
    """(label, samples, window starts) for other surahs of the same reciter set."""
    for surah in KURDI_SURAHS:
        samples = decode(kurdi_path(surah))
        yield f'kurdi_{surah:03}', samples, evenly(voiced_starts(samples), KURDI_WINDOWS)


def other_reciters():
    """(label, samples, window starts) for eight other reciters."""
    for edition in CLOUD_EDITIONS:
        parts = [decode(recorded(f'Audio/AlQuranCloud/{edition}-64kbps/005{ayah:03}.mp3')[0]) for ayah in CLOUD_AYAHS]
        samples = np.concatenate(parts)
        yield edition, samples, evenly(voiced_starts(samples), CLOUD_WINDOWS)


def codec_pair():
    """The same Al-Kurdi moments before and after squeezing them like the per-ayah editions (64 kbps, 22.05 kHz,
    stereo). Cosine between the two shows how much the codec alone moves a voice vector, so a gap to the
    other reciters cannot be blamed on the file format without this number."""
    path = kurdi_path(CODEC_SURAH)
    original = decode(path)
    encoded = subprocess.run(
        ['ffmpeg', '-hide_banner', '-loglevel', 'error', '-nostdin', '-i', str(path), '-map', '0:a:0', '-vn',
         '-ac', '2', '-ar', '22050', '-b:a', '64k', '-c:a', 'libmp3lame', '-f', 'mp3', 'pipe:1'],
        check=True, capture_output=True, timeout=300).stdout
    copy = decode_bytes(encoded)
    # The encoder adds a little padding, so the last window may lie past the end of the shorter file.
    starts = evenly(voiced_starts(original), KURDI_WINDOWS)
    starts = starts[starts + WINDOW <= min(original.size, copy.size)]
    if starts.size < 50:
        raise ValueError('Codec comparison kept fewer than 50 windows')
    return original, copy, starts
