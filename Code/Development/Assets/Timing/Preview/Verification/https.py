#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Verify exact protected HTTPS preview bytes and access boundaries using an injected Fnox password; never print credentials or source text."""
import argparse
import base64
from datetime import datetime,timezone
import hashlib
import json
import os
from pathlib import Path
import sys
from urllib.error import HTTPError
from urllib.request import Request,HTTPRedirectHandler,build_opener

sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from serve import verify

ORIGIN='https://tatmain.javedab.com'
PREFIX='/review/maidah/'


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self,*_):raise ValueError('Protected preview must not redirect credentials or content')


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--bundle',type=Path,required=True)
    parser.add_argument('--out',type=Path,required=True)
    args=parser.parse_args();names=verify(args.bundle)
    password=os.environ.get('TATMAIN_PREVIEW_PASSWORD')
    if not password:raise ValueError('Run through the explicit Web_Runtime Fnox config; TATMAIN_PREVIEW_PASSWORD is missing')
    authorization='Basic '+base64.b64encode(('preview:'+password).encode()).decode()
    opener=build_opener(NoRedirect())

    def request(path,expected,authenticated=True,method='GET',maximum=2*1024*1024):
        headers={'Authorization':authorization} if authenticated else {}
        try:response=opener.open(Request(ORIGIN+path,headers=headers,method=method),timeout=30)
        except HTTPError as error:response=error
        with response:
            raw=response.read(maximum+1)
            if response.status!=expected or len(raw)>maximum:
                raise ValueError(f'HTTPS preview boundary failed: {path}: expected {expected}, got {response.status}; bytes={len(raw)}')
            if response.headers.get('Cache-Control')!='private, no-store':
                raise ValueError('HTTPS preview permits unexpected shared caching: '+path)
            return raw,response.headers

    request(PREFIX,401,False)
    request(PREFIX+'data.json',401,False)
    checks={}
    for name in sorted(names):
        raw,headers=request(PREFIX+name,200)
        if raw!=(args.bundle/name).read_bytes():raise ValueError('HTTPS content differs from the verified preview: '+name)
        if headers.get('Referrer-Policy')!='no-referrer' or headers.get('X-Content-Type-Options')!='nosniff':
            raise ValueError('HTTPS preview security headers are missing: '+name)
        if 'media-src https://cdn.mp3quran.net' not in headers.get('Content-Security-Policy',''):
            raise ValueError('HTTPS media CSP differs from the verified local preview')
        checks[name]={'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
    request(PREFIX,200)
    for name in ('private.json','Reviews/events.jsonl','incoming/manifest.json','Response/response.raw'):
        request(PREFIX+name,404)
    request(PREFIX+'data.json',405,method='POST')
    request('/api/healthz',200)
    result={'format':'private-preview-https-proof/v1','checked_utc':datetime.now(timezone.utc).isoformat(),
            'url':ORIGIN+PREFIX,'revision':args.bundle.name,'files':checks,'anonymous':401,'private_paths':404,
            'write':405,'same_origin_bytes_exact':True,'credential_printed':False,'manual_listening_approvals':0}
    if args.out.exists():raise ValueError('Preserve prior HTTPS evidence; select a new receipt path')
    args.out.parent.mkdir(parents=True,exist_ok=True)
    args.out.write_text(json.dumps(result,indent=2)+'\n')
    print(json.dumps({key:value for key,value in result.items() if key!='files'},indent=2))


if __name__=='__main__':main()
