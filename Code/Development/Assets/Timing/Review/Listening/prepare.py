#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Prepare short, exact-clock owner listening cuts and context from the pinned original; publisher times are locating references, never approvals."""
import argparse
from datetime import datetime,timezone
import io
from pathlib import Path
import subprocess
import sys
import wave

sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from source import DEFAULT_CACHE, load
from Archive.cache import digest,private_directory,write


def save(path,frames):
    with wave.open(str(path),'wb') as output:
        output.setnchannels(1);output.setsampwidth(2);output.setframerate(16000);output.writeframes(frames)
    path.chmod(0o400)
    return {'file':path.name,'bytes':path.stat().st_size,'sha256':digest(path),'frames':len(frames)//2}


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--cache',type=Path,default=DEFAULT_CACHE,help='retained Whisper request cache of the surah under review')
    parser.add_argument('--ayahs',type=int,nargs='+',required=True)
    parser.add_argument('--out',type=Path,required=True)
    args=parser.parse_args();sources=load(args.cache);numbers=args.ayahs
    if not 1<=len(numbers)<=4 or len(set(numbers))!=len(numbers) or any(not 1<=number<=sources.metadata['ayah_count'] for number in numbers):
        raise ValueError('Choose one to four distinct ayahs from this exact verified recording')
    target=args.out.resolve();owner=sources.cache/'Reviews/Owner_Listening'
    if not target.is_relative_to(owner) or target==owner or target.exists():
        raise ValueError('Choose a new private packet below this exact cache Reviews/Owner_Listening')
    rows=[sources.ayahs[number-1] for number in numbers]
    if sum(row['publisher_end_ms']-row['publisher_start_ms']+6000 for row in rows)>180000:
        raise ValueError('Listening packet exceeds the explicit three-minute bound')
    private_directory(target);clips=[]
    for row in rows:
        start,end=row['publisher_start_ms'],row['publisher_end_ms']
        context_start=max(0,start-3000);context_end=min(sources.metadata['duration_ms'],end+3000)
        # Resample on the original playback clock, then trim exact samples; no silence removal or source edit.
        audio_filter=f'aresample=16000,atrim=start_sample={context_start*16}:end_sample={context_end*16},asetpts=PTS-STARTPTS'
        result=subprocess.run(['ffmpeg','-hide_banner','-loglevel','error','-nostdin','-i',str(sources.audio),
            '-map','0:a:0','-vn','-af',audio_filter,'-t',str((context_end-context_start)/1000),
            '-ac','1','-ar','16000','-c:a','pcm_s16le','-f','wav','pipe:1'],check=True,capture_output=True,timeout=90)
        with wave.open(io.BytesIO(result.stdout),'rb') as decoded:
            if decoded.getparams()[:3]!=(1,2,16000):raise ValueError('Listening decoder returned an unexpected PCM format')
            frames=decoded.readframes((context_end-context_start)*16)
        if len(frames)!=(context_end-context_start)*32:raise ValueError('Listening window has an unexpected exact sample count')
        cut=frames[(start-context_start)*32:(end-context_start)*32]
        record={'ayah':row['ayah'],'origin':'published_locating_reference; listening_unapproved',
            'start_ms':start,'end_ms':end,'context_start_ms':context_start,'context_end_ms':context_end,
            'cut':save(target/f'ayah_{row["ayah"]:03}.wav',cut),
            'context':save(target/f'ayah_{row["ayah"]:03}_context.wav',frames),'listening_approved':False}
        clips.append(record)
        print(f'Ayah {row["ayah"]}: {(end-start)/1000:.2f}s cut and {(context_end-context_start)/1000:.2f}s context ready.',flush=True)
    write(target/'receipt.json',{'format':'owner-listening-packet/v1','created_utc':datetime.now(timezone.utc).isoformat(),
        'recording_sha256':sources.metadata['recording_sha256'],'reference_sha256':sources.metadata['reference_sha256'],
        'publisher_sha256':sources.metadata['publisher_sha256'],'clips':clips,'manual_listening_approvals':0})
    print('Private packet:',target)


if __name__=='__main__':main()
