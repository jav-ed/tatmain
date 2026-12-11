"""Read all original chunk responses and derive original-clock observations with explicit overlap ownership."""
import json

from Archive.cache import ROOT,digest,location,load,write
from result import word_units,owned_word_times,timing_audit


def core_seconds(entry):
    """The part of a window it owns, in seconds from the start of its own clip."""
    return (entry['core_start_frame']-entry['start_frame'])/16000,(entry['core_end_frame']-entry['start_frame'])/16000


def collect(cache,record=False):
    """With record=True (offline merge only) each child also gets Analysis/core_audit.json, its ownership-scoped validation."""
    plan=json.loads((cache/'Request/segments.json').read_text())
    units=[]; origins=[]; children=[]; previous=0
    for entry in plan['entries']:
        if entry['core_start_frame']!=previous or not entry['start_frame']<=previous<entry['core_end_frame']<=entry['end_frame']:
            raise ValueError('Chunk ownership cores are unordered or leave an uncovered gap')
        previous=entry['core_end_frame']
        child={'source':entry['clip'],'model':plan['model'],'settings':plan['settings']}
        path=location(child); reply=load(child); words=word_units(reply)
        owned_word_times(words,entry['clip']['duration_seconds'],core_seconds(entry))
        if record:
            audit=timing_audit(words,entry['clip']['duration_seconds'],core_seconds(entry)); target=path/'Analysis/core_audit.json'
            if target.exists():
                if json.loads(target.read_text())!=audit: raise ValueError('Existing core audit differs from the retained child response')
            else: write(target,audit)
        receipt=json.loads((path/'Response/receipt.json').read_text())
        offset=entry['start_frame']/16000
        children.append({'index':entry['index'],'cache':path.name,'raw_sha256':receipt['sha256'],'bytes':receipt['bytes'],'word_count':len(words)})
        for index,word in enumerate(words):
            start,end=word['start']+offset,word['end']+offset
            midpoint=(start+end)/2*16000
            # All overlap observations remain in their original raw files; this derived stream has one ownership core per join.
            if not entry['core_start_frame']<=midpoint<entry['core_end_frame']: continue
            units.append({**word,'start':start,'end':end})
            origins.append({'chunk':entry['index'],'observation':index,'original_start_seconds':start,'original_end_seconds':end})
    if previous!=plan['decoded_frames']: raise ValueError('Chunk cores do not cover the complete decoded recording')
    ordered=sorted(zip(units,origins),key=lambda pair:(pair[0]['start'],pair[0]['end']))
    return [pair[0] for pair in ordered],[pair[1] for pair in ordered],children
