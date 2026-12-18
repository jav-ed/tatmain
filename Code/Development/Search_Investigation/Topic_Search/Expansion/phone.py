"""Generate one short keyword list for each authored prompt. No source text enters the model."""
import argparse
import hashlib
import json
import re
import subprocess
import sys
from pathlib import Path

sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from judgments import prompts

PINS = {
    "qmd": "484679b8e7cf4c4bbb98a5289d8b2f5ab6c55562d37f043e8be6d7a8387988fc",
    "gemma": "57bbce8f2095939bde118bafbb65279c6e36ee8bcb09ee258f7f5d6a7b8e7f39",
}
NEGATIVE = ("112","151","251","255","323","344")
WORD = r"[a-zA-ZäöüÄÖÜß\u0621-\u063a\u0641-\u065f\u0671-\u06d3]{1,24}"
TERMS = re.compile(rf" ?{WORD}(?:(?:, ?| ){WORD}){{0,5}}")


def cases():
    everyday = prompts("everyday.tsv","en")
    queries = {f"long-{k}":text for k,text in everyday.items()}
    for lang in ("en","de","ur"):
        short = prompts("topics.tsv",lang)
        for k in (*everyday,*NEGATIVE):
            queries[f"{lang}-{k}"] = short[k]
    if len(queries)!=138:
        raise ValueError(f"Expected 30 everyday and 108 short prompts, got {len(queries)}")
    return queries


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("work",type=Path)
    parser.add_argument("device")
    parser.add_argument("name",choices=PINS)
    args = parser.parse_args()
    work, name = args.work,args.name
    model = work / f"{name}.gguf"
    with model.open("rb") as stream:
        if hashlib.file_digest(stream,"sha256").hexdigest()!=PINS[name]:
            raise ValueError(f"{name}: study fingerprint mismatch")
    prompts_file = work / f"{name}.tsv"
    queries = cases()
    with prompts_file.open("x") as stream:
        for key,text in queries.items():
            stream.write(f"{key}\t{text}\n")

    command = ["adb","-s",args.device]
    def shell(cmd):
        return subprocess.check_output([*command,"shell",cmd],text=True).strip()

    phone = {key:shell(f"getprop {key}") for key in ("ro.product.cpu.abi","ro.product.model","ro.build.version.release")}
    if phone["ro.product.cpu.abi"]!="arm64-v8a" or "asimddp" not in shell("grep -m1 Features /proc/cpuinfo"):
        raise ValueError("This executable needs ARM64 with dot product support")
    path = shell("mktemp -d /data/local/tmp/tatmain-expand-XXXXXXXX")
    if not re.fullmatch(r"/data/local/tmp/tatmain-expand-[a-zA-Z0-9]{8}",path):
        raise RuntimeError(f"Invalid device path {path!r}")
    log = work/"phone.log"
    rows = {}
    try:
        with log.open("a") as out:
            print("Created",path,file=out)
        for src in (work/"terms",model,prompts_file):
            subprocess.run([*command,"push",str(src),path+"/"],check=True)
        if shell(f"cd {path} && sha256sum {model.name}").split()[0]!=PINS[name]:
            raise ValueError("Device model hash differs from host")
        cmd = f"cd {path} && chmod 700 terms && ./terms {model.name} {name} {prompts_file.name} 2>log"
        proc = subprocess.Popen([*command,"shell",cmd],stdout=subprocess.PIPE,text=True)
        if proc.stdout is None:
            raise RuntimeError("Missing stdout pipe")
        load_ms, peak = None,None
        for line in proc.stdout:
            key,*fields = line.rstrip("\n").split("\t")
            if key=="load_ms":
                load_ms = float(fields[0])
            elif key=="peak_kib":
                peak = int(fields[0])
            else:
                first,total,count,terms = fields
                if key not in queries or key in rows or not TERMS.fullmatch(terms):
                    raise ValueError(f"{name}: unexpected key or invalid term list at {key}")
                rows[key] = {"first_ms":float(first),"total_ms":float(total),"tokens":int(count),"terms":terms.strip()}
                if len(rows) in (1,10,30,66,102,138):
                    print(name,len(rows),"queries, last ms",total,flush=True)
        if proc.wait()!=0 or set(queries)!=set(rows) or not peak or not load_ms:
            raise RuntimeError(f"{name}: incomplete phone run, {len(rows)} prompts: "+shell(f"tail -6 {path}/log"))
        report = {"phone":phone,"model_sha256":PINS[name],"load_ms":load_ms,"peak_kib":peak,"rows":rows}
        with (work/f"{name}.json").open("x") as out:
            json.dump(report,out,ensure_ascii=False,indent=1,allow_nan=False)
    finally:
        shell(f"rm -rf {path} && test ! -e {path}")
        with log.open("a") as out:
            print("Removed",path,file=out)


if __name__ == "__main__":
    main()
