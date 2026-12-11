#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Serve only a checksum-verified preview bundle on loopback, with the deployed preview's CSP; never expose the private cache."""
import argparse
from functools import partial
import hashlib
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
import json
from pathlib import Path
import re
from urllib.parse import urlsplit

CSP = "default-src 'none'; script-src 'self'; style-src 'self'; connect-src 'self'; media-src https://cdn.mp3quran.net; base-uri 'none'; frame-ancestors 'none'; form-action 'none'"


def verify(bundle):
    if bundle.is_symlink() or not re.fullmatch('[0-9a-f]{64}', bundle.name):
        raise ValueError('Select the exact immutable preview revision directory')
    raw = (bundle/'manifest.json').read_bytes()
    if hashlib.sha256(raw).hexdigest() != bundle.name:
        raise ValueError('Bundle revision does not match its manifest bytes')
    manifest = json.loads(raw)
    expected = {'index.html','app.js','player.js','style.css','playback.js','recognition.js','base.css','arabic.txt','data.json'}
    if (manifest['format'] != 'private-preview-files/v1' or manifest['approved_app_publication'] is not False
            or set(manifest['files']) != expected or {item.name for item in bundle.iterdir()} != expected|{'manifest.json'}):
        raise ValueError('Unexpected preview contents or publication status')
    for name, item in manifest['files'].items():
        path = bundle/name
        if path.is_symlink() or not path.is_file() or path.stat().st_size != item['bytes']:
            raise ValueError('Unexpected or changed preview file: '+name)
        if hashlib.sha256(path.read_bytes()).hexdigest() != item['sha256']:
            raise ValueError('Preview checksum mismatch: '+name)
    return expected|{'manifest.json'}


class Handler(SimpleHTTPRequestHandler):
    allowed = set()

    def send_head(self):
        parsed = urlsplit(self.path)
        if parsed.query or parsed.path not in {'/','/index.html'}|{'/'+name for name in self.allowed}:
            self.send_error(404); return None
        return super().send_head()

    def end_headers(self):
        self.send_header('Content-Security-Policy', CSP)
        self.send_header('X-Content-Type-Options', 'nosniff')
        self.send_header('Referrer-Policy', 'no-referrer')
        self.send_header('Cache-Control', 'private, no-store')
        super().end_headers()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--bundle', type=Path, required=True)
    parser.add_argument('--port', type=int, default=18480)
    args = parser.parse_args(); Handler.allowed = verify(args.bundle)
    if not 1024 <= args.port <= 65535: raise ValueError('Choose an unprivileged loopback port')
    with ThreadingHTTPServer(('127.0.0.1',args.port), partial(Handler,directory=str(args.bundle))) as server:
        print(f'Private preview verification: http://127.0.0.1:{args.port}/', flush=True)
        server.serve_forever()


if __name__ == '__main__': main()
