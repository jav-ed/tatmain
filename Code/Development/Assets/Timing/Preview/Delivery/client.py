#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Plan/stage a verified private phone-preview bundle; activation requires an exact clean deployed Caddy commit."""
import argparse
import json
from pathlib import Path
import shlex
import subprocess
import sys

HERE=Path(__file__).resolve().parent
sys.path.insert(0,str(HERE.parent))
from serve import verify

SSH=['ssh','-o','BatchMode=yes','-o','ClearAllForwardings=yes','-o','ConnectTimeout=10']


def remote(action,bundle,commit=None):
    value={'action':action,'revision':bundle.name,'runtime_commit':commit}
    source='import sys,types\nmodule=types.ModuleType("preview_bundle")\nsys.modules["preview_bundle"]=module\n'
    source+=f'exec({(HERE.parent/"serve.py").read_text()!r},module.__dict__)\n'
    source+=(HERE/'remote.py').read_text()
    result=subprocess.run([*SSH,'g12','python3 - '+shlex.quote(json.dumps(value))],input=source,text=True,capture_output=True,timeout=60)
    if result.returncode:raise RuntimeError('Private preview '+action+' failed:\n'+result.stderr)
    return json.loads(result.stdout)


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('command',choices=('plan','stage','activate'))
    parser.add_argument('--bundle',required=True,type=Path)
    parser.add_argument('--runtime-commit')
    args=parser.parse_args();bundle=args.bundle.absolute();verify(bundle)
    if args.command=='plan':
        print(json.dumps({'host':'g12','revision':bundle.name,'root':'/srv/hosting/tatmain/preview/store/reviews/maidah',
                          'files':len(list(bundle.iterdir())),'network':False,'activation':False,'approved_app_publication':False},indent=2));return
    if args.command=='activate':
        if not args.runtime_commit:parser.error('activate requires --runtime-commit FULL_REVIEWED_SHA')
        print(json.dumps(remote('activate',bundle,args.runtime_commit),indent=2));return
    reservation=remote('reserve',bundle)
    if not reservation['already_staged']:
        expected='/srv/hosting/tatmain/preview/store/reviews/maidah/incoming/'+bundle.name
        if reservation['incoming']!=expected:raise ValueError('Server reserved an unexpected private-preview path')
        subprocess.run(['rsync','-rt','--checksum','--partial','--partial-dir=.rsync-partial','--delay-updates','--fsync',
                        '--chmod=Du=rwx,Fu=rw','--info=progress2','-e',shlex.join(SSH),str(bundle)+'/',
                        'g12:'+expected+'/'],check=True)
    print(json.dumps(remote('finalize',bundle),indent=2))


if __name__=='__main__':main()
