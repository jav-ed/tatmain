"""Combine complete numeric study outputs for Installations and check shared controls."""
import argparse
import hashlib
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0,str(HERE.parent))
from judgments import fingerprints


def read(path):
    return json.loads(path.read_bytes())


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("work",type=Path)
    parser.add_argument("prior",type=Path)
    parser.add_argument("output",type=Path)
    args = parser.parse_args()
    prior = read(args.prior)
    if fingerprints(args.work) != prior["inputs"]:
        raise ValueError("Frozen topic query IDs, wording or judgments no longer match")
    context = read(args.work/"context.json")
    english = read(args.work/"english.json")
    tune = read(args.work/"tune.json")
    for lang, source in {"en":"en.sahih","de":"de.aburida","ur":"ur.jalandhry","everyday":"en.sahih"}.items():
        for variant, name in (("direct",source),("hybrid","hybrid")):
            if context["context"][lang]["solo"][variant]!=prior["runs"][lang]["metrics"][name]:
                raise ValueError(f"{lang}/{name} baseline differs from previous report")
        if lang!="everyday" and context["arabic"][lang]["held_base"] != {
            k:v for k,v in prior["runs"]["ar"]["gates"][source]["raw"].items()
            if k not in ("positive_withheld","negative_with_hits")} | {"negative_with_hits":0}:
            raise ValueError(f"{lang}: changed Arabic test baseline")
    for lang,count in (("english",30),("arabic",44)):
        for phase in ("held_base","held_fit"):
            if tune["runs"][lang][phase]["positive"]!=count:
                raise ValueError(f"{lang} wrong held-out denominator")
    for name in ("intfloat","mustapha"):
        for file,count in (("topics.tsv",95),("everyday.tsv",30)):
            if english["runs"][name][file]["semantic"]["positive"]!=count:
                raise ValueError(f"Incorrect positive denominator for {name} on {file}")
    value = {"prior_sha256":hashlib.sha256(args.prior.read_bytes()).hexdigest(),
             "code":{p.name:hashlib.sha256(p.read_bytes()).hexdigest() for p in sorted(HERE.glob("*.py"))},
             "english":english, "bekko":context, "tuning":tune}
    with args.output.open("x") as stream:
        json.dump(value,stream,indent=1,allow_nan=False)
        stream.write("\n")


if __name__=="__main__":
    main()
