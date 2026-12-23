# Puts an old Audacity 1.2 project together: its blocks in the order of the .aup, sound unchanged, written as 32-bit float WAV.
import sys,struct,wave,subprocess,numpy as np,xml.etree.ElementTree as X
from pathlib import Path
aup,out=Path(sys.argv[1]),sys.argv[2]; dat=aup.with_name(aup.stem+'_data'); r=X.parse(aup).getroot(); tr=[t for t in r.iter() if t.tag.endswith('wavetrack')]; N=None
for t in tr:
    q=next(x for x in t if x.tag.endswith('sequence')); n=int(q.get('numsamples')); y=np.zeros(n,np.float32); got=0; miss=[]
    for b in q:
        s=int(b.get('start'))
        for f in b:
            p=dat/(f.get('filename') or f.get('name','')).strip()
            if not p.is_file(): miss.append((f.tag,dict(f.attrib))); continue
            d=p.read_bytes()
            if f.tag.endswith('legacyblockfile'):
                # head and summary first (summarylen), then the raw samples; the width follows from the size
                L=int(f.get('len')); H=int(f.get('summarylen')); w,rest=divmod(len(d)-H,L); assert rest==0 and w in(2,4),(p,len(d),H,L)
                a=np.frombuffer(d[H:],{2:'<i2',4:'<f4'}[w]).astype(np.float32); a=a/32768 if w==2 else a; y[s:s+L]=a; got+=L; continue
            e='<' if d[:4]==b'dns.' else '>'; off,_,enc,hz,ch=struct.unpack(e+'5I',d[4:24]); a=np.frombuffer(d[off:],{3:e+'i2',6:e+'f4'}[enc]).astype(np.float32); a=a/32768 if enc==3 else a; L=int(f.get('len')); assert len(a)==L,(p,len(a),L); y[s:s+L]=a; got+=L
    print('track',t.get('name'),'offset',t.get('offset'),'gain',t.get('gain'),n,'samples',n/float(t.get('rate')),'s, filled',got,'missing',miss,'peak',abs(y).max(),'enc',enc); N=y if N is None else N
if len(tr)!=1: print('more than one track, only the first is written')
subprocess.run(['ffmpeg','-v','error','-y','-f','f32le','-ar','48000','-ac','1','-i','-','-c:a','pcm_f32le',out],input=N.tobytes(),check=True)
