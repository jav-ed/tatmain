#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Verify the provider's exact streaming bytes against the retained original; never mirror the recording or send credentials."""
import argparse
from datetime import datetime,timezone
import hashlib
import json
from pathlib import Path
import sys
import time
from urllib.parse import urlsplit
from urllib.request import Request,urlopen,HTTPRedirectHandler,build_opener

sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'Review'))
from source import load,ROOT
from reference import MANIFESTS
from Archive.cache import write,private_directory


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self,*_): raise ValueError('Provider verification refuses an unreviewed streaming redirect')


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--out',type=Path,required=True)
    args=parser.parse_args(); sources=load()
    request=json.loads((sources.cache/'Request/request.json').read_text()); identity=request['recording']
    manifest=json.loads((MANIFESTS/'audio_manifest.json').read_text())['sets']
    template=manifest[str(Path(identity['path']).parent)]['source']
    if '<SSS>' not in template: raise ValueError('This review profile needs an explicit three-digit provider URL template')
    url=template.replace('<SSS>','005'); parsed=urlsplit(url)
    if parsed.scheme!='https' or not parsed.hostname.endswith('.mp3quran.net') or parsed.query or parsed.username:
        raise ValueError('Provider URI must be an explicit credential-free HTTPS MP3Quran recording')
    target=args.out.resolve()
    if not target.is_relative_to(ROOT.resolve()) or target.exists(): raise ValueError('Choose a new private provider-verification receipt')
    private_directory(target.parent)
    received=0; checksum=hashlib.sha256(); started=time.monotonic(); quarter=1
    with build_opener(NoRedirect()).open(Request(url,headers={'User-Agent':'Tatmain/recording-identity-review'}),timeout=30) as response:
        if response.status!=200 or int(response.headers['Content-Length'])!=identity['bytes']:
            raise ValueError('Provider does not serve the exact expected recording size; no alternate audio is selected')
        while block:=response.read(256*1024):
            received+=len(block); checksum.update(block)
            if received>identity['bytes'] or time.monotonic()-started>180: raise ValueError('Provider identity check exceeded its byte/time bound')
            if received/identity['bytes']>=quarter/4:
                print(f'Verified stream progress: {received}/{identity["bytes"]} bytes.',flush=True); quarter+=1
    if received!=identity['bytes'] or checksum.hexdigest()!=identity['sha256']:
        raise ValueError('Current provider recording differs from the retained original; do not use these timings for it')
    write(target,{'format':'review-provider-identity/v1','url':url,'bytes':received,'sha256':checksum.hexdigest(),
                  'checked_utc':datetime.now(timezone.utc).isoformat(),'mirrored':False})
    print('Current provider bytes match the exact reviewed recording; no audio was mirrored.',flush=True)


if __name__=='__main__': main()
