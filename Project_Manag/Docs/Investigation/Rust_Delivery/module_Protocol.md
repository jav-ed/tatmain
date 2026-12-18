# Local native pack protocol

Implemented only in the separate [Milli_Delivery probe](../../../../Code/Development/Milli_Delivery/). This format is intentionally narrow, not a production updater or arbitrary crate API. Protocol and code inspected 2026-10-27; [device proof](native_Pack_Proof.md) owns observed outcomes.

## Download and authentication

The base APK contains the optimized Kotlin comparison engine, the fixed `JniBridge`/`ImportBridge` declarations, a development public key, expected result digests and exact verified original files. It contains no engine `.so`, C++ runtime or derived JSONL pack. Private development keys live only under ignored Scratch with restricted permissions.

An opt-in install request fetches bounded raw `manifest.json` bytes and its detached DER ECDSA signature. Android JCA verifies `SHA256withECDSA` using the pinned P-256 public key before parsing the manifest or following payload names. The signed manifest binds protocol/version 1, x86_64, minimum API, engine revision, corpus SHA-256 and each payload's name, size and SHA-256. Runtime checks enforce the fixed protocol/version/ABI/API/corpus/file allowlist; the engine revision is recorded provenance, not a runtime-reported compatibility handshake.

The fixed ordered files are `libc++_shared.so`, `libtatmain_milli_delivery.so` and `documents.jsonl`. Metadata is bounded, each payload is capped and copied with a 64 KiB buffer to internal private storage. Exact byte length and SHA-256 must match before files become read-only. The pack folder is published by a same-parent rename only after every payload passes verification. No archive extraction, executable filename supplied by a reader, arbitrary URL, shared Download directory or shell subprocess is involved.

The original raw run uses **loopback HTTP**, rejects redirects and requires a declared bounded length. A Python server bound to `127.0.0.1` and an ADB reverse tunnel exercise actual streaming HTTP reads/writes. That run alone is not deployed TLS, GitHub download or internet reliability evidence. The compressed follow-up below adds the existing trusted HTTPS preview.

The historical runtime proof above is x86-64. For the [ARM64/release candidate](Validation/arm64_Release.md), immutable base `host.json` selects the one expected ABI and whether the separate loopback test is permitted. Signed metadata must match that ABI; this does not add arbitrary ABI/codec negotiation. The ARM64 HTTPS-only host compiles with loopback disabled, but physical execution remains deferred.

## Compressed protocol 2

Verified on the installed API 34 host on 2026-10-27; observed numbers and reproduction live in the compressed HTTPS proof (Quran_Resources, `Project_Manag/Docs/Investigation/Compression/compressed_Pack_Proof.md`). Protocol 1 remains explicitly supported for historical raw reproduction. Protocol 2, module version 1, keeps the same decoded-file allowlist and corpus identity. Each signed file entry adds a `download` descriptor containing its fixed transport filename, `encoding`, exact byte length and SHA-256. The current host accepts only XZ for protocol 2; other measured codecs are not silently accepted or substituted.

The consumer authenticates metadata before following descriptors, downloads a bounded encoded file, verifies its exact compressed length/hash, then decodes with a 64 KiB copy buffer. XZ for Java's memory-limit argument is in **KiB**: `65536` bounds its decoder allocation estimate at 64 MiB, not the complete process's RSS. Output is capped at the signed decoded length, must end at that exact length, and must pass the decoded SHA-256 before being made read-only. Encoded temporary files are deleted; the complete verified payload directory is then renamed into place. Index readiness remains a separate successful-import marker.

The decoder is already in the base APK, pinned to `org.tukaani:xz:1.12` with its Maven artifact SHA-256. Java 9 multi-release classes are excluded for the Java 8 Android baseline. Decoder code cannot bootstrap by trusting itself from an unverified optional native download. A corrupt encoded payload and an overlong decoded output were both rejected before native loading in this protocol's installed proof.

HTTPS is restricted to `tatmain.javedab.com`, normal port 443, and the existing exact immutable-object route; loopback HTTP remains a separate explicit exception. Userinfo, queries, fragments and redirects are rejected. The client uses normal Android TLS, requests `Accept-Encoding: identity`, requires bounded declared lengths and rejects unexpected HTTP content coding. It contains no custom certificate bypass or GitHub/mirror policy.

