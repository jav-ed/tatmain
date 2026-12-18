"""Combine complete research runs without copying machine paths, inputs or temporary indexes."""
import argparse
import hashlib
import json
from pathlib import Path


def read(path):
    return json.loads(path.read_bytes())


def totals(rows):
    if len(rows) != 6:
        raise ValueError(f"Expected six language directions, got {len(rows)}")
    fields = next(iter(rows.values())).keys()
    return {field: sum(row[field] for row in rows.values()) for field in fields}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("work", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    work = args.work
    names = ("compact", "bekko", "original")
    sizes = ("6236", "24944", "49888")
    help_runs = {name: read(work / "Help" / f"{name}.json") for name in names}
    if len({item["fixture"] for item in help_runs.values()}) != 1:
        raise ValueError("Help runs used different fixtures")
    scaled = read(work / "compact_scale.json")
    if scaled["encoder"] != help_runs["compact"]["sha256"][0]:
        raise ValueError("Unexpected encoder for synthetic scale comparison")
    linux = {size: read(work / "Edge" / f"linux-{size}.json") for size in sizes}
    phone = read(work / "android-edge.json")
    inference = read(work / "android-encoder.json")
    if phone["phone"] != inference["phone"]:
        raise ValueError("Inconsistent device identity across the two Android probes")
    for size, data in linux.items():
        other = phone["results"][size]
        if data["graph_bytes"] != other["graph_bytes"] or data["rows"] != other["rows"]:
            raise ValueError(f"Host and Android graph inputs differ at {size} rows")
        for a, b in zip(data["runs"], other["runs"], strict=True):
            if a["ef"] != b["ef"]:
                raise ValueError(f"Wrong order comparing graph beams at {size}")
        print(size, [(b["ef"], b["median_ms"], b.get("matched10")) for b in other["runs"]])
    alignment = read(work / "alignment.json")
    if alignment["sample"] != 500 or alignment["eligible"] != 6236:
        raise ValueError("Report requires all references and 500 query references per direction")
    for key, rows in alignment["rankings"].items():
        print(key, totals(rows))
    for name in names:
        for ef in ("0", "64", "128", "256"):
            print(name, ef, totals({k: v[ef] for k, v in alignment["graphs"][name].items()}))
    source = Path(__file__).parent
    scripts = {f.name: hashlib.sha256(f.read_bytes()).hexdigest() for f in sorted(source.iterdir())
               if f.suffix in {".py", ".cpp", ".sh"}}
    value = {"help": help_runs, "android_inference": inference, "scale": scaled,
             "linux_edge": linux, "android_edge": phone, "alignment": alignment, "scripts_sha256": scripts}
    with args.output.open("x") as stream:
        json.dump(value, stream, indent=2, allow_nan=False)
        stream.write("\n")


if __name__ == "__main__":
    main()
