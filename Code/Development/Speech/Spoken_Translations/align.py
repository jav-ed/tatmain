# Step 2 of the German ayah times: where the KNOWN words of the translation (Bubenheim, as published by Tanzil, only read) lie in the recording. No text is written, only milliseconds.
# Best path through "letter or silence" over the whole surah, inside a band around a first rough path. Words before ayah 1 (the spoken heading) and after the last ayah are left free.
import sys,json,re,unicodedata,numpy as np
from numba import njit
from pathlib import Path
#   align.py LETTERS MODEL TEXT OUT [surah | surah-first-last ...]   LETTERS from letters.py, TEXT the file of Tanzil (surah|ayah|text), OUT one JSON per surah
emdir=Path(sys.argv[1]); V=json.loads(Path(sys.argv[2],'vocab.json').read_text()); TEXT=Path(sys.argv[3]); OUT=Path(sys.argv[4]); OUT.mkdir(exist_ok=True)
ENDS_AT={2:282}  # the published file of surah 2 stops here; 2:283-286 are a file of their own
FIX={'lshaq':'ishaq','al]e':'alle'}  # slips of the published file that would mislead the letters; only for listening, never for the text
def letters(t):
    t=unicodedata.normalize('NFC',t).lower().replace('ß','ss').replace('â','a').replace('î','i').replace('û','u').replace('é','e')
    for a,b in FIX.items(): t=t.replace(a,b)
    t=re.sub(r"'1-?(?=[a-z])","l-",t); t=re.sub(r'[^a-zäöü ]+',' ',t.replace("'",'').replace('`','').replace('-',' '))
    return t.split()
@njit(cache=True)
def viterbi(em,tok,center,half):
    # States: 2i+1 is letter i, 2i the silence (blank) before it. Moves: stay, one on, or from a letter straight to the next different letter.
    T=em.shape[0]; S=2*len(tok)+1; W=2*half+1
    lo=np.empty(T,np.int64)
    for t in range(T): lo[t]=max(0,min(S-W,center[t]-half)) if S>W else 0
    w=min(W,S); bp=np.zeros((T,w),np.uint8); prev=np.full(w,-1e30,np.float32); cur=np.empty(w,np.float32)
    for t in range(T):
        d=lo[t]-(lo[t-1] if t else lo[0])
        for k in range(w):
            s=lo[t]+k; best=-1e30; b=0
            if t==0: best=0.0 if s<=1 else -1e30
            else:
                for m in range(3):
                    if m==2 and (s%2==0 or s<3 or tok[(s-1)//2]==tok[(s-3)//2]): continue
                    j=k+d-m
                    if 0<=j<w and prev[j]>best: best=prev[j]; b=m
            if s%2==1:
                c=tok[(s-1)//2]; e=0.0 if c==-1 else em[t,c]
            else: e=em[t,0]
            cur[k]=best+e; bp[t,k]=b
        prev,cur=cur,prev
    s=S-1; k=S-1-lo[T-1]
    if k<0 or k>=w: return np.full(T,-1,np.int64)
    if k>0 and prev[k-1]>prev[k]: k-=1
    path=np.empty(T,np.int64); s=lo[T-1]+k
    for t in range(T-1,-1,-1):
        path[t]=s; s-=bp[t,s-lo[t]]
    return path
def surah(name,n,ayat,first=1):
    em=np.load(emdir/f'{name}.npy').astype(np.float32); T=len(em); bar=V['|']
    # A free token costs what the best sound of that moment costs plus a little, so known words always win where they fit.
    free=em.max(1)-0.35; em=np.concatenate([em,free[:,None],np.maximum(em[:,0],em[:,bar])[:,None]],1); em[:,0]=em[:,-1]; F=em.shape[1]-2
    tok=[F]; own=[0]; wd=[0]; k=0
    for a,t in enumerate(ayat,1):
        for w in letters(t):
            k+=1
            for c in w: tok.append(V[c]); own.append(a); wd.append(k)
    tok.append(F); own.append(len(ayat)+1); wd.append(0); tok=np.array(tok,np.int64); own=np.array(own); wd=np.array(wd)
    S=2*len(tok)+1; half=min(S//2+1,4000)
    talk=np.cumsum(em[:,0]<-0.7); center=(talk/max(1,talk[-1])*(S-1)).astype(np.int64)  # the rough path: share of the sound that is speech
    path=viterbi(em,tok,center,half); assert path[0]>=0,'the end lies outside the band'
    edge=int(np.abs(path-center).max())
    let=np.where(path%2==1,(path-1)//2,-1); res=[]; score=em[np.arange(T),np.where(let>=0,tok[np.maximum(let,0)],0)]
    for a in range(1,len(ayat)+1):
        at=np.flatnonzero((let>=0)&(own[np.maximum(let,0)]==a)); s,e=at[0],at[-1]
        ws=[score[at[wd[let[at]]==x]].mean() for x in np.unique(wd[own==a])]
        res.append({'ayah':a+first-1,'start':int(s*20),'end':int(e*20+20),'score':round(float(score[at].mean()),2),'worst':round(float(min(ws)),2),'weak':round(float(np.mean(np.array(ws)<-2.5)),2)})
    return {'surah':n,'length':T*20,'band':edge,'half':half,'ayat':res}
if __name__=='__main__':
    txt={}
    for l in TEXT.read_text().splitlines():
        p=l.split('|',2)
        if len(p)==3 and p[0].isdigit(): txt.setdefault(int(p[0]),[]).append(p[2])
    assert sum(map(len,txt.values()))==6236
    for ask in (sys.argv[5:] or [n for n in txt if (emdir/f'{n:03}.npy').exists()]):
        # 002-283-286: a file that holds only these ayat (hosted by us, because the published one lacks them)
        n,first,last=map(int,ask.split('-')) if '-' in str(ask) else (int(ask),1,None)
        name=ask if last else f'{n:03}'; last=last or ENDS_AT.get(n,len(txt[n])); r=surah(name,n,txt[n][first-1:last],first); r['absent']=len(txt[n])-last; (OUT/f'{name}.json').write_text(json.dumps(r)); A=r['ayat']
        print(f"{name:>3} {len(A):3} ayat, heading {A[0]['start']/1000:.1f}s, after the end {(r['length']-A[-1]['end'])/1000:.1f}s, band {r['band']}/{r['half']}, weakest ayah {min(A,key=lambda x:x['score'])['ayah']} {min(x['score'] for x in A)}, weak words up to {max(x['weak'] for x in A)}",flush=True)