The preview credential is runtime-only private debug-app data supplied through stdin; it is absent from APK, URL and logged arguments and is removed before offline proof. This is not a product authentication design. Caddy serves the explicitly compressed files as opaque objects and needs no XZ plugin. The [pipeline](module_Pipeline.md) owns staging, inventory-bound cleanup and the separation from the live asset catalogue.

## Fixed-codec Brotli protocol 3

The selected Brotli follow-up (Quran_Resources, `Project_Manag/Docs/Investigation/Compression/Codecs/brotli_Delivery.md`) owns current installed-proof status and reproduction. Protocol 3 preserves version 1, decoded identities, signature verification and private publication, using fixed `brotli` descriptors and `.br` filenames. Its exact payloads come from the verified shared Rust producer and are independently decoded/hashed before signing. The existing decoded-file, import, readiness and selection contracts apply.

Each base build contains exactly one `PackDecoder` adapter. The XZ build accepts protocols 1/2; the Brotli build accepts 1/3. A signed incompatible protocol, encoding or transport name fails before payload decoding/loading. Adding protocol 3 does not make an older XZ base host understand Brotli, bundle multiple decoders or change the product's Kotlin default.

The Brotli adapter uses the pinned comparison's unchanged v1.2.0 Java JAR, with standard-window decoding and no large-window extension. The producer selects window 22; the signed output bound and SHA-256 are enforced independently. R8 keeps the dictionary classes located through computed reflection and the JNI declarations. Global name obfuscation is disabled in the installed x86 debug proof; the ARM64 follow-up enables it with narrow keeps and audits the mapping, without claiming a runtime pass. Compiler/JAR/keep-rule provenance belongs to each follow-up.

## Availability and selection

Payload publication does not mean the search index is ready. After verification, the app loads the C++ dependency and then the Rust library by absolute path. Rust builds an on-device index from disposable derived inputs. Only a completed import writes the index-ready marker bound to the corpus digest. Kotlin remains selected after installation.

Explicit native selection rechecks the signature and file hashes, requires the ready marker, loads the native dependencies, then persists the selection. An explicit native request with absent/corrupt/incompatible state errors. It never supplies a Kotlin answer after a native failure. Explicitly selecting Kotlin is a separate operation. Default Kotlin does not need any native files.

The wrapper registers the unchanged core JNI functions through `JNI_OnLoad`/`RegisterNatives`, and adds only the import entry point. It reuses the old registry, projection and diagnostic checks rather than changing the previously measured engine. Native handles close after each query proof. Native removal is tested from a fresh process with no mapped engine library, after explicitly selecting Kotlin; deletion does not claim hot unloading.

Original translation files are copied byte-for-byte and read with the existing checksum/UTF-8/production parser contract. The pack carries derived search keys and identity metadata. Search resolves the original text and attribution in Kotlin. Logs and the evidence archive contain numeric IDs, digests and ranges/results, never source text or query strings.

## Before production

The prototype uses an ephemeral test key and one allowed module/version. The installed x86 host is debuggable; the prepared ARM64 host is non-debuggable/obfuscated but retains test instrumentation and an ADB-shell-only input provider. That provider is never included in the Quran app. Its planned stdin credential and private in-process storage checks replace `run-as` for the release-like host and still need physical proof. Neither variant implements TUF, key rotation/revocation, accepted-version storage, update/rollback, metadata expiry/freeze resistance or a trustworthy time policy. A valid old signature alone is not a complete update-security model.

It also leaves resumable/cancellable downloads, low-space handling, concurrent installs/searches, interrupted import recovery, crash-safe receipts/directory durability, cleanup of failed imports, per-source index changes, full protocol capability checks, runtime release/R8 preservation, background scheduling and user consent/progress UI to later work. Static ARM64/R8 checks are recorded separately from that pending execution. Failed imports leave verified payloads with no ready marker; manual cleanup is required in this proof. Native code executes within the app's privilege boundary, so signature verification is not a sandbox.

The standalone base is a fixed-version module host. Unfamiliar crate APIs cannot be added merely by changing a server catalog; new capabilities may need a reviewed base-app adapter and permissions, plus a base release. Sensors, playback sessions and other platform behavior still need Android/iOS integration.
