# Rust delivery under our control

The owner prefers a delivery path we control in source, without depending on Play Feature Delivery (2026-10-27). Own hosting is the primary option; GitHub can be a mirror. Kotlin remains the application's default search while we investigate optional milli. This investigation does not approve a general crate installer or a change to the production app.

- [Options and control](options_And_Control.md): native packs, APKs, data, source, Wasm and update-verification tools; dated primary sources and the verdict for each.
- [Module pipeline](module_Pipeline.md): project-owned build, strip, compress, authenticate, stage and device-proof contract; how the CI/CD and compressor skills fit, the proposed execution tree and the boundary before production activation.
- Compression and Caddy (Quran_Resources, `Project_Manag/Docs/Investigation/Compression/compression_And_Caddy.md`): measured gzip/Zstandard/Brotli/XZ sizes, the shared Rust producer extension, actual g12 Caddy modules and the distinction between pack files and HTTP compression.
- Android codec comparison (Quran_Resources, `Project_Manag/Docs/Investigation/Compression/Codecs/linker_Codecs.md`): decoder speed, memory and baseline-relative APK cost for Brotli, Zstandard and XZ before choosing the production compression path.
- [ARM64 and release validation](Validation/linker_Validation.md): signed ARM64 pack, obfuscated non-debuggable host and main app phone installation; static checks passed, native phone test explicitly deferred by the owner.
- [Native pack protocol](module_Protocol.md): the isolated probe's authenticated format, private storage and explicit selection boundary, plus what a production updater still needs.
- [Installed-app proof](native_Pack_Proof.md): reproduction, numeric evidence, platform limits and wrong turns. This owns delivery measurements; the [search experiment](../Search/milli_Prototype.md) owns engine performance and matching quality.
- Compressed HTTPS proof (Quran_Resources, `Project_Manag/Docs/Investigation/Compression/compressed_Pack_Proof.md`): actual Caddy download of the stripped XZ pack, installed private loading/import, offline restart, rejection checks and inventory-owned cleanup; keeps the earlier raw proof intact.

Verdict: keep the source-owned native-pack experiment for direct Android distribution. Select a production updater only after device, lifecycle and distribution evidence supports it, inshallah. Bundled native code with optional data remains the simpler cross-platform alternative.
