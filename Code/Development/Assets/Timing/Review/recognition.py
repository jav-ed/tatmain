"""Read checksum-verified machine words for private review; they never replace or repair imported Quran text."""
import json
import math

from Archive.cache import load as load_cache, digest
from result import word_units


def load(cache, request):
    response = cache / 'Response'
    legacy = response / 'retention_status.json'
    if legacy.exists():
        status = json.loads(legacy.read_text())
        if status.get('raw_response_available') is not False or (response / 'response.raw').exists():
            raise ValueError('Legacy response status contradicts available raw recognition evidence')
        return {'available':False, 'word_units':[], 'raw_sha256':None, 'evidence_sha256':None}
    if request['format']=='speech-chunked-request/v1':
        from Evaluation.Full.Chunks.evidence import collect
        index=json.loads((response/'index.json').read_text())
        words,_,children=collect(cache)
        if (index['format']!='whisper-chunk-response-index/v1' or index['complete'] is not True
                or index['children']!=children or index['merged_word_units']!=len(words)
                or index['segmentation_sha256']!=request['segmentation_sha256']):
            raise ValueError('Chunk response index differs from its complete retained raw children')
        evidence_sha=digest(response/'index.json'); raw_sha=None
    else:
        reply = load_cache(request)
        receipt = json.loads((response / 'receipt.json').read_text())
        words = word_units(reply)
        evidence_sha=raw_sha=receipt['sha256']
    if not 0 < len(words) <= 16384:
        raise ValueError('Recognition evidence needs 1..16384 original model word units')
    result = []
    for index, word in enumerate(words):
        text, start, end = word['word'], word['start'], word['end']
        if not isinstance(text, str) or not 0 < len(text) <= 128:
            raise ValueError('Model word text is missing or exceeds the review bound')
        if any(type(value) not in (int,float) or not math.isfinite(value) for value in (start,end)):
            raise ValueError('Model word has invalid numeric timing; inspect the retained raw response')
        result.append({'index':index, 'word':text, 'start_ms':round(start*1000), 'end_ms':round(end*1000),
                       'interval_valid':0 <= start < end <= request['recording_seconds']})
    return {'available':True, 'word_units':result, 'raw_sha256':raw_sha, 'evidence_sha256':evidence_sha}
