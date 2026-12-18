# Native-module delivery pipeline

Status, 2026-10-27: project design and acceptance contract. The isolated milli producer and its compressed Android/HTTPS proof passed; observed evidence (Quran_Resources, `Project_Manag/Docs/Investigation/Compression/compressed_Pack_Proof.md`) is separate from the proposed CI integration. No production module catalogue, Woodpecker trigger or automatic deployment is enabled by this document. Kotlin remains the default search.

The Android decoder comparison (Quran_Resources, `Project_Manag/Docs/Investigation/Compression/Codecs/android_Comparison.md`) subsequently selected Brotli provisionally for the producer. The shared-producer R8/HTTPS follow-up (Quran_Resources, `Project_Manag/Docs/Investigation/Compression/Codecs/brotli_Delivery.md`) now proves its separate protocol-3 host, private import and new-process offline search. The historical protocol-2 host remains XZ-only. Product adoption needs a compatible base release/catalogue binding; format selection is not a search-engine replacement or automatic client migration.

The [ARM64/release follow-up](Validation/linker_Validation.md) built and statically checked an ARM64 pack plus an obfuscated, non-debuggable test host on 2026-10-27. It also installed the separate shrunk Quran app. The owner deferred physical native execution; no ARM64 runtime or 16 KiB-kernel pass is claimed.

The owner asked for source-controlled delivery through our hosting, with documentation carrying the design before a reusable installer is built. This page owns that workflow. The [protocol](module_Protocol.md) owns the app's verification/loading contract; compression and Caddy (Quran_Resources, `Project_Manag/Docs/Investigation/Compression/compression_And_Caddy.md`) owns codec evidence and transport choices. Engine relevance and speed belong to the separate search investigation.

## Reuse and ownership

| Owner | Responsibility |
| --- | --- |
| This app repository | Crate/ABI adapter, pinned build inputs, module compatibility, pack producer, Android consumer and component evidence. |
| Existing `ci-cd` skill | Local-backend Woodpecker entry points, absolute checkout paths, explicit toolchains, staged deployment and rollback principles. |
| Existing `web-comp-tools` skill and shared Rust Compressor | Compression-tool operation and maintenance. The verified `--include-extension` / `--report` extension now handles explicit native/data inputs while preserving website defaults; see the shared-producer record before adoption. |
| Quran_Resources | Immutable object storage and approved asset publication/service contracts. The module experiment must not replace its asset catalogue. |
| Web_Runtime | Caddy, TLS, DNS, preview access and route configuration. A pack producer does not reconfigure the web server. |
| `app-skills/Rust_Integration` | Short operational routes to these project records and runners. Measurements and project protocol details live here once. |

Reuse the existing skills for now. A new general Rust-module skill is premature while one debug host, one engine and one Android ABI are the only installed proof. Extract a portable skill when a second consumer demonstrates a stable shared build/install workflow. It should teach that common workflow and route project policy through the project's docs, rather than copy this investigation into every skill. The vault remains the source of shared skills; do not add app-specific paths or rules to its CI/CD or compressor guides.

The CI/CD Rust-binary recipe installs a server executable. An Android pack is a different output: shared libraries plus dependencies and optional derived data, consumed by a compatible app. Reuse its explicit environment and atomic publication patterns; do not copy its executable-install step or the Astro website pipeline wholesale.

## Ordered stages and their outputs

Each stage consumes the previous stage's recorded hashes. A changed input invalidates dependent outputs. A failure stops the pipeline with the stage, artifact and reason; it does not substitute another codec, ABI or search engine.

| Stage | Required work | Durable evidence / boundary |
| --- | --- | --- |
| 1. Inputs | Verify the original asset identities, derived-corpus digest, engine revision, wrapper sources, Cargo lock and expected query fingerprints. Record the selected ABI and base protocol. | Provenance inventory; no Quran text or query strings in logs. Originals stay byte-for-byte unchanged. |
| 2. Build | Cross-build with explicit Rust, Android target/API, NDK, linker, Java/SDK and dependency pins. Keep build jobs/memory bounded and respect the project's build/device lock. | Library digest, tool versions, dependency provenance. A Linux/server Meilisearch binary is not an Android artifact. |
| 3. Strip | Strip copies with the selected NDK's LLVM tools. Keep originals available for diagnostics. Check ELF machine/ABI, SONAME, needed libraries and exported JNI contract before/after. | Stripped hashes and byte counts. Runtime loading/search remains necessary; an ELF comparison alone is insufficient. |
| 4. Compress | Produce explicitly selected codec variants from those copies. Decode every output and verify exact decoded length and SHA-256. Record levels, windows, tool versions, time and bytes per payload. | Compression report. No compressing an already compressed output or silently skipping native files. |
| 5. Authenticate | Bind compressed and decoded names, lengths and hashes in signed metadata, along with module/engine, ABI/API, protocol and corpus identity. Verify with the base host's trusted key before any publication. | Signed candidate. Development test keys are not production release keys. Production expiry, accepted-version state, rotation/revocation and rollback/freeze resistance remain required. |
| 6. Stage | Copy the exact inventory to a new private/non-routable staging location. Verify remote bytes and permissions, then publish that immutable candidate by same-filesystem rename. | Candidate receipt. Never rsync into an active object/release, overwrite an existing identity, upload a private key or change a live catalogue here. |
| 7. Prove | Check normal TLS and access controls, fetch the exact compressed bytes, then exercise signature/hash/size rejection and install on the target Android host. Restart without connectivity and compare native query fingerprints. | Numeric/digest report with device/API/ABI, APK bytes, download/decode/import time and storage. Kotlin stays default after install. |
| 8. Announce | For a production system, atomically publish authenticated selection metadata only after target checks pass. Preserve the previous compatible release; retention follows successful activation. | Production activation is a later implementation. A preview object test never announces a product update. |

