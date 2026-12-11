#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Prepare exact source/model comparison for agent inspection; never claim listening or rewrite Quran text."""
import argparse
from difflib import SequenceMatcher
import json
from pathlib import Path
import sys
import unicodedata

sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from source import DEFAULT_CACHE, load
from reference import words
from Archive.cache import write,digest


def build(sources,model_marks=False):
    values,reference=words('Text/Tanzil/quran-simple-clean.txt',sources.metadata['surah'],maximum_words=8192)
    units=sources.recognition['word_units']
    # Only ASR delimiter whitespace is extracted. The imported source values remain exactly as read.
    observed=[row['word'].strip() for row in units]
    if model_marks:
        if any(unicodedata.category(char).startswith('M') for value in values for char in value):
            raise ValueError('This separate model-mark diagnostic requires the unchanged unmarked source')
        observed=[''.join(char for char in value if not unicodedata.category(char).startswith('M')) for value in observed]
    matcher=SequenceMatcher(None,values,observed,autojunk=False)
    matched={a+offset:b+offset for a,b,count in matcher.get_matching_blocks() for offset in range(count)}
    differences=[{'kind':tag,'source_first':a,'source_end':b,'model_first':c,'model_end':d,
                  'ayahs':sorted({row['ayah'] for row in reference['words'][a:b]}) if a<b else [reference['words'][min(a,len(values)-1)]['ayah']]}
                 for tag,a,b,c,d in matcher.get_opcodes() if tag!='equal']
    opening,_=words('Text/Tanzil/quran-simple-clean.txt',1,(1,1))
    skip=len(opening) if values[:len(opening)]==opening else 0
    rows=[]
    for row in sources.ayahs:
        number=row['ayah']; indices=[i for i,item in enumerate(reference['words']) if item['ayah']==number]
        first=indices[skip if number==1 else 0]; last=indices[-1]
        start=units[matched[first]]['start_ms'] if first in matched else None
        end=units[matched[last]]['end_ms'] if last in matched else None
        flags=[]
        if first not in matched: flags.append('first_source_word_has_no_exact_model_match')
        if last not in matched: flags.append('last_source_word_has_no_exact_model_match')
        if start is not None and end is not None and start>=end: flags.append('non_positive_sequence_proposal')
        if start is not None and abs(start-row['publisher_start_ms'])>2000: flags.append('start_disagrees_with_locating_reference_over_2s')
        if end is not None and abs(end-row['publisher_end_ms'])>2000: flags.append('end_disagrees_with_locating_reference_over_2s')
        issues=[i for i,item in enumerate(differences) if number in item['ayahs']]
        rows.append({'ayah':number,'source_words':len(indices),'exact_sequence_matches':sum(i in matched for i in indices),
                     'first_model_index':matched.get(first),'last_model_index':matched.get(last),
                     'sequence_start_ms':start,'sequence_end_ms':end,'difference_groups':issues,
                     'review_flags':flags,'listening_approved':False})
    packet={'format':'agent-text-inspection-packet/v1','recording_sha256':sources.metadata['recording_sha256'],
            'reference_sha256':sources.metadata['reference_sha256'],'recognition_evidence_sha256':sources.metadata['recognition_evidence_sha256'],
            'method':'exact ordered SequenceMatcher source/model view; no source normalization, no invented endpoints',
            'ayahs':rows,'differences':differences,'source_words':len(values),'model_words':len(observed),
            'exact_matched_source_words':len(matched),'manual_listening_approvals':0}
    if model_marks:
        packet.update(model_marks_diagnostic=True,method=packet['method']+'; temporary ASR view omits combining marks, raw/source unchanged')
    return packet,reference


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--cache',type=Path,default=DEFAULT_CACHE,help='retained Whisper request cache of the surah under review')
    parser.add_argument('--from-ayah',type=int)
    parser.add_argument('--to-ayah',type=int)
    parser.add_argument('--model-marks',action='store_true',help='separate diagnostic only; never replaces the strict packet or raw strings')
    args=parser.parse_args(); sources=load(args.cache)
    packet,reference=build(sources,args.model_marks)
    path=sources.cache/'Analysis'/('agent_text_packet_model_marks.json' if args.model_marks else 'agent_text_packet.json')
    if path.exists():
        if json.loads(path.read_text())!=packet: raise ValueError('Existing text inspection packet differs from source/model identities')
    else: write(path,packet)
    print(json.dumps({key:packet[key] for key in ('source_words','model_words','exact_matched_source_words','manual_listening_approvals')},indent=2))
    print('Ayah | exact/source | first:last model index | comparison flags | differences')
    count=sources.metadata['ayah_count']; first,last=args.from_ayah or 1,args.to_ayah or count
    if not 1<=first<=last<=count: raise ValueError(f'Inspection range must be within ayahs 1..{count}')
    for row in packet['ayahs']:
        if first<=row['ayah']<=last:
            print(f"{row['ayah']} | {row['exact_sequence_matches']}/{row['source_words']} | {row['first_model_index']}:{row['last_model_index']} | {','.join(row['review_flags'])} | {row['difference_groups']}")
    if args.from_ayah is None: return
    raw=sources.arabic.read_bytes(); spans=reference['words']; units=sources.recognition['word_units']
    for index,item in enumerate(packet['differences']):
        if not any(first<=number<=last for number in item['ayahs']): continue
        print(f"Difference {index}; ayahs {item['ayahs']}; {item['kind']}")
        a,b=item['source_first'],item['source_end']
        if a<b: print('Unchanged source span: '+raw[spans[a]['byte_start']:spans[b-1]['byte_end']].decode('utf-8'))
        print('Original ASR units: '+json.dumps([{'index':i,'word':units[i]['word'],'start_ms':units[i]['start_ms'],'end_ms':units[i]['end_ms']} for i in range(item['model_first'],item['model_end'])],ensure_ascii=False))


if __name__=='__main__': main()
