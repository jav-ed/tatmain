# Step 3 of the German ayah times: a proof that does not use the letters. Is there a pause in the SOUND at every border between two ayat, and how often is there one 2 to 5 seconds beside it?
import sys,json,subprocess,numpy as np
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
#   check.py TIMES MP3 [surah ...]   all surahs that have times, or only the ones named (the long ones take minutes together)
TIMES,MP3=map(Path,sys.argv[1:3]); ONLY=set(map(int,sys.argv[3:]))
def one(p):
    r=json.loads(p.read_text()); n=r['surah']; x=np.frombuffer(subprocess.run(['ffmpeg','-v','error','-i',str(MP3/f'{n:03}.mp3'),'-ac','1','-ar','8000','-f','f32le','-'],capture_output=True).stdout,np.float32)
    k=len(x)//160; db=10*np.log10((x[:k*160].reshape(k,160)**2).mean(1)+1e-9); quiet=db<np.percentile(db,90)-26  # 20 ms steps
    run=np.zeros(k,int); c=0
    for i in range(k): c=c+1 if quiet[i] else 0; run[i]=c
    pause=lambda a,b: run[max(0,a//20-2):min(k,b//20+4)].max(initial=0)*20
    A=r['ayat']; res=[]; ctl=[]
    for u,v in zip(A,A[1:]):
        w=max(120,v['start']-u['end']); res.append((pause(u['end'],u['end']+w),n,v['ayah'],v['start']-u['end']))
        for s in (-5000,-3500,-2000,2000,3500,5000): ctl.append(pause(u['end']+s,u['end']+s+w)>=200)
    return res,ctl
with ThreadPoolExecutor(2) as ex: out=list(ex.map(one,sorted(p for p in TIMES.glob("[0-9][0-9][0-9].json") if not ONLY or int(p.stem) in ONLY)))
res=[r for a,_ in out for r in a]; ctl=[c for _,b in out for c in b]; ok=[r for r in res if r[0]>=200]
print(f"{len(res)} borders: {len(ok)/len(res):.1%} lie in a pause of 0.2 s or more; moved 2 to 5 s to the side only {np.mean(ctl):.1%} do")
print('pause at the border, median',np.median([r[0] for r in res]),'ms; without a pause:',[f'{r[1]}:{r[2]} ({r[0]} ms)' for r in res if r[0]<200])