Downloaded native code runs with the app's privileges. Codec checks, TLS and a signature do not make arbitrary crate code safe or compatible. The base app must already contain its verifier, decoder and reviewed host interface before the first optional module can use them. New Android permissions or host capabilities can require a base-app release.

## Project layout

Current engine-specific experiment:

```text
Code/Development/Milli_Delivery/
├── run.py                 # local component operations
├── Native/                # milli JNI/import adapter
├── Android/               # separate module-host instrumentation APK
├── Validation/            # ARM64/release-like host, product install and static evidence
└── Tools/                 # artifact, pack, codec and device steps
    └── Edge/              # isolated preview-object lifecycle
```

Suggested execution layout when integrating the proven path with CI:

```text
.woodpecker.yml                     # absolute CI_REPO_PATH and ordered step calls
Code/
├── CI_CD/
│   ├── Config/native_Modules.env    # reviewed non-secret paths and target contract
│   ├── Lib/runtime.sh              # explicit environment and locking
│   └── Steps/Native_Modules/       # inputs → build → pack → verify → stage → prove
├── Just/native_Modules.just        # local aliases, no hidden deployment logic
└── Development/Milli_Delivery/     # engine-specific producer and component proof
```

This is a proposed tree, not files claimed to exist. The Brotli shared-producer and protocol-3 R8/HTTPS component path work. Add the CI adapter with the production base-host/publication contract. Keep one implementation of each step and call it from both local and CI entry points. Do not migrate the experimental Android loader into production merely to make this tree look complete.

With the existing Woodpecker local backend, `skip_clone` does not select this checkout as the working directory. Invoke each step through `$CI_REPO_PATH/Code/CI_CD/Steps/Native_Modules/...`; validate and enter that checkout explicitly. Do not repurpose `HOME`, `CODEX_HOME` or Woodpecker's own workspace variables. Declare the pinned Rust environment instead of relying on the runner's default toolchain. Build/measure actions require no deployment credentials; load a narrowly scoped secret only for the step that needs it.

## Existing HTTPS preview as the first delivery target

The approved preview is `https://tatmain.javedab.com`, using Quran_Resources's object store and Web_Runtime's existing password gate. The [hosting setup](../../Setup/asset_Hosting.md) routes to those owners. Temporary module folders use the existing `/objects/<64-hex-id>/<safe-filename>` route. That route excludes `+`, so the network name `libcxx_shared.so.xz` is distinct from the fixed installed name `libc++_shared.so`; both are authenticated by the manifest.

The preview proof has a narrower lifecycle than production release activation:

1. Snapshot the active service's health/release/publication identity.
2. Stage only the allowlisted compressed payloads and signed metadata under an owned temporary identity; keep an inventory receipt for cleanup.
3. Verify anonymous/wrong credentials are refused and valid credentials return the expected bytes over normal certificate verification. Request `Accept-Encoding: identity` and reject unexpected HTTP `Content-Encoding`.
4. Supply the preview credential only at runtime to the isolated probe; never in source, APK, URL, logged command arguments or reports. Remove it before the offline phase.
5. Install and select explicitly, then force a new process with no network and verify the same 26 native result fingerprints. Record decompression separately from index construction.
6. Remove only the inventory-owned test objects, uninstall the probe and stop only its owned AVD. Verify the original service identity is unchanged. Failure cleanup must leave an actionable receipt rather than hide a leak.

No Caddy plugin, reload, new listener, production catalogue mutation or release swap is needed for that proof. Downloading compiled `.so` payloads is the experiment; compiling source on a phone is a separate, deferred toolchain project.

## Gates before general use

Physical ARM64 native execution/current Android behavior; runtime JNI/dictionary preservation under R8; execution on a 16 KiB kernel; cold/warm decode time and peak memory; storage headroom and interrupted-install recovery; concurrent readers and installs; cancellation/resume; authenticated update/version policy; distribution-channel constraints; and relevance/performance against the optimized Kotlin baseline remain independent gates. ARM64 compilation, static ELF/APK alignment and obfuscated class/mapping checks passed in the linked validation. Keep build/static and runtime statuses separate. The next implementation follows the smallest failed or unproven gate inshallah.
