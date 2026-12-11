"""Minimal shared CPU encoder; search artifacts never replace source text."""

import numpy as np
import onnxruntime as ort
from tokenizers import Tokenizer


class Encoder:
    def __init__(self, directory):
        options = ort.SessionOptions()
        options.intra_op_num_threads = 2
        options.inter_op_num_threads = 1
        options.enable_cpu_mem_arena = False
        self.session = ort.InferenceSession(str(directory / "onnx/model.onnx"), options, providers=["CPUExecutionProvider"])
        self.tokenizer = Tokenizer.from_file(str(directory / "tokenizer.json"))
        self.tokenizer.enable_truncation(max_length=512)
        self.tokenizer.enable_padding(pad_id=1, pad_token="<pad>")

    def encode(self, text):
        encoded = self.tokenizer.encode(text)
        candidates = {"input_ids": np.array([encoded.ids], dtype=np.int64),
            "attention_mask": np.array([encoded.attention_mask], dtype=np.int64),
            "token_type_ids": np.array([encoded.type_ids], dtype=np.int64)}
        feed = {item.name: candidates[item.name] for item in self.session.get_inputs()}
        hidden = self.session.run(None, feed)[0]
        mask = candidates["attention_mask"][..., None]
        if not isinstance(hidden, np.ndarray):
            raise TypeError(f"E5 output contract: expected a dense NumPy token tensor, received {type(hidden).__name__}")
        if hidden.ndim != 3 or hidden.shape[:2] != mask.shape[:2]:
            raise ValueError(f"E5 output contract: token tensor shape {hidden.shape} does not align with mask {mask.shape}")
        mean = (hidden * mask).sum(axis=1) / mask.sum(axis=1)
        return (mean / np.linalg.norm(mean, axis=1, keepdims=True))[0]
