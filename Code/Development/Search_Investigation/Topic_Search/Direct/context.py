"""Test context and supervised query adaptation without any topic index or text generation."""
import argparse
import json
import sys
from pathlib import Path
import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from compare import assess, gates, SOURCES, read_source
from judgments import load, prompts, fingerprints
from matrices import load_model, encode
from ranking import fuse, lexical, ranked


def neighbors(scores, keys, radius):
    # The centre keeps half the weight. No window can cross a surah boundary.
    surah = np.asarray([s for s, _ in keys])
    adjacent = np.zeros_like(scores)
    count = np.zeros(len(keys), dtype=np.float32)
    for gap in range(1, radius+1):
        inside = surah[gap:] == surah[:-gap]
        adjacent[:, gap:] += scores[:, :-gap] * inside
        adjacent[:, :-gap] += scores[:, gap:] * inside
        count[gap:] += inside
        count[:-gap] += inside
    if np.min(count) == 0:
        raise ValueError("Missing neighbour within a surah")
    return .5 * (scores + adjacent / count)


def centers(rows):
    return rows / np.linalg.norm(rows, axis=1, keepdims=True)


def fit(ids, queries, passages, spans):
    # Exact softmax over the full collection. Give each direct range equal mass.
    labels = np.zeros((len(ids),len(passages)), dtype=np.float32)
    for i, key in enumerate(ids):
        for group in spans[key]:
            labels[i, sorted(group)] += 1 / (len(group) * len(spans[key]))
    if not np.allclose(labels.sum(axis=1),1):
        raise ValueError("Training labels must sum to one per query")
    # Identity start and a fixed small update budget. The encoder and passage index remain frozen.
    eye = np.eye(queries.shape[1], dtype=np.float32)
    weight = eye.copy()
    for _ in range(20):
        output = queries @ weight
        unit = centers(output)
        logits = (unit @ passages.T) / .04
        exp = np.exp(logits - logits.max(axis=1, keepdims=True))
        residual = exp / exp.sum(axis=1, keepdims=True) - labels
        grad = residual @ passages / (.04 * len(ids))
        grad -= unit * (grad * unit).sum(axis=1, keepdims=True)
        grad /= np.linalg.norm(output, axis=1, keepdims=True)
        weight -= .2 * (queries.T @ grad + .01 * (weight-eye))
    if not np.all(np.isfinite(weight)):
        raise ValueError("Query projection has non-finite coefficients")
    return weight


def measure(ids, scores, spans, words=None):
    ranking = ranked(scores)
    result = {"direct": assess(ids,ranking,spans)}
    if words is not None:
        result["hybrid"] = assess(ids, fuse(words,ranking),spans)
    return result


def compare_context(questions, qvec, passages, keys, spans, words=None):
    ids = list(questions)
    scores = qvec @ passages.T
    result = {"solo":measure(ids,scores,spans,words)}
    for radius in (1,2):
        result[str(radius)] = measure(ids,neighbors(scores,keys,radius),spans,words)
    return result


def transfer(train, test, queries, passages, spans):
    if set(train) & set(test):
        raise ValueError("Training and evaluation share question IDs")
    train_vec = np.stack([queries[key] for key in train])
    held_vec = np.stack([queries[key] for key in test])
    weight = fit(train, train_vec, passages, spans)
    return {"train_count": len(train),
            "held_base": assess(test, ranked(held_vec @ passages.T), spans),
            "held_fit": assess(test, ranked(centers(held_vec @ weight) @ passages.T), spans),
            "train_base": assess(train, ranked(train_vec @ passages.T), spans),
            "train_fit": assess(train, ranked(centers(train_vec @ weight) @ passages.T), spans)}


def run(args):
    model = load_model(args.work)
    baseline = json.loads(args.prior.read_bytes())
    if fingerprints(args.work) != baseline["inputs"]:
        raise ValueError("Query sets or judgments differ from the first topic study")
    sources = {src:read_source(args.assets,src) for src in SOURCES}
    keys = list(sources[SOURCES[0]])
    arabic, split, spans = load(args.work, keys)
    ar_ids = list(arabic)
    ar_vectors = encode(model, arabic.values())
    ar_map = dict(zip(ar_ids, ar_vectors, strict=True))
    train = [k for k in ar_ids if split[k]=="train" and k in spans]
    test = [k for k in ar_ids if split[k]=="test" and k in spans]
    output = {"context": {}, "arabic": {}, "english": {}}
    for lang,src in zip(("en","de","ur"),SOURCES,strict=True):
        matrix = np.load(args.ram / f"{src}.npy",allow_pickle=False)
        if list(sources[src]) != keys or matrix.shape != (6236,384):
            raise ValueError(f"{src}: missing reference or wrong matrix shape")
        short = prompts("topics.tsv",lang)
        vectors = encode(model, short.values())
        words = lexical(sources[src].values(),short.values())
        scores = compare_context(short,vectors,matrix,keys,spans,words)
        if scores["solo"]["direct"] != baseline["runs"][lang]["metrics"][src]:
            raise ValueError(f"{src}: original ranks did not reproduce")
        output["context"][lang] = scores
        arabic_run = transfer(train,test,ar_map,matrix,spans)
        base = ar_vectors @ matrix.T
        for radius in (1,2):
            contextual = neighbors(base,keys,radius)
            arabic_run[f"radius_{radius}"] = gates(ar_ids,contextual,ranked(contextual),spans,split)
        output["arabic"][lang] = arabic_run
        if lang == "en":
            personal = prompts("everyday.tsv","en")
            p_vectors = encode(model,personal.values())
            p_words = lexical(sources[src].values(),personal.values())
            output["context"]["everyday"] = compare_context(personal,p_vectors,matrix,keys,spans,p_words)
            # Exclude all 30 intents, even their alternate short wording.
            remaining = [k for k in short if k in spans and k not in personal]
            by_id = dict(zip(short,vectors,strict=True))
            by_id.update(zip(personal,p_vectors,strict=True))
            output["english"] = transfer(remaining,list(personal),by_id,matrix,spans)
        read_source(args.assets,src)
    return output


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("work","ram","assets","prior","output"):
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    result = run(args)
    with args.output.open("x") as stream:
        json.dump(result,stream,indent=1,allow_nan=False)
