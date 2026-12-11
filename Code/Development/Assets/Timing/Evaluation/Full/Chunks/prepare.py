#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Freeze bounded original-clock windows of one verified MP3Quran surah recording; no upload or source-text edit."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import wave

HERE = Path(__file__).resolve().parent
TIMING = HERE.parents[2]
sys.path.insert(0,str(TIMING))
from Archive.cache import ROOT, digest, private_directory, write
from audio import clip
from cloudflare import MODEL, SETTINGS
from reference import verified_recording, verified, words


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--out',type=Path,required=True)
    parser.add_argument('--surah',type=int,required=True,help='surah number 1..114; its recording and published timings must be recorded assets')
    parser.add_argument('--reciter',default='raad-kurdi-r1',help='folder of the MP3Quran set below Audio/MP3Quran (timings sit in <folder>-timings)')
    options=parser.parse_args()
    if not 1<=options.surah<=114: parser.error('--surah must be in 1..114')
    target=options.out.resolve()
    if not target.is_relative_to((ROOT/'Experiments').resolve()) or target.exists():
        raise ValueError('Choose a new private experiment folder below Local_Data/Audio_Timing/Experiments')
    os.umask(0o077)
    audio,recording=verified_recording(f'Audio/MP3Quran/{options.reciter}/{options.surah:03}.mp3')
    _,publisher=verified(f'Audio/MP3Quran/{options.reciter}-timings/{options.surah:03}.json')
    _,reference=words('Text/Tanzil/quran-simple-clean.txt',options.surah,maximum_words=8192)
    duration=float(subprocess.check_output(['ffprobe','-v','error','-show_entries','format=duration','-of','default=noprint_wrappers=1:nokey=1',str(audio)],timeout=30))
    if not 0 < duration <=4500: raise ValueError('Original recording exceeds the explicit 4500-second bound')
    private_directory(target/'Inputs')
    decoded=target/'Inputs/original_clock.wav'
    subprocess.run(['ffmpeg','-hide_banner','-loglevel','error','-nostdin','-n','-i',str(audio),'-map','0:a:0','-vn','-ac','1','-ar','16000','-c:a','pcm_s16le',str(decoded)],check=True,capture_output=True,timeout=120)
    entries=[]
    with wave.open(str(decoded),'rb') as source:
        frames=source.getnframes()
        if source.getparams()[:3]!=(1,2,16000) or abs(frames/16000-duration)>.1:
            raise ValueError('Decoded audio format/duration differs from the original playback clock')
        # One second of context on each side protects joins; ownership cores remain contiguous and disjoint.
        for index,core_start in enumerate(range(0,frames,298*16000)):
            core_end=min(frames,core_start+298*16000)
            start,end=max(0,core_start-16000),min(frames,core_end+16000)
            name=f'Inputs/{index:03}.wav'; path=target/name
            source.setpos(start)
            with wave.open(str(path),'wb') as output:
                output.setnchannels(1); output.setsampwidth(2); output.setframerate(16000)
                output.writeframes(source.readframes(end-start))
            _,identity=clip(path,300)
            if identity['frames']!=end-start: raise ValueError('Chunk frame count differs from its original-clock span')
            os.chmod(path,0o444)
            entries.append({'index':index,'input':name,'clip':identity,'start_frame':start,'end_frame':end,
                            'core_start_frame':core_start,'core_end_frame':core_end})
    total=sum(row['clip']['duration_seconds'] for row in entries)
    if not 1<=len(entries)<=16 or total>4500: raise ValueError('Chunk job exceeds its call/audio budget')
    identity=[{name:value for name,value in row.items() if name!='input'} for row in entries]
    segmentation=hashlib.sha256(json.dumps(identity,sort_keys=True,separators=(',',':')).encode()).hexdigest()
    plan={'format':'whisper-full-chunks/v1','created_utc':datetime.now(timezone.utc).isoformat(),
          'recording':recording,'recording_seconds':duration,'reference':reference,'published_timing':publisher,
          'model':MODEL,'settings':SETTINGS,'segmentation_sha256':segmentation,'decoded_frames':frames,
          'decoded_duration_seconds':frames/16000,'container_minus_decoded_seconds':duration-frames/16000,
          'maximum_chunk_seconds':300,'maximum_calls':16,'total_audio_seconds':total,
          'automatic_retries':False,'entries':entries,
          'helper_sha256':{name:digest(HERE/name) for name in ('prepare.py','run.py','evidence.py','merge.py')}}
    write(target/'plan.json',plan)
    os.chmod(decoded,0o444)
    print(json.dumps({name:plan[name] for name in ('segmentation_sha256','decoded_duration_seconds','container_minus_decoded_seconds','total_audio_seconds')},indent=2))
    print(f'Prepared {len(entries)} windows; no inference requests made.',flush=True)


if __name__=='__main__': main()
