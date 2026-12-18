"""One disposable directory on the selected Android device. Transfer synthetic inputs only."""
import argparse
import json
import re
import subprocess
from pathlib import Path


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("work", type=Path)
    parser.add_argument("--device", required=True)
    parser.add_argument("--mode", required=True, choices=["edge", "encoder"])
    args = parser.parse_args()
    work = args.work
    edge = work / "Edge"

    def adb(*command):
        return subprocess.check_output(["adb", "-s", args.device, *command], text=True).strip()

    if adb("shell", "getprop ro.product.cpu.abi") != "arm64-v8a":
        raise RuntimeError("The study executable requires Android ARM64")
    phone = {k: adb("shell", "getprop", k) for k in ("ro.product.model", "ro.build.version.release", "ro.hardware")}
    path = adb("shell", "mktemp -d /data/local/tmp/tatmain-search-XXXXXXXX")
    if not re.fullmatch(r"/data/local/tmp/tatmain-search-[A-Za-z0-9]{8}", path):
        raise RuntimeError(f"Unexpected mktemp result: {path!r}")
    log = work / "cleanup.txt"

    def upload(local, target):
        adb("push", str(local), f"{path}/{target}")

    def execute(command):
        return json.loads(adb("shell", f"cd {path} && {command}"))

    results = {}
    try:
        with log.open("a") as stream:
            print("Created", path, file=stream)
        if args.mode == "encoder":
            upload(work / "inference", "inference")
            upload(work / "jni/arm64-v8a/libonnxruntime.so", "libonnxruntime.so")
            adb("shell", "chmod", "700", f"{path}/inference")
            files = json.loads((work / "inputs.json").read_bytes())
            for name in ("compact", "bekko"):
                upload(files[name][0], name + ".onnx")
                upload(work / "Help" / (name + ".bin"), name + ".bin")
            for name in ("compact", "bekko", "bekko", "compact"):
                result = execute(f"LD_LIBRARY_PATH=. ./inference {name}.onnx {name}.bin")
                results.setdefault(name, []).append(result)
                print(name, result, flush=True)
        else:
            for file in ("android-edge", "queries.f32", "rows.f32"):
                upload(edge / file, file)
            adb("shell", "chmod", "700", f"{path}/android-edge")
            for n in (6236,24944,49888):
                upload(edge / f"graph-{n}", f"graph-{n}")
                results[str(n)] = execute(f"./android-edge query {n}")
                print(results[str(n)], flush=True)
        with (work / f"android-{args.mode}.json").open("x") as stream:
            json.dump({"phone": phone, "results": results}, stream, indent=2, allow_nan=False)
    finally:
        adb("shell", f"rm -rf {path} && test ! -e {path}")
        with log.open("a") as stream:
            print("Removed", path, file=stream)


if __name__ == "__main__":
    main()
