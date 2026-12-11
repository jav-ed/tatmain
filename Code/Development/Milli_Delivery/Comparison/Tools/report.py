"""Summarize complete numeric runs; keep format/implementation, peak sampling and APK baselines explicit."""
import math
import statistics

from common import OUT, REPO, read, write, sha


def stats(values):
    ordered = sorted(values)
    if not ordered: raise RuntimeError("Cannot summarize an empty decoder result")
    return {"n": len(ordered), "median": statistics.median(ordered), "p95": ordered[math.ceil(len(ordered) * .95) - 1],
            "min": ordered[0], "max": ordered[-1]}


def report():
    evidence = read(OUT / "profile.json")
    if not evidence.get("complete") or not evidence.get("packages_removed") or evidence.get("cleanup_errors"):
        raise RuntimeError("Refusing to publish incomplete decoder or cleanup evidence")
    summary = {}
    for codec in ("xz", "brotli", "zstd"):
        timings = [row for row in evidence["timings"] if row["codec"] == codec]
        memories = [row["memory"] for row in evidence["memory"] if row["codec"] == codec]
        if len(timings) != 6 or len(memories) != 3:
            raise RuntimeError("Expected three fresh-process rounds per path and three memory processes per codec")
        summary[codec] = {"download_bytes": sum(row["encoded_bytes"] for row in evidence["build"]["payloads"] if row["codec"] == codec),
                          "paths": {}, "memory": {}}
        for mode in ("discard", "write"):
            selected = [row for row in timings if row["mode"] == mode]
            summary[codec]["paths"][mode] = {"cold_ms": stats([row["cold"]["ms"] for row in selected]),
                                              "warm_ms": stats([item["ms"] for row in selected for item in row["warm"]]),
                                              "warm_cpu_ms": stats([item["cpu_ms"] for row in selected for item in row["warm"]])}
        memory = summary[codec]["memory"]
        memory["observed_peak_rss_kib"] = stats([row["peak_observed_rss_kib"] for row in memories])
        memory["observed_rss_growth_kib"] = stats([max(0, row["peak_observed_rss_kib"] - row["before"]["rss_kib"]) for row in memories])
        memory["observed_java_growth_bytes"] = stats([max(0, row["peak_observed_java_used_bytes"] - row["before"]["java_used_bytes"]) for row in memories])
        memory["observed_native_growth_bytes"] = stats([max(0, row["peak_observed_native_allocated_bytes"] - row["before"]["native_allocated_bytes"]) for row in memories])
        memory["hwm_after_kib"] = stats([row["after"]["hwm_kib"] for row in memories])
        summary[codec]["apk"] = {}
        for shrink in ("d8", "r8"):
            baseline = evidence["build"]["variants"]["baseline"][shrink]["x86_64"]["bytes"]
            summary[codec]["apk"][shrink] = {abi: {"bytes": row["bytes"], "delta_bytes": row["bytes"] - baseline}
                                            for abi, row in evidence["build"]["variants"][codec][shrink].items()}
    destination = REPO / "Project_Manag/Docs/Investigation/Rust_Delivery/Codecs/android_Codecs_2026-10-27.json"
    write(destination, {"schema": 1, "summary": summary, "evidence": evidence, "report_source_sha256": sha(__file__)})
    write(OUT / "summary.json", summary)
    for codec, row in summary.items():
        print(codec, {"payload": row["download_bytes"], "cold_write_ms": row["paths"]["write"]["cold_ms"]["median"],
                      "warm_write_ms": row["paths"]["write"]["warm_ms"]["median"],
                      "rss_growth_kib": row["memory"]["observed_rss_growth_kib"]["median"],
                      "r8_apk_delta_x86_64": row["apk"]["r8"]["x86_64"]["delta_bytes"]})
    return summary
