"""Append-only human review decisions, bound to exact originals; drafts and listening coverage never auto-approve an ayah."""
from datetime import datetime, timezone
import fcntl
import json
import os


class ReviewError(ValueError):
    pass


def interval(value, duration, label):
    if value is None: return None
    if type(value) is not int or not 0 <= value <= duration:
        raise ReviewError(label + ' must be integer milliseconds inside the original recording')
    return value


def coverage(ranges, start, end, duration):
    if not isinstance(ranges, list) or len(ranges) > 2000:
        raise ReviewError('Listening evidence needs a bounded list of actual played ranges')
    selected = []
    for row in ranges:
        if not isinstance(row, list) or len(row) != 2:
            raise ReviewError('A listened range needs its start and end')
        a, b = row
        if any(type(value) is not int for value in row) or not 0 <= a < b <= duration:
            raise ReviewError('A listened range is outside the original playback clock')
        if start is not None and end is not None and b > start and a < end:
            selected.append([max(start, a), min(end, b)])
    merged = []
    for a, b in sorted(selected):
        if merged and a <= merged[-1][1]: merged[-1][1] = max(b, merged[-1][1])
        else: merged.append([a, b])
    return sum(b - a for a, b in merged) / (end - start) if start is not None and end is not None and end > start else 0


class Store:
    def __init__(self, sources):
        self.sources = sources
        self.folder = sources.cache / 'Reviews' / sources.metadata['session_id']
        self.folder.mkdir(parents=True, exist_ok=True, mode=0o700)
        self.journal = self.folder / 'events.jsonl'

    def parse(self, raw):
        records, revision = {}, 0
        for line in raw.splitlines():
            event = json.loads(line)
            if event['session_id'] != self.sources.metadata['session_id'] or event['revision'] != revision + 1:
                raise ReviewError('Review journal has a changed identity or broken revision sequence')
            records[str(event['ayah'])] = event
            revision += 1
        return {'revision': revision, 'records': records,
                'approved_count': sum(item['status'] == 'approved' for item in records.values())}

    def read(self):
        if not self.journal.exists(): return self.parse('')
        with self.journal.open() as file:
            fcntl.flock(file, fcntl.LOCK_SH)
            return self.parse(file.read())

    def save(self, payload):
        metadata = self.sources.metadata
        if payload.get('session_id') != metadata['session_id']:
            raise ReviewError('This decision belongs to an older source session; reload before reviewing')
        ayah, status = payload.get('ayah'), payload.get('status')
        if type(ayah) is not int or not 1 <= ayah <= metadata['ayah_count'] or status not in ('draft', 'approved', 'unresolved'):
            raise ReviewError('Choose a valid ayah and an explicit draft, approved or unresolved decision')
        duration = metadata['duration_ms']
        start, end = interval(payload.get('start_ms'), duration, 'Start'), interval(payload.get('end_ms'), duration, 'End')
        if start is not None and end is not None and start >= end:
            raise ReviewError('End must come after start')
        reviewer, reason = payload.get('reviewer', ''), payload.get('reason', '')
        if not isinstance(reviewer, str) or len(reviewer) > 100 or not isinstance(reason, str) or len(reason) > 2000:
            raise ReviewError('Reviewer name or review note exceeds its allowed length')
        checks = payload.get('checks', {})
        listened = payload.get('listened_ranges_ms', [])
        fraction = coverage(listened, start, end, duration)
        origin = payload.get('draft_origin')
        if origin not in ('manual', 'whisper_candidate', 'publisher_reference','agent_text_mapping'):
            raise ReviewError('Choose manual selection, Whisper, the published reference or a retained agent text mapping as this draft origin')
        if origin=='agent_text_mapping' and metadata.get('agent_text_review_available') is not True:
            raise ReviewError('This session has no retained agent text-inspection mapping')
        if status == 'approved':
            if start is None or end is None or len(reviewer.strip()) < 2 or len(reason.strip()) < 3:
                raise ReviewError('Approval needs complete boundaries, your name and a short review note')
            if not isinstance(checks, dict) or any(checks.get(name) is not True for name in ('heard', 'text', 'edges')):
                raise ReviewError('Confirm actual listening, exact text and both boundaries before approval')
            if fraction < .95:
                raise ReviewError('Listen to the complete selection before approval; less than 95% has played')
            if ayah == 1 and (checks.get('opening') is not True or start > 0 and coverage(listened, 0, start, duration) < .95):
                raise ReviewError('Review the opening before ayah 1 and confirm its handling before approval')
        if status == 'unresolved' and len(reason.strip()) < 3:
            raise ReviewError('Add a short reason so the unresolved passage can be revisited')
        with self.journal.open('a+', encoding='utf-8') as file:
            os.chmod(self.journal, 0o600)
            fcntl.flock(file, fcntl.LOCK_EX)
            file.seek(0); state = self.parse(file.read())
            if payload.get('expected_revision') != state['revision']:
                raise ReviewError('Another review changed this session; reload to avoid overwriting it')
            if status == 'approved':
                for other in state['records'].values():
                    if other['status'] != 'approved' or other['ayah'] == ayah: continue
                    if other['ayah'] < ayah and other['end_ms'] > start or other['ayah'] > ayah and other['start_ms'] < end:
                        raise ReviewError('These boundaries overlap an already approved ayah; adjust the conflicting boundary')
            event = {'format': 'manual-ayah-review/v1', 'session_id': metadata['session_id'],
                     'revision': state['revision'] + 1, 'ayah': ayah, 'status': status,
                     'start_ms': start, 'end_ms': end, 'reviewer': reviewer.strip(), 'reason': reason.strip(),
                     'reviewed_utc': datetime.now(timezone.utc).isoformat(), 'checks': checks,
                     'listened_ranges_ms': listened, 'listened_fraction': fraction, 'draft_origin': origin,
                     'recording_sha256': metadata['recording_sha256'], 'reference_sha256': metadata['reference_sha256']}
            file.seek(0, 2); file.write(json.dumps(event, ensure_ascii=False, allow_nan=False) + '\n')
            file.flush(); os.fsync(file.fileno())
        return self.read()
