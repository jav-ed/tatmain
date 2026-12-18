"""Archive numeric evidence and print index memory deltas relative to each round's baseline."""

import argparse
import json
from pathlib import Path


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--run-dir", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    result = read(args.run_dir / "Measured/results.json")
    rounds = result["memory"]
    if sorted(rounds) != ["hybrid_1", "hybrid_2", "lexical_1", "lexical_2"]:
        raise ValueError(f"Expected two complete paired rounds, found {sorted(rounds)}")
    result["encoder"] = {}
    for mode, name in (("compact", "runtime_vectors"), ("fitted", "fitted")):
        model = read(args.run_dir / f"Checked/{name}.json")
        original = read(args.run_dir / f"{mode}.json")
        if (model["documents"], model["queries"]) != (original["documents"], original["queries"]):
            raise ValueError(f"The verified {mode} model does not reproduce the benchmark vectors")
        result["encoder"][mode] = {key: value for key, value in model.items() if key not in ("documents", "queries")}
    result["encoder"]["compact_runtime"] = read(args.run_dir / "Checked/runtime.json")
    result["exact_scan"] = read(args.run_dir / "exact.json")
    for label, stages in rounds.items():
        baseline = stages["baseline"]
        initial = baseline["warm_idle_mib"]["Pss"]
        print(label, f"baseline {initial:.2f} MiB")
        for records in ("24944", "49888"):
            stage = stages[records]
            for field in ("warm_idle_mib", "warm_idle_no_restart_mib", "build_peak_mib"):
                print(f"  {records:>5} {field:<24} {stage[field]['Pss'] - initial:+.2f} MiB")
            print(f"  {records:>5} allocated delta           {(stage['disk_allocated_bytes'] - baseline['disk_allocated_bytes']) / 2**20:+.2f} MiB")
    with args.output.open("x", encoding="utf-8") as stream:
        json.dump(result, stream, indent=2, allow_nan=False)
        stream.write("\n")


if __name__ == "__main__":
    main()
