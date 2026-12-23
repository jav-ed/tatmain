# Step 1 of the German ayah times: for every 20 ms of a recording, how likely each letter sounds (a German speech model, Apache 2.0). Saves one array per surah; the sound is only read.
#   letters.py MP3 MODEL OUT [surah ...]   resumes; on this machine started again by a loop, the card is small and shared
import sys,subprocess,time,numpy as np,torch
from pathlib import Path
from transformers import Wav2Vec2ForCTC
src,model,out=map(Path,sys.argv[1:4]); only=sys.argv[4:]; out.mkdir(exist_ok=True)
# This card (MX550) gives no numbers for convolutions in half precision, so those two parts stay in full; checked against full precision on the CPU: 99.8% the same letter.
m=Wav2Vec2ForCTC.from_pretrained(model,dtype=torch.float32).eval().half(); w2=m.wav2vec2
for c in (w2.feature_extractor,w2.encoder.pos_conv_embed): c.float()
w2.feature_extractor.register_forward_hook(lambda mod,i,o:o.half())
w2.encoder.pos_conv_embed.register_forward_pre_hook(lambda mod,i:(i[0].float(),)); w2.encoder.pos_conv_embed.register_forward_hook(lambda mod,i,o:o.half())
m.cuda(); torch.cuda.set_per_process_memory_fraction(1.0)
SR,CHUNK,CTX=16000,10,2; HOP=320
for f in sorted(src.glob('*.mp3'),reverse=True) if not only else [src/f'{s}.mp3' for s in only]:
    o=out/f'{f.stem}.npy'
    if o.exists(): continue
    t=time.time(); x=np.frombuffer(subprocess.run(['ffmpeg','-v','error','-i',str(f),'-ac','1','-ar',str(SR),'-f','f32le','-'],capture_output=True,check=True).stdout,np.float32)
    n=len(x)//HOP; parts=[]
    for a in range(0,n,CHUNK*50):
        b=min(n,a+CHUNK*50); l=max(0,a-CTX*50); r=min(n,b+CTX*50)
        w=x[l*HOP:r*HOP+80]; w=(w-w.mean())/np.sqrt(w.var()+1e-7)
        if len(w)<400*4: w=np.pad(w,(0,1600-len(w)))
        with torch.inference_mode(): e=m(torch.from_numpy(w.copy())[None].cuda()).logits[0].float().log_softmax(-1).cpu().numpy()
        e=e[a-l:a-l+(b-a)]
        if len(e)<b-a: e=np.pad(e,((0,b-a-len(e)),(0,0)),mode='edge')
        assert np.isfinite(e).all(),f'{f.stem}: the model gave no numbers'
        parts.append(e.astype(np.float16))
    np.save(o,np.concatenate(parts)); print(f.stem,round(len(x)/SR),'s of sound in',round(time.time()-t,1),'s',flush=True)
