"""Inspect ELF64 load/RELRO alignment without executing or modifying a library."""
import struct

from state import sha


def inspect(path):
    raw = path.read_bytes()
    if raw[:7] != b"\x7fELF\x02\x01\x01":
        raise RuntimeError(f"Expected little-endian ELF64: {path.name}")
    header = struct.unpack_from("<16sHHIQQQIHHHHHH", raw)
    if header[1] != 3 or header[9] != 56:
        raise RuntimeError(f"Expected a shared ELF with standard program headers: {path.name}")
    rows = []
    for index in range(header[10]):
        kind, flags, offset, address, _, size, memory, alignment = struct.unpack_from("<IIQQQQQQ", raw, header[5] + index * header[9])
        if kind in (1, 0x6474E552):
            rows.append({"kind": "LOAD" if kind == 1 else "GNU_RELRO", "flags": flags, "offset": offset,
                         "vaddr": address, "file_bytes": size, "memory_bytes": memory, "alignment": alignment})
    loads = [row for row in rows if row["kind"] == "LOAD"]
    relro = [row for row in rows if row["kind"] == "GNU_RELRO"]
    aligned = bool(loads) and all(row["alignment"] >= 16384 and row["offset"] % 16384 == row["vaddr"] % 16384 for row in loads)
    exact = all((row["vaddr"] + row["memory_bytes"]) % 16384 == 0 for row in relro)
    protected = True
    for region in relro:
        start, end = region["vaddr"], region["vaddr"] + region["memory_bytes"]
        page_start, page_end = start // 16384 * 16384, (end + 16383) // 16384 * 16384
        # An isolated RELRO LOAD can end mid-page: reject actual writable bytes covered by page rounding.
        for load in loads:
            if not load["flags"] & 2: continue
            left, right = load["vaddr"], load["vaddr"] + load["memory_bytes"]
            if max(left, page_start) < min(right, start) or max(left, end) < min(right, page_end):
                protected = False
    return {"name": path.name, "bytes": len(raw), "sha256": sha(path), "machine": header[2], "segments": rows,
            "load_aligned_16k": aligned, "relro_end_aligned_16k": exact, "relro_16k_safe": protected}


def require_arm64(path):
    row = inspect(path)
    if row["machine"] != 183 or not row["load_aligned_16k"] or not row["relro_16k_safe"]:
        raise RuntimeError(f"ARM64/16 KiB ELF gate failed for {path.name}: {row}")
    return row
