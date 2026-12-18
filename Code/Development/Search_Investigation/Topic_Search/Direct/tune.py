"""Small query-side fine-tune. Only numeric scores leave memory, including for the trained block."""
import argparse
import hashlib
import importlib
import json
import sys
from pathlib import Path

import numpy as np
from tokenizers import Tokenizer

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from compare import assess, ranked, read_source
from judgments import load, prompts
from matrices import load_model, encode

PINS = {
    "train/config.json": "950f344b034bb96a6ac3da045b1cd5ba037c08d8e4978471d407324622f8878e",
    "train/model.safetensors": "5db74812b69eb6c17845f5ecaab533e6e0816877fcf9639a25dd187862d0e885",
}


def batch(torch, model, ids):
    tokens = torch.nn.utils.rnn.pad_sequence(ids, batch_first=True)
    mask = tokens.ne(0).long()
    hidden = model(input_ids=tokens, attention_mask=mask).last_hidden_state
    pooled = (hidden * mask.unsqueeze(2)).sum(1) / mask.sum(1,keepdim=True)
    return torch.nn.functional.normalize(pooled,dim=1)


def experiment(torch, args, data, training, held, spans, documents, onnx_queries):
    # A fresh copy of the exact pretrained checkpoint for each comparison.
    torch.manual_seed(20261213)
    model, info = importlib.import_module("transformers").ModernBertModel.from_pretrained(
        str(args.work/"train"), local_files_only=True, dtype=torch.float32, attn_implementation="eager",
        output_loading_info=True)
    if any(info.values()) or set(training) & set(held):
        raise ValueError(f"Incorrect checkpoint or overlapping question IDs: {info}")
    for name, parameter in model.named_parameters():
        parameter.requires_grad_(name.startswith("layers.3."))
    params = [p for p in model.parameters() if p.requires_grad]
    if len(params) != 6:
        raise ValueError("Expected the six tensors of Bekko's fourth block")
    token = Tokenizer.from_file(str(args.work/"tokenizer.json"))
    token.no_padding()
    token.no_truncation()
    ids = {key: torch.tensor(token.encode(text).ids) for key,text in data.items()}
    if max(map(len, ids.values())) > 8192:
        raise ValueError("Study query exceeds Bekko's full token limit")

    def snapshot(keys):
        model.eval()
        with torch.no_grad():
            return torch.cat([batch(torch,model,[ids[k] for k in keys[i:i+16]])
                              for i in range(0,len(keys),16)]).numpy()

    def score(keys, queries):
        return assess(keys, ranked(queries @ documents.T), spans)

    before = snapshot(held)
    agreement = np.sum(before * onnx_queries, axis=1)
    if not np.all(np.isfinite(agreement)) or np.min(agreement)<.98:
        raise ValueError(f"Initial PyTorch vs ONNX agreement failed: {np.min(agreement)}")
    output = {"min_cosine":float(np.min(agreement)), "trainable":sum(p.numel() for p in params),
              "train_base":score(training,snapshot(training)), "held_base":score(held,before)}
    targets = torch.zeros(len(training),len(documents))
    for i, key in enumerate(training):
        for group in spans[key]:
            targets[i,sorted(group)] += 1/(len(group)*len(spans[key]))
    if not torch.allclose(targets.sum(1),torch.ones(len(training))):
        raise ValueError("Each positive query must carry one unit of target mass")
    doc = torch.from_numpy(documents)
    optimizer = torch.optim.AdamW(params,lr=5e-5,weight_decay=.01)
    model.train()
    # Full matrix negatives. Freeze the number of epochs independently of evaluation ranks.
    for _ in range(8):
        order = torch.randperm(len(training)).tolist()
        for start in range(0,len(order),16):
            indices = order[start:start+16]
            optimizer.zero_grad()
            vectors = batch(torch,model,[ids[training[i]] for i in indices])
            loss = torch.nn.functional.cross_entropy((vectors @ doc.T)/.04, targets[indices])
            if not torch.isfinite(loss):
                raise ValueError("Non-finite training loss")
            loss.backward()
            torch.nn.utils.clip_grad_norm_(params,1.,error_if_nonfinite=True)
            optimizer.step()
    output.update({"train_fit":score(training,snapshot(training)), "held_fit":score(held,snapshot(held))})
    return output


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("work","ram","assets","output"):
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    torch = importlib.import_module("torch")
    torch.set_num_threads(2)
    for name, pin in PINS.items():
        with (args.work / name).open("rb") as stream:
            if hashlib.file_digest(stream, "sha256").hexdigest()!=pin:
                raise ValueError(f"{name}: study fingerprint mismatch")
    sources = read_source(args.assets,"en.sahih")
    arabic, split, spans = load(args.work,list(sources))
    personal = prompts("everyday.tsv","en")
    english = prompts("topics.tsv","en")
    english.update(personal)
    matrix = np.load(args.ram/"en.sahih.npy",allow_pickle=False)
    onnx = load_model(args.work)
    results = {"pins":PINS, "runs":{}}
    for lang, data in [("english",english),("arabic",arabic)]:
        if lang=="english":
            train = [k for k in data if k in spans and k not in personal]
            test = list(personal)
        else:
            train = [k for k in data if k in spans and split[k]=="train"]
            test = [k for k in data if k in spans and split[k]=="test"]
        original = encode(onnx,[data[k] for k in test])
        report = experiment(torch,args,data,train,test,spans,matrix,original)
        results["runs"][lang] = report
        print(lang, report["min_cosine"], [report[k]["top3"] for k in
              ("train_base","train_fit","held_base","held_fit")],flush=True)
    read_source(args.assets,"en.sahih")
    with args.output.open("x") as stream:
        json.dump(results,stream,indent=1,allow_nan=False)


if __name__=="__main__":
    main()
