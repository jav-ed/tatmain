#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Run the original-audio/source review player on loopback only, with durable manual decisions and gated export."""
import argparse
from dataclasses import replace
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
import mimetypes
import os
from pathlib import Path
import re
import subprocess
from urllib.parse import parse_qs, urlsplit

from source import DEFAULT_CACHE, load
from state import Store, ReviewError
from export import package
from waveform import envelope

WEB = Path(__file__).resolve().parent / 'Web'
STATIC = {'index.html', 'style.css', 'app.js', 'playback.js', 'editor.js', 'recognition.js'}


class Handler(BaseHTTPRequestHandler):
    protocol_version = 'HTTP/1.1'

    def log_message(self, *_):
        pass  # Review content, paths and original text never enter access logs.

    def respond_headers(self, status, content_type, length, extra=None):
        self.send_response(status)
        for key, value in {'Content-Type': content_type, 'Content-Length': str(length),
                           'Cache-Control': 'no-store', 'X-Content-Type-Options': 'nosniff',
                           'Cross-Origin-Resource-Policy': 'same-origin',
                           'Content-Security-Policy': "default-src 'self'; script-src 'self'; style-src 'self'; media-src 'self'; connect-src 'self'; img-src 'self' data:; frame-ancestors 'none'; base-uri 'none'",
                           **(extra or {})}.items():
            self.send_header(key, value)
        self.end_headers()

    def data(self, status, value):
        raw = (json.dumps(value, ensure_ascii=False, allow_nan=False) + '\n').encode()
        self.respond_headers(status, 'application/json; charset=utf-8', len(raw))
        self.wfile.write(raw)

    def same_origin(self, write=False):
        if self.headers.get('Host') != self.server.address_label:
            raise ReviewError('Request Host does not match this loopback review session')
        if self.headers.get('Sec-Fetch-Site') == 'cross-site':
            raise ReviewError('Cross-site access to private review originals is refused')
        if write and self.headers.get('Origin') != self.server.origin:
            raise ReviewError('Review writes require the exact local page origin')

    def do_GET(self):
        try:
            self.same_origin()
            path = urlsplit(self.path).path
            sources = self.server.sources
            if path == '/favicon.ico':
                return self.respond_headers(204, 'image/x-icon', 0)
            if path == '/api/session':
                return self.data(200, {'source': sources.metadata, 'ayahs': sources.ayahs, 'state': self.server.store.read()})
            if path == '/api/recognition':
                return self.data(200, sources.recognition)
            if path == '/api/waveform':
                query = parse_qs(urlsplit(self.path).query)
                return self.data(200, envelope(sources, int(query['start'][0]), int(query['end'][0])))
            if path == '/api/export':
                target = package(sources, self.server.store)
                timing_name = f"{sources.metadata['surah']:03}.json"
                raw = (target / timing_name).read_bytes()
                self.respond_headers(200, 'application/json', len(raw), {'Content-Disposition': f'attachment; filename="{timing_name}"'})
                self.wfile.write(raw)
                return
            if path == '/audio':
                return self.audio()
            if path == '/arabic':
                raw = sources.arabic.read_bytes()
                self.respond_headers(200, 'text/plain; charset=utf-8', len(raw), {'ETag': '"' + sources.metadata['reference_sha256'] + '"'})
                self.wfile.write(raw)
                return
            name = 'index.html' if path == '/' else path.removeprefix('/')
            if name not in STATIC:
                return self.data(404, {'error': 'This route is not part of the local review tool'})
            file = WEB / name
            raw = file.read_bytes()
            self.respond_headers(200, (mimetypes.guess_type(name)[0] or 'application/octet-stream') + '; charset=utf-8', len(raw))
            self.wfile.write(raw)
        except (ReviewError, ValueError, KeyError, OSError, subprocess.SubprocessError) as error:
            if isinstance(error, (BrokenPipeError, ConnectionResetError)): return
            self.data(409 if isinstance(error, ReviewError) else 422,
                      {'error': str(error), 'action': 'Correct the input or reload the review session; no decision was approved.'})

    def audio(self):
        path = self.server.sources.audio
        size = path.stat().st_size
        start, end, status = 0, size - 1, 200
        requested = self.headers.get('Range')
        extra = {'Accept-Ranges': 'bytes', 'ETag': '"' + self.server.sources.metadata['recording_sha256'] + '"'}
        if requested:
            match = re.fullmatch(r'bytes=(\d+)-(\d*)', requested)
            if match is None:
                raise ReviewError('Audio supports one explicit byte range per request')
            start = int(match[1]); end = int(match[2]) if match[2] else size - 1
            if not 0 <= start <= end < size:
                raise ReviewError('Audio byte range lies outside the original recording')
            status = 206
            extra['Content-Range'] = f'bytes {start}-{end}/{size}'
        self.respond_headers(status, 'audio/mpeg', end - start + 1, extra)
        with path.open('rb') as file:
            file.seek(start)
            remaining = end - start + 1
            while remaining:
                block = file.read(min(256 * 1024, remaining))
                if not block: raise ReviewError('Original audio ended before its declared byte count')
                self.wfile.write(block); remaining -= len(block)

    def do_POST(self):
        try:
            self.same_origin(write=True)
            if urlsplit(self.path).path != '/api/review':
                return self.data(404, {'error': 'Unknown review action'})
            if self.headers.get('Content-Type') != 'application/json':
                raise ReviewError('Review decisions require JSON, never a cross-site form')
            length = int(self.headers.get('Content-Length', '0'))
            if not 0 < length <= 256 * 1024:
                raise ReviewError('Review decision exceeds the 256 KiB request bound')
            payload = json.loads(self.rfile.read(length))
            if not isinstance(payload, dict):
                raise ReviewError('Review decision must be an object')
            self.data(200, {'state': self.server.store.save(payload)})
        except (ReviewError, ValueError, KeyError, OSError) as error:
            self.data(409 if isinstance(error, ReviewError) else 422, {'error': str(error), 'saved': False})


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--cache', type=Path, default=DEFAULT_CACHE)
    parser.add_argument('--port', type=int, default=0)
    parser.add_argument('--validation', action='store_true', help='isolated UI verification state; decisions can never be exported')
    options = parser.parse_args()
    os.umask(0o077)
    sources = load(options.cache)
    if options.validation:
        sources = replace(sources, metadata={**sources.metadata, 'validation_mode': True,
                                            'session_id': 'validation_' + sources.metadata['session_id']})
    server = ThreadingHTTPServer(('127.0.0.1', options.port), Handler)
    server.daemon_threads = True
    server.sources, server.store = sources, Store(sources)
    server.address_label = '127.0.0.1:' + str(server.server_port)
    server.origin = 'http://' + server.address_label
    print('Review player: ' + server.origin + '/', flush=True)
    print(f"Originals verified; {sources.metadata['ayah_count']} ayahs; export requires explicit completed listening reviews.", flush=True)
    try: server.serve_forever()
    except KeyboardInterrupt: pass
    finally: server.server_close()


if __name__ == '__main__':
    main()
