#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Record explicit agent text-inspection decisions as draft mappings; this never writes a listening approval."""
import argparse
from datetime import datetime,timezone
import json
from pathlib import Path
import sys

sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from source import DEFAULT_CACHE, load
from Archive.cache import digest,private_directory,write


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--cache',type=Path,default=DEFAULT_CACHE,help='retained Whisper request cache of the surah under review')
    parser.add_argument('--decisions',type=Path,required=True)
    args=parser.parse_args(); sources=load(args.cache); decision_path=args.decisions.resolve()
    if not decision_path.is_relative_to(sources.cache/'Reviews/Agent_Text'):
        raise ValueError('Agent decisions belong under this source cache Reviews/Agent_Text')
    decisions=json.loads(decision_path.read_text())
    strict_path=sources.cache/'Analysis/agent_text_packet.json'
    diagnostic_path=sources.cache/'Analysis/agent_text_packet_model_marks.json'
    strict=json.loads(strict_path.read_text()); diagnostic=json.loads(diagnostic_path.read_text())
    if decisions['recognition_evidence_sha256']!=sources.metadata['recognition_evidence_sha256']:
        raise ValueError('Agent decisions refer to another retained recognition result')
    count=sources.metadata['ayah_count']
    if decisions['inspected_ayahs']!=list(range(1,count+1)) or decisions['inspected_strict_difference_groups']!=list(range(len(strict['differences']))):
        raise ValueError('State the exact completed text-inspection scope; missing rows cannot be marked inspected')
    if decisions['listening_approval'] is not False or decisions['reviewer_role']!='agent_text_and_alignment':
        raise ValueError('This tool cannot create or imply listening approval')
    overrides={(row['ayah'],row['boundary']):row for row in decisions['context_mappings']}
    if len(overrides)!=len(decisions['context_mappings']) or any(type(number) is not int or not 1<=number<=count or boundary not in ('start','end') for number,boundary in overrides):
        raise ValueError('Context mappings need distinct valid ayah/boundary pairs')
    units=sources.recognition['word_units']; rows=[]; previous=0
    for row in diagnostic['ayahs']:
        number=row['ayah']; endpoints={}; origins={}
        for boundary,index_field,time_field in [('start','first_model_index','start_ms'),('end','last_model_index','end_ms')]:
            index=row[index_field]
            if (number,boundary) in overrides:
                item=overrides[(number,boundary)]
                if index is not None: raise ValueError('Context mapping must not silently replace an exact source/model match')
                if not item['reason']: raise ValueError('Each contextual identity mapping needs its inspection reason')
                index=item['model_index']; origins[boundary]='agent_context_mapping'
            else: origins[boundary]='exact_sequence_model_view' if index is not None else 'missing'
            if index is not None and (type(index) is not int or not 0<=index<len(units)):
                raise ValueError('Context mapping refers to an invalid retained model observation')
            endpoints[boundary]=units[index][time_field] if index is not None else None
        start,end=endpoints['start'],endpoints['end']; flags=list(row['review_flags'])
        if start is not None and end is not None and not 0<=start<end<=sources.metadata['duration_ms']:
            raise ValueError('Inspected draft interval is not positive and inside the original recording')
        if start is not None and start<previous: flags.append('overlaps_previous_draft; listening/correction_needed')
        if end is not None: previous=end
        rows.append({'ayah':number,'start_ms':start,'end_ms':end,'boundary_origins':origins,
                     'text_inspection':'completed; differences preserved','review_flags':flags,
                     'listening_approved':False})
    report={'format':'agent-text-review/v1','reviewer':decisions['reviewer'],'reviewer_role':decisions['reviewer_role'],
            'recorded_utc':datetime.now(timezone.utc).isoformat(),'recording_sha256':sources.metadata['recording_sha256'],
            'reference_sha256':sources.metadata['reference_sha256'],'recognition_evidence_sha256':sources.metadata['recognition_evidence_sha256'],
            'decisions_sha256':digest(decision_path),'strict_packet_sha256':digest(strict_path),'diagnostic_packet_sha256':digest(diagnostic_path),
            'inspected_ayahs':count,'strict_exact_source_matches':strict['exact_matched_source_words'],
            'diagnostic_exact_source_matches':diagnostic['exact_matched_source_words'],'source_words':strict['source_words'],
            'drafts_with_both_bounds':sum(row['start_ms'] is not None and row['end_ms'] is not None for row in rows),
            'app_adoption':False,'manual_listening_approvals':0,'ayahs':rows,'findings':decisions['findings']}
    target=sources.cache/'Reviews/Agent_Text/review.json'
    if target.exists():
        prior=json.loads(target.read_text())
        if any(prior[key]!=report[key] for key in ('decisions_sha256','recognition_evidence_sha256','strict_packet_sha256','diagnostic_packet_sha256')):
            raise ValueError('Existing agent review has another identity; preserve it rather than overwriting')
        report=prior
    else: write(target,report)
    print(json.dumps({key:report[key] for key in ('inspected_ayahs','drafts_with_both_bounds','manual_listening_approvals')},indent=2))
    print('Unresolved draft boundaries:',[row['ayah'] for row in rows if row['start_ms'] is None or row['end_ms'] is None])


if __name__=='__main__': main()
