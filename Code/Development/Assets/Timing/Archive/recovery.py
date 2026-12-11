"""Validate one explicit recovery of a legacy missing raw response; never erase an old cache or retry automatically."""
import json
import re


def validate(plan, root, key):
    original_id = plan['recovery_of']
    if not isinstance(original_id, str) or not re.fullmatch('[0-9a-f]{64}', original_id):
        raise ValueError('Missing-raw recovery needs the exact original cache fingerprint')
    baseline = {name:value for name,value in plan.items() if name != 'recovery_of'}
    if key(baseline) != original_id:
        raise ValueError('Recovery input/model/settings differ from the original request')
    original = root / 'Cloudflare/Whisper_Turbo' / original_id
    old = json.loads((original / 'Request/request.json').read_text())
    status = json.loads((original / 'Response/retention_status.json').read_text())
    if plan['format'] != 'speech-full-request/v1' or old.get('recovery_of') is not None:
        raise ValueError('Only the original legacy full request can have this explicit recovery')
    for name in ('recording', 'model', 'settings', 'reference', 'published_timing'):
        if old[name] != plan[name]:
            raise ValueError('Recovery differs from the retained original request: ' + name)
    if status.get('raw_response_available') is not False:
        raise ValueError('Original run is not explicitly marked as missing its raw response')
    if any((original / 'Response' / name).exists() for name in ('receipt.json', 'response.raw', 'response.partial')):
        raise ValueError('Original contains captured response evidence; inspect it rather than rerunning')
