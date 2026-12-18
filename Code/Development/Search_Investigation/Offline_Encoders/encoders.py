"""Checked ONNX inputs for offline retrieval. Only numeric representations leave the encoder."""
import hashlib
from pathlib import Path
import numpy as np
import onnxruntime as ort
import importlib
from tokenizers import Tokenizer

PINS = {
    "compact": ("8ec83446482a69210a6c2a805dda37a988deb6bc1b9b915d0012eddb9eec4d5f",
                "2767bcd6ab95bd0b272d248bec3ddb6f6cf7723af224ced6d3f16b5caa60690d"),
    "original": ("ca456c06b3a9505ddfd9131408916dd79290368331e7d76bb621f1cba6bc8665",
                 "0b44a9d7b51c3c62626640cda0e2c2f70fdacdc25bbbd68038369d14ebdf4c39"),
    "bekko": ("96d8cc6199e96357b21b2fb12f6d7ffd2d4abc7b182fe94b5468fbd6dc819af7",
              "8bd47075711f75a143d1b78e01a41cc65c1c591b00d3cfeffc23db07adce1392"),
}


def check_files(name, model, tokenizer):
    for path, digest in zip([model, tokenizer], PINS[name], strict=True):
        with Path(path).open("rb") as stream:
            if hashlib.file_digest(stream, "sha256").hexdigest() != digest:
                raise ValueError(f"{name}: unexpected model or tokenizer at {path}, expected {digest}")


class Encoder:
    def __init__(self, name, model, tokenizer):
        self.name = name
        self.limit = 8192 if name == "bekko" else 512
        if name == "compact":
            self.pieces = importlib.import_module("sentencepiece").SentencePieceProcessor(model_file=str(tokenizer))
        else:
            self.tokenizer = Tokenizer.from_file(str(tokenizer))
            self.tokenizer.no_truncation()
            self.tokenizer.no_padding()
        options = ort.SessionOptions()
        options.intra_op_num_threads = options.inter_op_num_threads = 1
        options.add_session_config_entry("session.intra_op.allow_spinning", "0")
        self.session = ort.InferenceSession(str(model), options, providers=["CPUExecutionProvider"])
        self.inputs = [item.name for item in self.session.get_inputs()]

    def ids(self, text: str, query: bool):
        if self.name == "bekko":
            return self.tokenizer.encode(text).ids
        prompt = ("query: " if query else "passage: ") + text
        if self.name == "original":
            return self.tokenizer.encode(prompt).ids
        # Same fairseq special IDs as the pinned Answer Lookup encoder.
        pieces = self.pieces.encode(prompt, out_type=int)
        return [0, *[3 if piece == 0 else piece + 1 for piece in pieces], 2]

    def vector(self, ids):
        if not 0 < len(ids) <= self.limit:
            raise ValueError(f"{self.name}: {len(ids)} tokens outside 1..{self.limit}, refusing truncation")
        tokens = np.array([ids], dtype=np.int64)
        values = {"input_ids": tokens, "attention_mask": np.ones_like(tokens),
                  "token_type_ids": np.zeros_like(tokens)}
        hidden, = self.session.run(None, {key: values[key] for key in self.inputs})
        if not isinstance(hidden, np.ndarray) or hidden.shape != (1, len(ids), 384):
            raise ValueError(f"{self.name}: expected a single unpadded 384-wide token matrix")
        return units(hidden[0].mean(axis=0))


def units(values):
    norm = np.linalg.norm(values, axis=-1, keepdims=True)
    if not np.all(np.isfinite(norm) & (norm > 0)):
        raise ValueError("Non-finite or zero-length embedding")
    return values / norm


def quantized(rows):
    scales = np.max(np.abs(rows), axis=1, keepdims=True) / 127
    return np.rint(rows / scales).astype(np.int8).astype(np.float32) * scales
