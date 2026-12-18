"""Score frozen phone expansions with exact retrieval and original-first controls on Linux."""
import argparse
import hashlib
import importlib
import json
import re
import sys
from pathlib import Path

import numpy as np
from phone import PINS, NEGATIVE, TERMS, cases

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0,str(ROOT))
from compare import assess, SOURCES, read_source
from Direct.english import encoder, vectors
from judgments import load, fingerprints
from matrices import load_model, encode
from ranking import fuse, lexical, ranked


def read(path):
    return json.loads(path.read_bytes())


def metrics(ids, ranks, spans):
    return assess(ids,ranks,spans)


def compare(ids, spans, original, extra):
    result = {}
    for method, ranks in original.items():
        modes = {"original": ranks,"terms": extra[method],"both": fuse(ranks,extra[method])}
        base = set(metrics(ids,ranks,spans)["hit3_ids"])
        result[method] = {}
        for mode, ranking in modes.items():
            row = metrics(ids,ranking,spans)
            hits = set(row["hit3_ids"])
            row["gained"] = sorted(hits-base)
            row["lost"] = sorted(base-hits)
            result[method][mode] = row
    return result


def rankings(texts, prompts, model_inputs):
    words = lexical(texts,prompts)
    result = {"keyword":words}
    for model,(embed,matrix) in model_inputs.items():
        dense = ranked(embed(prompts) @ matrix.T)
        result[model] = dense
        result[model+"_bm25"] = fuse(words,dense)
    return result


def timings(samples):
    return {f"{field}_{p}": round(float(np.percentile([r[field] for r in samples],p)),2)
            for field in ("first_ms","total_ms","tokens") for p in (50,95)}


def checked_matrix(path, texts, embed):
    matrix = np.load(path,allow_pickle=False)
    if matrix.shape!=(6236,384) or not np.allclose(np.linalg.norm(matrix,axis=1),1.,atol=1e-5):
        raise ValueError(f"{path}: invalid matrix dimensions or norms")
    check = slice(0,len(texts),257)
    if not np.allclose(matrix[check],embed(texts[check]),atol=1e-5):
        raise ValueError(f"{path}: sampled embedding mismatch")
    return matrix


def validate_baseline(group, original, prior, english, ids):
    section = "everyday" if group=="long" else group
    metrics = prior["runs"][section]["metrics"]
    source = {"long":"en.sahih","en":"en.sahih","de":"de.aburida","ur":"ur.jalandhry"}[group]
    controls = {"keyword":metrics["keyword"], "bekko":metrics[source], "bekko_bm25":metrics["hybrid"]}
    if group in ("long","en"):
        ref = english["english"]["runs"]["intfloat"][section+".tsv" if group=="long" else "topics.tsv"]
        controls.update({"e5":ref["semantic"],"e5_bm25":ref["hybrid"]})
    for key,expected in controls.items():
        observed = original[key]["original"]
        if set(observed["hit3_ids"]) != set(expected["hit3_ids"]).intersection(ids):
            raise ValueError(f"{group}/{key}: baseline did not reproduce prior hits")
        if group=="long" and any(observed[k]!=expected[k] for k in ("top1","top10","complete_at10")):
            raise ValueError(f"{group}/{key}: historical top-one or top-ten control changed")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for key in ("work","assets","prior","output"):
        parser.add_argument(key,type=Path)
    args = parser.parse_args()
    work = args.work
    older = read(args.prior/"topic_Search_2026-12-13.json")
    english = read(args.prior/"direct_Retrieval_2026-12-13.json")
    if fingerprints(work)!=older["inputs"]:
        raise ValueError("Frozen search lists or judgments differ")
    torch = importlib.import_module("torch")
    torch.set_num_threads(3)
    bert = encoder(work,"intfloat",torch)
    bekko = load_model(work)
    inputs = cases()
    runs = {name:read(work/f"{name}.json") for name in PINS}
    result = {"inputs":older["inputs"],"phone":{},"scores":{}}
    for name,run in runs.items():
        if run["model_sha256"]!=PINS[name] or list(run["rows"])!=list(inputs):
            raise ValueError(f"{name}: wrong model or question order")
        if not all(TERMS.fullmatch(r["terms"]) for r in run["rows"].values()):
            raise ValueError(f"{name}: illegal terms")
        result["phone"][name] = {k:v for k,v in run.items() if k!="rows"}
        result["phone"][name]["bytes"] = (work/f"{name}.gguf").stat().st_size
        result["phone"][name]["first_request_ms"] = next(iter(run["rows"].values()))["total_ms"]
        result["phone"][name]["all_warm"] = timings(list(run["rows"].values())[1:])
    for group,src in zip(("long","en","de","ur"),(SOURCES[0],*SOURCES),strict=True):
        source = read_source(args.assets,src)
        texts = list(source.values())
        _,_,spans = load(work,list(source))
        keys = [k for k in inputs if k.startswith(group+"-")]
        ids = [k.split("-")[1] for k in keys]
        if set(ids)-spans.keys() != (set() if group=="long" else set(NEGATIVE)):
            raise ValueError(f"{group}: benchmark negative IDs changed")
        directory = Path((work/"bekkodir").read_text().strip())
        matrix = checked_matrix(directory/f"{src}.npy",texts,lambda values:encode(bekko,values))
        models = {"bekko":(lambda values:encode(bekko,values),matrix)}
        if src=="en.sahih":
            ram = Path((work/"ramdir").read_text().strip())
            e5 = checked_matrix(ram/"english.npy",texts,lambda values:vectors(bert,values,"passage: ",torch))
            models["e5"] = (lambda values:vectors(bert,values,"query: ",torch),e5)
        original = rankings(texts,[inputs[k] for k in keys],models)
        for name,run in runs.items():
            samples = [run["rows"][k] for k in keys]
            terms = [v["terms"] for v in samples]
            expanded = rankings(texts,terms,models)
            comparisons = compare(ids,spans,original,expanded)
            validate_baseline(group, comparisons, older, english, ids)
            result["scores"].setdefault(group,{})[name] = {
                "count":len(keys), "timings":timings(samples[1:] if group=="long" else samples),
                "without_arabic_script":sum(not re.search(r"[\u0600-\u06ff]",s) for s in terms),
                "at_word_limit":sum(len(re.findall(r"\w+",s))==6 for s in terms),
                "terms_sha256":hashlib.sha256(json.dumps(terms).encode()).hexdigest(),
                "metrics":comparisons,
            }
            print(group,name,[(k,[a["top3"] for a in v.values()]) for k,v in comparisons.items()],flush=True)
        read_source(args.assets,src)
    result["code"] = {p.name:hashlib.sha256(p.read_bytes()).hexdigest() for p in
                      sorted(Path(__file__).parent.iterdir()) if p.is_file() and p.suffix in (".cpp",".sh",".py")}
    with args.output.open("x") as stream:
        json.dump(result,stream,indent=1,allow_nan=False)
        stream.write("\n")


if __name__=="__main__":
    main()
