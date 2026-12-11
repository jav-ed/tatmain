#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Execute a frozen bounded-window job, reusing only verified successes; failed/partial responses never auto-retry."""
import argparse
import base64
import json
import os
from pathlib import Path
import sys
import time

from prepare import HERE,TIMING,ROOT
from Archive.cache import create,digest,location,load,private_directory,write
from audio import clip
from cloudflare import MODEL,SETTINGS,request_json,response_info
from reference import asset,verified_recording,verified
from result import word_units,timing_audit
from evidence import core_seconds


def parent_request(plan):
    return {**{name:plan[name] for name in ('recording','recording_seconds','reference','published_timing','model','settings','segmentation_sha256')},
            'format':'speech-chunked-request/v1','network_requested':False,'automatic_retries':False,
            'child_count':len(plan['entries']),'total_audio_seconds':plan['total_audio_seconds']}


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--plan',type=Path,required=True)
    parser.add_argument('--maximum-new-calls',type=int,choices=(1,16),default=1)
    parser.add_argument('--execute',action='store_true')
    args=parser.parse_args(); folder=args.plan.resolve().parent
    if not folder.is_relative_to((ROOT/'Experiments').resolve()): raise ValueError('Choose a private frozen chunk plan')
    plan=json.loads(args.plan.read_text())
    if plan['format']!='whisper-full-chunks/v1' or plan['model']!=MODEL or plan['settings']!=SETTINGS:
        raise ValueError('Chunk plan format/model/settings changed')
    if not 1<=len(plan['entries'])<=16 or plan['total_audio_seconds']>4500: raise ValueError('Chunk job exceeds its explicit budget')
    # New inference must run the exact helpers that froze its plan. A finished job whose helpers were generalised
    # later (the Al-Ma'idah plan, 2026-10-29) can still be verified offline, with the drift reported, never hidden.
    drift=[name for name,sha in plan['helper_sha256'].items() if digest(HERE/name)!=sha]
    if drift and args.execute: raise ValueError('Frozen chunk helper changed: '+', '.join(drift))
    audio,recording=verified_recording(plan['recording']['path'])
    if recording!=plan['recording']: raise ValueError('Original recording identity changed')
    for entry in plan['entries']:
        _,identity=clip(folder/entry['input'],300)
        if identity!=entry['clip']: raise ValueError('Frozen chunk identity changed')
    parent=parent_request(plan); parent_path=location(parent)
    print(json.dumps({'execute':args.execute,'chunks':len(plan['entries']),'total_audio_seconds':plan['total_audio_seconds'],
                      'maximum_new_calls':args.maximum_new_calls,'parent_cache':str(parent_path),'automatic_retries':False,
                      'helpers_changed_since_plan':drift},indent=2),flush=True)
    if not args.execute: return
    os.umask(0o077)
    originals=[('Audio',audio,recording),('Arabic',asset(plan['reference']['source']['path']),plan['reference']['source']),
               ('Published_Timings',asset(plan['published_timing']['path']),plan['published_timing'])]
    if parent_path.exists():
        if json.loads((parent_path/'Request/segments.json').read_text())!=plan:
            raise ValueError('Existing parent cache belongs to another frozen chunk plan')
    else:
        parent_path=create(parent,originals); write(parent_path/'Request/segments.json',plan)
        for name in plan['helper_sha256']:
            (parent_path/'Request'/('Chunks_'+name+'.source')).write_bytes((HERE/name).read_bytes())
    calls=0
    for entry in plan['entries']:
        path=folder/entry['input']; raw,identity=clip(path,300)
        child={'format':'speech-chunk-request/v1','source':identity,'recording':recording,
               'reference_source':plan['reference']['source'],'model':MODEL,'settings':SETTINGS,
               'original_offset_seconds':entry['start_frame']/16000,'core_start_frame':entry['core_start_frame'],
               'core_end_frame':entry['core_end_frame'],'review_required':True,'automatic_retries':False}
        cache=location(child)
        if cache.exists():
            reply=load(child); units=word_units(reply)
            if not timing_audit(units,identity['duration_seconds'],core_seconds(entry))['valid']:
                raise ValueError('Existing chunk has invalid timing evidence; inspect it, never resubmit')
            print(f'Reused verified chunk {entry["index"]+1}/{len(plan["entries"])}.',flush=True); continue
        if calls>=args.maximum_new_calls: break
        cache=create(child,[*originals,('API_Inputs',path,identity)])
        print(f'Requesting chunk {entry["index"]+1}/{len(plan["entries"])} ({identity["duration_seconds"]:.3f}s).',flush=True)
        started=time.monotonic()
        try:
            body=json.dumps({'audio':base64.b64encode(raw).decode('ascii'),**SETTINGS}).encode()
            request_json(body,timeout=180,response_directory=cache/'Response')
            reply=load(child); units=word_units(reply)
            audit=timing_audit(units,identity['duration_seconds'],core_seconds(entry))
            write(cache/'Analysis/timing_audit.json',audit)
            write(cache/'Analysis/response_info.json',{'metadata':response_info(reply),'elapsed_seconds':time.monotonic()-started,'recognized_words':len(units)})
            if not audit['valid']: raise ValueError('Chunk word timings failed validation: '+audit['strict_error'])
            print(f'Saved complete raw response and {len(units)} words for chunk {entry["index"]+1}.',flush=True)
        except (ValueError,OSError) as error:
            write(cache/'Analysis/failure.json',{'detail':str(error),'automatic_retry':False,'usage_may_have_been_consumed':True})
            raise
        calls+=1
    print(f'Finished bounded stage; new calls: {calls}. Merge requires every planned raw response.',flush=True)


if __name__=='__main__':
    try: main()
    except (ValueError,OSError) as error: raise SystemExit(str(error))
