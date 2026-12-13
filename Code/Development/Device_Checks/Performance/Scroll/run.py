"""Measure repeatable scroll windows in the isolated benchmark app. Only the fixture receives input."""
import argparse, contextlib, json, re, socketserver, threading, time, sys
from pathlib import Path

tool = Path('.agents/skills/app-skills/Code/Device').resolve()
sys.path.insert(0,str(tool))
from adb_tools import adb, ensure_awake, pick_serial, verify_installed_apk
from device import layout, find

package = "com.javedab.tatmain.scrollbench"
chunk = bytes(16384)
length = 16 * 1024**2
rate = 5 * 1024**2

class Host(socketserver.BaseRequestHandler):
    def handle(self):
        start = time.monotonic()
        for idx in range(length // len(chunk)):
            self.request.sendall(chunk)
            self.server.sent += len(chunk)
            target = start + (idx + 1) * len(chunk) / rate
            time.sleep(max(0, target - time.monotonic()))

@contextlib.contextmanager
def serve(serial):
    with socketserver.TCPServer(('127.0.0.1',0),Host) as server:
        server.sent = 0
        adb(serial,'reverse','--no-rebind','tcp:38643',f'tcp:{server.server_address[1]}')
        try:
            threading.Thread(target=server.serve_forever,daemon=True).start()
            yield server
        finally:
            adb(serial,'reverse','--remove','tcp:38643')
            server.shutdown()

def foreground(serial):
    focus = adb(serial,'shell','dumpsys window | grep mCurrentFocus')
    if f'{package}/' not in focus:
        sys.exit('Screen changed or a dialog intervened. Stopping before input.')

def check_list(serial):
    foreground(serial)
    windows = layout(serial)
    if not find(windows,'All surahs'):
        sys.exit('All surahs is not visible. No gestures sent.')
    foreground(serial)

def wait_marker(serial, name, timeout):
    deadline = time.monotonic()+timeout
    while time.monotonic()<deadline:
        if adb(serial,'shell',f'run-as {package} test -f files/{name} && echo yes || echo no').strip()=='yes':
            return
        time.sleep(0.4)
    sys.exit(f'Missing {name} in the benchmark app after {timeout} seconds')

def ticks(serial,pid):
    stat=adb(serial,'shell',f'run-as {package} cat /proc/{pid}/task/{pid}/stat')
    return sum(map(int,stat.rsplit(") ",1)[1].split()[11:13]))

def swipe(serial,w,h,down):
    y1,y2 = (int(h*.78),int(h*.34))
    if down: y1,y2 = y2,y1
    x=int(w*.51)
    foreground(serial)
    adb(serial,'shell','input','swipe',str(x),str(y1),str(x),str(y2),'410')
    time.sleep(.31)

def frames(serial):
    dump = adb(serial,'shell','dumpsys','gfxinfo',package)
    def count(key):
        found=re.search('^'+re.escape(key)+r':\s*(\d+)',dump,re.M)
        if not found: raise ValueError(f'No {key} counter in gfxinfo')
        return int(found[1])
    return {k:count(k) for k in ('Total frames rendered','Janky frames','Number Slow UI thread','50th percentile','90th percentile','95th percentile','99th percentile','95th gpu percentile')}

def run():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--device',required=True)
    parser.add_argument('--apk',type=Path,required=True)
    parser.add_argument('--out',type=Path,required=True)
    args=parser.parse_args()
    serial=pick_serial(args.device)
    ensure_awake(serial)
    apk=verify_installed_apk(serial,args.apk,package)
    # Android can reserve the last free blocks before df reaches zero.
    available = int(adb(serial, "shell", "df -k /data | tail -1").split()[3])
    if available < 512 * 1024:
        sys.exit(f"Only {available} KiB available on /data. Use a test device with 512 MiB of headroom.")
    wait_marker(serial,'bench-ready',120)
    check_list(serial)
    w,h=map(int,re.findall(r'(\d+)x(\d+)',adb(serial,'shell','wm','size'))[-1])
    if w >= h: sys.exit('Use portrait for the comparison.')
    hz=int(adb(serial,'shell','getconf','CLK_TCK'))
    pid=adb(serial,'shell','pidof',package).strip()
    if not pid.isdigit(): sys.exit('The test app must be running.')
    results=[]
    for i in range(6): swipe(serial,w,h,i%2)
    with serve(serial) as server:
        for phase in ('idle-a','transfer-1','transfer-2','idle-b'):
            check_list(serial)
            active=phase.startswith('transfer')
            if active:
                n=phase[-1]
                before=server.sent
                adb(serial,'shell','run-as',package,'touch',f'files/start-{n}')
                deadline=time.monotonic()+6
                while server.sent==before and time.monotonic()<deadline: time.sleep(.05)
                if server.sent==before: sys.exit('Fixture failed to start, discarding comparison.')
            time.sleep(.8)
            adb(serial,'shell','dumpsys','gfxinfo',package,'reset')
            t0=ticks(serial,pid)
            start, base=time.monotonic(),server.sent
            for i in range(10): swipe(serial,w,h,i%2)
            elapsed=time.monotonic()-start
            rate_mib=(server.sent-base)/elapsed/1024**2
            cpu=(ticks(serial,pid)-t0)/hz/elapsed*100
            foreground(serial)
            result=frames(serial)
            if result['Total frames rendered']<80 or (active and not 4.0 < rate_mib < 6.0) or (not active and rate_mib):
                sys.exit(f'Incomplete sample {phase}, {rate_mib:.1f} MiB/s, {result}')
            result.update(phase=phase,seconds=round(elapsed,2),MiB_per_s=round(rate_mib,2),main_cpu_percent=round(cpu,1))
            print(result,flush=True)
            results.append(result)

            if active:
                wait_marker(serial,f'done-{n}',35)
                if server.sent-before != 6*length: sys.exit('A benchmark file did not finish')
                time.sleep(2)
    check_list(serial)
    args.out.write_text(json.dumps(dict(apk=apk,windows=results),indent=2))

if __name__=='__main__': run()
