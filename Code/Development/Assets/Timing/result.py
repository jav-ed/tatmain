"""Derive numeric observations from separately retained raw output; ASR positions are not Quran word positions."""
import math


def word_units(reply):
    if not isinstance(reply, dict) or reply.get('success') is not True or not isinstance(reply.get('result'), dict):
        raise ValueError('Workers AI did not return a successful result object; inspect the retained raw service response')
    segments = reply['result'].get('segments')
    if not isinstance(segments, list) or not segments:
        raise ValueError('Whisper turbo supplied no segment array; no alternate model is used')
    words = []
    for index, segment in enumerate(segments):
        units = segment.get('words') if isinstance(segment, dict) else None
        if not isinstance(units, list) or not units:
            raise ValueError(f'Whisper turbo segment {index} supplied no word-timing array; phrase times cannot substitute')
        words.extend(units)
    return words


def word_times(words, seconds):
    result, previous_start, previous_end = [], -1.0, 0.0
    for index, word in enumerate(words):
        if not isinstance(word, dict):
            raise ValueError(f'Word observation {index} is not an object')
        start, end = word.get('start'), word.get('end')
        if any(isinstance(value, bool) or not isinstance(value, (int, float)) or not math.isfinite(value) for value in (start, end)):
            raise ValueError(f'Word observation {index} has missing/non-finite numeric start/end seconds')
        if not previous_start <= start < end or start < 0 or end > seconds + 1 / 16000:
            raise ValueError(f'Word observation {index} has unordered/out-of-clip bounds: start={start}, end={end}, duration={seconds}')
        result.append({'observation_index': index, 'start_seconds': start, 'end_seconds': end,
                       'overlaps_previous': index > 0 and start < previous_end})
        previous_start, previous_end = start, end
    return result


def owned_word_times(words, seconds, core):
    """Strict timing for the words a window owns (midpoint inside its core, in clip seconds). The context seconds around a
    core may hold a zero-length word that merging never uses (seen 2026-10-29 at the start of a surah 36 window): it is
    listed, never repaired. Any other context irregularity and every owned irregularity still fails the window."""
    low, high = core
    owned, listed = [], []
    for index, word in enumerate(words):
        if not isinstance(word, dict):
            raise ValueError(f'Word observation {index} is not an object')
        start, end = word.get('start'), word.get('end')
        if any(isinstance(value, bool) or not isinstance(value, (int, float)) or not math.isfinite(value) for value in (start, end)):
            raise ValueError(f'Word observation {index} has missing/non-finite numeric start/end seconds')
        if low <= (start + end) / 2 < high:
            owned.append((index, word))
        elif start == end and 0 <= start <= seconds:
            listed.append({'observation_index': index, 'start_seconds': start, 'end_seconds': end})
        elif not 0 <= start < end <= seconds + 1 / 16000:
            raise ValueError(f'Context observation {index} outside the ownership core is irregular beyond a zero-length word: start={start}, end={end}')
    try:
        times = word_times([word for _, word in owned], seconds)
    except ValueError as error:
        raise ValueError('Owned words only: ' + str(error)) from error
    for row, (index, _) in zip(times, owned):
        row['observation_index'] = index
    return times, listed


def timing_audit(words, seconds, core=None):
    observations = []
    for index, word in enumerate(words):
        row = {'observation_index': index}
        for key in ('start', 'end'):
            value = word.get(key) if isinstance(word, dict) else None
            valid = type(value) in (int, float) and math.isfinite(value)
            row[key + '_seconds'] = value if valid else {'invalid_numeric_type': type(value).__name__}
        observations.append(row)
    listed = []
    try:
        if core is None:
            word_times(words, seconds)
        else:
            _, listed = owned_word_times(words, seconds, core)
    except ValueError as error:
        return {'format': 'speech-timing-audit/v1', 'valid': False, 'strict_error': str(error), 'observations': observations}
    audit = {'format': 'speech-timing-audit/v1', 'valid': True, 'observations': observations}
    if core is not None:
        audit.update(core_seconds=list(core), rejected_context_observations=listed)
    return audit
