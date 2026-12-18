# ARM64 and release validation

Status, 2026-10-27: the ARM64 native build, signed Brotli candidate and obfuscated non-debuggable host passed static checks. The main Quran app was updated on the owner's phone. The owner explicitly deferred the native phone test; neither ARM64 native execution nor a 16 KiB kernel has passed here. Kotlin remains the default.

- [ARM64 candidate](arm64_Release.md): measured pack size, native/R8 checks, reproducible component operations, corrected ELF assumptions and the remaining physical run.
- [Installed Quran app](product_Install.md): the exact committed source, debug/shrunk APK sizes, in-place phone update, signer/UID checks and limits of the launch evidence.
- [Static numeric evidence](arm64_Static_2026-10-27.json): artifact hashes, compiler inputs, ELF segments, signed-pack inventory, mapping audit and completed product-install receipt. Explicitly records the deferred native runtime.

The earlier x86-64 Brotli proof (Quran_Resources, `Project_Manag/Docs/Investigation/Compression/Codecs/brotli_Delivery.md`) owns actual HTTPS/import/offline observations on that emulator. Its timings and installed storage do not establish ARM64 performance. [Module pipeline](../module_Pipeline.md) owns the route toward product adoption; [search investigation](../../Search/milli_Prototype.md) owns relevance and engine comparisons.
