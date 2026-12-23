# Asks for the size of every ayah file of two voices at the Islamic Network: four connections, together 8 a second (their limit is 70 in 7 seconds). Resumes.
#   sizes.py OUT
import http.client,sys,threading,time,queue
from pathlib import Path
R=Path(sys.argv[1]); lock=threading.Lock(); nxt=[time.time()]
def turn():
    with lock: t=max(nxt[0],time.time()); nxt[0]=t+0.125
    time.sleep(max(0,t-time.time()))
q=queue.Queue()
for ed,rate in (('ur.khan',64),('en.walk',192)):
    f=R/f'{ed}.txt'; done={l.split('|')[0] for l in f.read_text().splitlines()} if f.exists() else set()
    for n in range(1,6237):
        if str(n) not in done: q.put((ed,rate,n))
def work():
    c=None
    while True:
        try: ed,rate,n=q.get_nowait()
        except queue.Empty: return
        for k in range(8):
            turn()
            try:
                c=c or http.client.HTTPSConnection('cdn.islamic.network',timeout=20); c.request('HEAD',f'/quran/audio/{rate}/{ed}/{n}.mp3',headers={'User-Agent':'Mozilla/5.0'}); r=c.getresponse(); r.read()
                if r.status==429 or r.status>=500: time.sleep(8); c=None; continue
                with lock, (R/f'{ed}.txt').open('a') as o: o.write(f"{n}|{r.status}|{r.getheader('Content-Length')}|{r.getheader('Last-Modified')}\n")
                break
            except Exception: c=None; time.sleep(3)
        else: print('no answer',ed,n,flush=True)
T=[threading.Thread(target=work) for _ in range(4)]; [t.start() for t in T]; [t.join() for t in T]; print('ALL DONE')
