"""Measure the English specialist and its base under an identical BERT retrieval contract."""
import argparse
import hashlib
import importlib
import json
import sys
from pathlib import Path

import numpy as np
from tokenizers import Tokenizer

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from compare import assess, read_source
from judgments import load, prompts
from ranking import fuse, lexical, ranked

PINS = {
    "intfloat": ("e272f3049e853b47cb5ca3952268c6662abda68f", "model.safetensors",
                 "0e4a057e563dbc864f4b185928e7a925975bead9893c7a22c84fd224075e2031",
                 "f656aaad4f744684502111ee8b37de67f9a58fdf947dfca698a9ab557556c41d",
                 "5fd1c882abbd30517dced455a2c9768945ec726b96727927e4959348d9de550b"),
    "mustapha": ("ad45e7fd7c358b6cde052adea37424df515b5cde", "pytorch_model.bin",
                 "fad09317c5f9b844024d0b4219bf4e006dc5a7a958079b18cb3300d363d0f4d6",
                 "1c06a5380e6d4420e09b20a2264ac342c46716cf07b66d6fc381b470d4de3944",
                 "cb374d6bc042c22455946f4e09a89d29882a199fdaf8fb25be00dc8b8857a448"),
}


def encoder(work, name, torch):
    transformers = importlib.import_module("transformers")
    folder = work / name
    _, filename, *pins = PINS[name]
    for file, pin in zip((filename, "config.json", "tokenizer.json"), pins, strict=True):
        with (folder / file).open("rb") as stream:
            if hashlib.file_digest(stream, "sha256").hexdigest() != pin:
                raise ValueError(f"{name}/{file}: study fingerprint mismatch")
    tokenizer = Tokenizer.from_file(str(folder/"tokenizer.json"))
    tokenizer.no_truncation()
    tokenizer.no_padding()
    config = transformers.BertConfig.from_json_file(str(folder/"config.json"))
    model = transformers.BertModel(config)
    if name == "intfloat":
        weights = importlib.import_module("safetensors.torch").load_file(folder/filename)
    else:
        weights = torch.load(folder/filename, map_location="cpu", weights_only=True)
    # This version of Transformers reconstructs the position buffer on load.
    if not torch.equal(weights.pop("embeddings.position_ids"), model.embeddings.position_ids):
        raise ValueError(f"{name}: position buffer differs from checkpoint")
    model.load_state_dict(weights, strict=True)
    model.eval()
    return tokenizer, model


def vectors(pair, prompts, prefix, torch):
    tokenizer, model = pair
    ids = [tokenizer.encode(prefix + text).ids for text in prompts]
    longest = max(map(len, ids))
    if longest > 512:
        raise ValueError(f"{longest} tokens exceeds model window, refusing truncation")
    groups = sorted(range(len(ids)), key=lambda index: len(ids[index]))
    output = np.empty((len(ids), 384), dtype=np.float32)
    with torch.inference_mode():
        for offset in range(0, len(groups), 24):
            block = groups[offset:offset+24]
            tokens = torch.nn.utils.rnn.pad_sequence([torch.tensor(ids[i]) for i in block], batch_first=True)
            mask = tokens.ne(0).long()
            hidden = model(input_ids=tokens, attention_mask=mask).last_hidden_state
            pooled = (hidden * mask.unsqueeze(2)).sum(1) / mask.sum(1, keepdim=True)
            output[block] = torch.nn.functional.normalize(pooled, dim=1).numpy()
    if not np.allclose(np.linalg.norm(output, axis=1), 1, atol=1e-5):
        raise ValueError("Invalid English embedding norms")
    return output


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("work","assets","output"):
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    torch = importlib.import_module("torch")
    torch.set_num_threads(3)
    source = read_source(args.assets, "en.sahih")
    _, _, spans = load(args.work, list(source))
    report = {"torch": torch.__version__, "pins": PINS, "runs": {}}
    for name in PINS:
        pair = encoder(args.work, name, torch)
        matrix = vectors(pair, source.values(), "passage: ", torch)
        runs = {}
        for file in ("topics.tsv","everyday.tsv"):
            queries = prompts(file,"en")
            scores = vectors(pair, queries.values(), "query: ", torch) @ matrix.T
            semantic = ranked(scores)
            hybrid = fuse(lexical(source.values(), queries.values()), semantic)
            runs[file] = {method: assess(list(queries), ranks, spans)
                          for method, ranks in (("semantic",semantic), ("hybrid",hybrid))}
            print(name, file, [(m, row["top1"], row["top3"], row["top10"]) for m,row in runs[file].items()], flush=True)
        report["runs"][name] = runs
    read_source(args.assets, "en.sahih")
    with args.output.open("x") as stream:
        json.dump(report, stream, indent=1, allow_nan=False)


if __name__ == "__main__":
    main()
