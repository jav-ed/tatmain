"""Calibrate the safety gate against one real valid library and two non-executed faulty header copies."""
import struct

from state import PRODUCT, OUT, write, sha
from elf import inspect


def verify():
    source = PRODUCT / "Native/debug/arm64-v8a/libandroidx.graphics.path.so"
    original = source.read_bytes(); digest = sha(source)
    good = inspect(source)
    if not good["load_aligned_16k"] or not good["relro_16k_safe"] or good["relro_end_aligned_16k"]:
        raise RuntimeError("The expected real isolated-RELRO fixture changed; inspect before changing the safety cases")
    header = struct.unpack_from("<16sHHIQQQIHHHHHH", original)
    programs = [(header[5] + index * header[9], struct.unpack_from("<IIQQQQQQ", original, header[5] + index * header[9])) for index in range(header[10])]
    relro = next(row for _, row in programs if row[0] == 0x6474E552)
    writable = next((at, row) for at, row in programs if row[0] == 1 and row[1] & 2 and row[3] <= relro[3] < row[3] + row[6])
    folder = OUT / "ElfCases"; folder.mkdir(exist_ok=True)
    damaged = bytearray(original)
    struct.pack_into("<Q", damaged, writable[0] + 40, ((relro[3] + relro[6] + 16383) // 16384 * 16384) - writable[1][3])
    bad_relro = folder / "writable-overlap.so"; bad_relro.write_bytes(damaged)
    overlap = inspect(bad_relro)
    if overlap["relro_16k_safe"]: raise RuntimeError("The audit accepted writable bytes covered by RELRO page rounding")
    damaged = bytearray(original)
    first = next(at for at, row in programs if row[0] == 1)
    struct.pack_into("<Q", damaged, first + 48, 4096)
    bad_load = folder / "four-k-load.so"; bad_load.write_bytes(damaged)
    unaligned = inspect(bad_load)
    if unaligned["load_aligned_16k"]: raise RuntimeError("The audit accepted a 4 KiB LOAD alignment")
    if sha(source) != digest: raise RuntimeError("Original dependency changed during copy-only safety checks")
    write(folder / "evidence.json", {"complete": True, "source_sha256": digest, "valid_isolated_relro": good,
                                    "writable_overlap_rejected": overlap, "four_k_load_rejected": unaligned,
                                    "copies_executed": False, "auditor_sha256": sha(__file__.replace("elf_cases.py", "elf.py"))})
    print("ELF safety gate passed the real valid dependency and rejected both header-only faulty copies; no binary executed", flush=True)
