"""Turn voiced windows into unit-length speaker vectors with one pinned sherpa-onnx model."""
import numpy as np
import sherpa_onnx

from decode import RATE, WINDOW
from models import model_path


def extractor(name, threads=4):
    config = sherpa_onnx.SpeakerEmbeddingExtractorConfig(
        model=str(model_path(name)), num_threads=threads, debug=False, provider='cpu')
    if not config.validate():
        raise ValueError('sherpa-onnx rejected the speaker model configuration: ' + name)
    return sherpa_onnx.SpeakerEmbeddingExtractor(config)


def embed(model, samples, starts, label):
    vectors = []
    for index, start in enumerate(starts, 1):
        stream = model.create_stream()
        stream.accept_waveform(sample_rate=RATE,
                               waveform=np.ascontiguousarray(samples[start:start + WINDOW], dtype=np.float32))
        stream.input_finished()
        if not model.is_ready(stream):
            raise ValueError(f'Speaker model was not ready after one full window in {label}')
        vectors.append(model.compute(stream))
        if index % 250 == 0:
            print(f'  {label}: {index}/{len(starts)} windows', flush=True)
    matrix = np.asarray(vectors, dtype=np.float64)
    norms = np.linalg.norm(matrix, axis=1, keepdims=True)
    if not (norms > 0).all():
        raise ValueError(f'Speaker model returned an empty vector in {label}')
    return matrix / norms
