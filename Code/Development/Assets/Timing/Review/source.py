"""Load immutable review inputs and their exact source spans; no Quran text is rewritten or copied into UI source."""
from dataclasses import dataclass
import hashlib
import json
from pathlib import Path
import re
import subprocess
import sys

TIMING = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(TIMING))
from Archive.cache import ROOT, digest
from reference import recorded, verified
from recognition import load as load_recognition
import xml.etree.ElementTree as ET

DEFAULT_CACHE = ROOT / 'Cloudflare/Whisper_Turbo/b3d85260d72d001409732f2342e70e7432eb8e781cb71b9e0a7b5e51e4d4bd72'


@dataclass(frozen=True)
class Sources:
    cache: Path
    audio: Path
    arabic: Path
    metadata: dict
    ayahs: list
    recognition: dict


def surah_info(surah):
    """Transliterated name and ayah count from Tanzil's own metadata file, so no title or count is typed in this code."""
    raw, _ = verified('Text/Tanzil/quran-data.xml')
    for sura in ET.fromstring(raw).iter('sura'):
        if sura.get('index') == str(surah):
            return sura.get('tname'), int(sura.get('ayas'))
    raise ValueError(f'Tanzil metadata has no surah {surah}')


def load(cache=DEFAULT_CACHE):
    cache = cache.resolve()
    owner = (ROOT / 'Cloudflare/Whisper_Turbo').resolve()
    if cache.parent != owner or not re.fullmatch('[0-9a-f]{64}', cache.name):
        raise ValueError('Review source must be an exact retained Whisper request below the private cache')
    request = json.loads((cache / 'Request/request.json').read_text())
    originals = json.loads((cache / 'Request/originals.json').read_text())['inputs']
    surah = request['reference']['surah']
    if request['format'] not in ('speech-full-request/v1','speech-chunked-request/v1') or type(surah) is not int:
        raise ValueError('The review profile requires a retained full or chunked Whisper request for one surah')
    if request['recording']['path'] != f'Audio/MP3Quran/raad-kurdi-r1/{surah:03}.mp3':
        raise ValueError('The review profile requires Raad Al-Kurdi’s exact selected original of the same surah')
    title, ayah_count = surah_info(surah)

    def original(category, expected):
        item = originals[category]
        path = ROOT / item['path']
        if path.is_symlink() or not path.resolve().is_relative_to((ROOT / 'Originals').resolve()):
            raise ValueError('Review original is outside its immutable vault: ' + category)
        if item['sha256'] != expected['sha256'] or item['bytes'] != expected['bytes']:
            raise ValueError('Review original identity differs from the retained request: ' + category)
        if not path.is_file() or path.stat().st_mode & 0o222 or path.stat().st_size != item['bytes'] or digest(path) != item['sha256']:
            raise ValueError('Review original is missing, writable or changed: ' + category)
        _, canonical = recorded(expected['path'])
        if canonical != expected:
            raise ValueError('Review original no longer agrees with its committed manifest: ' + category)
        return path

    audio = original('Audio', request['recording'])
    arabic = original('Arabic', request['reference']['source'])
    publisher = original('Published_Timings', request['published_timing'])
    duration = request['recording_seconds']
    actual = float(subprocess.check_output(['ffprobe', '-v', 'error', '-show_entries', 'format=duration',
                                           '-of', 'default=noprint_wrappers=1:nokey=1', str(audio)], timeout=30))
    if not 0 < duration <= 4500 or abs(actual - duration) > .1:
        raise ValueError('Review recording duration differs from its retained original clock')
    candidate_path = cache / 'Analysis/ayah_review.json'
    model = json.loads(candidate_path.read_text())
    if model['recording'] != request['recording'] or model['reference_source'] != request['reference']['source']:
        raise ValueError('Candidate ayah evidence belongs to another recording or Arabic source')
    candidates = {row['ayah']: row for row in model['ayahs']}
    published = json.loads(publisher.read_bytes())
    raw = arabic.read_bytes()
    spans = list(re.finditer(rb'(?m)^' + str(surah).encode() + rb'\|([0-9]+)\|([^\r\n]*)', raw))
    numbers = list(range(1, ayah_count + 1))
    if [int(row[1]) for row in spans] != numbers or [row['ayah'] for row in model['ayahs']] != numbers or [row['ayah'] for row in published] != numbers:
        raise ValueError(f'Review requires all {ayah_count} source, candidate and reference ayahs of surah {surah} in their exact order')
    previous_end = 0
    for row in published:
        start, end = row['start_time'], row['end_time']
        if type(start) is not int or type(end) is not int or not previous_end <= start < end <= round(duration * 1000):
            raise ValueError('Published locating reference has invalid or overlapping bounds at ayah ' + str(row['ayah']))
        previous_end = end
    ayahs = []
    for span, reference in zip(spans, published):
        number = int(span[1]); candidate = candidates[number]
        ayahs.append({'ayah': number, 'byte_start': span.start(2), 'byte_end': span.end(2),
                      'candidate_start_ms': round(candidate['candidate_start_seconds'] * 1000) if 'candidate_start_seconds' in candidate else None,
                      'candidate_end_ms': round(candidate['candidate_end_seconds'] * 1000) if 'candidate_end_seconds' in candidate else None,
                      'publisher_start_ms': reference['start_time'], 'publisher_end_ms': reference['end_time'],
                      'phrase_anchors': candidate['exact_phrase_anchors'], 'identity_evidence': candidate['identity_evidence']})
    identity = {'recording_sha256': request['recording']['sha256'], 'reference_sha256': request['reference']['source']['sha256'],
                'candidate_sha256': digest(candidate_path), 'publisher_sha256': digest(publisher)}
    recognition = load_recognition(cache, request)
    if recognition['available']:
        if len(recognition['word_units']) != model['model_word_units']:
            raise ValueError('Recognition evidence and ayah alignment have different observation counts')
        identity['recognition_evidence_sha256'] = recognition['evidence_sha256']
    inspection_path=cache/'Reviews/Agent_Text/review.json'
    if inspection_path.exists():
        inspection=json.loads(inspection_path.read_text())
        if not recognition['available']: raise ValueError('Agent inspection requires the complete retained recognition evidence')
        if (inspection['format']!='agent-text-review/v1' or inspection['manual_listening_approvals']!=0
                or [row['ayah'] for row in inspection['ayahs']]!=numbers or inspection['inspected_ayahs']!=ayah_count
                or any(inspection[name]!=identity[name] for name in ('recording_sha256','reference_sha256','recognition_evidence_sha256'))):
            raise ValueError('Agent text-inspection report differs from this exact source/recognition session')
        for file,name in [('Reviews/Agent_Text/decisions.json','decisions_sha256'),('Analysis/agent_text_packet.json','strict_packet_sha256'),('Analysis/agent_text_packet_model_marks.json','diagnostic_packet_sha256')]:
            if digest(cache/file)!=inspection[name]: raise ValueError('Agent inspection input changed after its record: '+file)
        for row,checked in zip(ayahs,inspection['ayahs']):
            if checked['listening_approved'] is not False: raise ValueError('Agent text inspection must not imply listening approval')
            start,end=checked['start_ms'],checked['end_ms']
            if any(value is not None and (type(value) is not int or not 0<=value<=round(duration*1000)) for value in (start,end)) or start is not None and end is not None and start>=end:
                raise ValueError('Agent inspection has invalid draft boundaries at ayah '+str(row['ayah']))
            row.update(inspection_start_ms=checked['start_ms'],inspection_end_ms=checked['end_ms'],inspection_flags=checked['review_flags'])
        identity['agent_text_review_sha256']=digest(inspection_path)
    session = hashlib.sha256(json.dumps(identity, sort_keys=True).encode()).hexdigest()
    return Sources(cache, audio, arabic, {
        'session_id': session, **identity, 'reciter': 'Raad Al-Kurdi', 'surah': surah,
        'title': title, 'ayah_count': ayah_count, 'duration_ms': round(duration * 1000),
        'raw_recognized_words_available': recognition['available'],
        'recognized_word_count':len(recognition['word_units']),
        'agent_text_review_available':inspection_path.exists(),
        'candidate_boundaries_are_unreviewed': True, 'publisher_values_are_reference_only': True,
    }, ayahs, recognition)
