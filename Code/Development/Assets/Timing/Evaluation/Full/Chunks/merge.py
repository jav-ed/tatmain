#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Merge only complete cached chunk responses offline; preserve original words and leave every ayah unapproved."""
import argparse
import json
from pathlib import Path

from prepare import ROOT
from run import parent_request
from evidence import collect
from Archive.cache import location,write,digest
from reference import words
from Evaluation.Full.align import align
from result import timing_audit


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--plan',type=Path,required=True)
    args=parser.parse_args(); plan=json.loads(args.plan.read_text()); cache=location(parent_request(plan))
    if json.loads((cache/'Request/segments.json').read_text())!=plan: raise ValueError('Frozen segment plan changed')
    units,origins,children=collect(cache,record=True)
    values,reference=words(plan['reference']['source']['path'],plan['reference']['surah'],maximum_words=8192)
    if reference!=plan['reference']: raise ValueError('Original Arabic source identities/spans changed')
    opening,_=words(plan['reference']['source']['path'],1,(1,1))
    report=align(values,reference,units,plan['recording_seconds'],len(opening) if values[:len(opening)]==opening else 0)
    audit=timing_audit(units,plan['recording_seconds'])
    report.update(recording=plan['recording'],reference_source=plan['reference']['source'],word_timing_validation_passed=audit['valid'])
    documents={'ayah_review.json':report,'timing_audit.json':audit,'chunk_origins.json':origins}
    for name,value in documents.items():
        target=cache/'Analysis'/name
        if target.exists():
            if json.loads(target.read_text())!=value: raise ValueError('Existing merged evidence changed: '+name)
        else: write(target,value)
    index={'format':'whisper-chunk-response-index/v1','complete':True,'segmentation_sha256':plan['segmentation_sha256'],
           'children':children,'merged_word_units':len(units),'ownership':'midpoint within contiguous core; overlap raw observations retained',
           'join_review_required':True,'joins_seconds':[row['core_start_frame']/16000 for row in plan['entries'][1:]]}
    target=cache/'Response/index.json'
    if target.exists():
        if json.loads(target.read_text())!=index: raise ValueError('Existing response index differs from the retained child responses')
    else: write(target,index)
    print(json.dumps({'cache':str(cache),'raw_responses':len(children),'raw_bytes':sum(row['bytes'] for row in children),
                      'merged_word_units':len(units),'ayah_phrase_evidence':report['ayahs_with_phrase_evidence'],
                      'both_ayah_bounds':report['ayahs_with_both_candidate_bounds'],'manual_approvals':0},indent=2))


if __name__=='__main__': main()
