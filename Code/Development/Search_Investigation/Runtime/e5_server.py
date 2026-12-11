"""Loopback-only OpenAI-compatible bridge to a real CPU embedding model, no LLM."""

import argparse
import json
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path

from Runtime.e5_model import Encoder

parser = argparse.ArgumentParser()
parser.add_argument("--model-dir", type=Path, required=True)
parser.add_argument("--port", type=int, default=19541)
args = parser.parse_args()
encoder = Encoder(args.model_dir)


class Handler(BaseHTTPRequestHandler):
    def answer(self, code, value):
        payload = json.dumps(value).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(payload)))
        self.end_headers()
        self.wfile.write(payload)

    def do_GET(self):
        if self.path != "/health":
            return self.answer(404, {"error": "Only /health and /v1/embeddings exist"})
        self.answer(200, {"model": "multilingual-e5-small", "device": "cpu", "llm": False})

    def do_POST(self):
        if self.path != "/v1/embeddings":
            return self.answer(404, {"error": "Only CPU embeddings are supported; no generation endpoint"})
        body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        mode = body.get("input_type")
        if mode not in {"query", "passage"}:
            return self.answer(400, {"error": "input_type must explicitly be query or passage for E5"})
        texts = body["input"]
        if isinstance(texts, str):
            texts = [texts]
        if not texts or not all(isinstance(text, str) for text in texts):
            return self.answer(400, {"error": "input must be a nonempty list of strings"})
        vectors = [encoder.encode(mode + ": " + text).tolist() for text in texts]
        self.answer(200, {"object": "list", "model": "multilingual-e5-small", "data": [
            {"object": "embedding", "index": i, "embedding": vector} for i, vector in enumerate(vectors)],
            "usage": {"prompt_tokens": 0, "total_tokens": 0}})


HTTPServer(("127.0.0.1", args.port), Handler).serve_forever()
