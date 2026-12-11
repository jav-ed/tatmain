# JNI boundary detail

Developer background for changing the native handle lifecycle, error mapping, compact result layout or Unicode projection. For normal builds and comparisons, use [Rust integration](../linker_Rust_Integration.md); for a new dependency, use [adding another crate](../adding_Crates.md). The owner [retained handwritten JNI](../../../Decisions/rust_Interop.md) on 2026-10-29. This page records the isolated prototype's working Linux and Android ART JNI boundary on 2026-10-27. The separate [delivery proof](../../../Investigation/Rust_Delivery/native_Pack_Proof.md) also establishes loading in an installed debug APK; [ARM64/release validation](../../../Investigation/Rust_Delivery/Validation/linker_Validation.md) owns the later static checks and deferred physical runtime.

## Interface and ownership

The Kotlin `JniBridge` class has native open, query and close calls. Its library is a Rust `cdylib`; `System.load` receives an explicit absolute path in the standalone harness. The production app does not load it. JNI is an app-level native call boundary; AOSP's Rust OS-component build documentation describes a different build context, not a prerequisite to using Rust in an ordinary app.

Engine handles are monotonically allocated registry IDs, never unchecked native pointers supplied by Java. A mutex guards query/close access, so a closed or unknown handle fails and a racing close cannot free an in-use index. Calls return a Java exception on errors or Rust unwinds; no failed native query switches to the Kotlin engine. The prototype redacts upstream errors and panic details because those could quote source keys or user queries. A shipping adapter needs a stable set of descriptive error codes and cancellation mapping; those are not established by the current synchronous probe.

`JNIEnv` belongs to its calling thread. Do not retain it for a Rust worker or callback; callback designs need JavaVM attachment and explicit reference lifetimes. The current synchronous probe has no Rust-to-Kotlin callbacks. Android's [JNI tips](https://developer.android.com/ndk/guides/jni-tips) recommends minimizing marshalling and crossings; passing one query or a buffer is different from calling once per character, sample or sensor arithmetic step. Rechecked 2026-10-27.

## Keep conversion proportional to the hit limit

The timed call takes a query string and returns one primitive `LongArray`: total, native elapsed nanoseconds, target-membership diagnostic, hit count, then bounded document IDs and their UTF-16 match ranges. It avoids constructing a JSON tree for every UI query. The target-membership field is a benchmark diagnostic, not a product requirement.

A separate untimed diagnostic call returns source/key digests and ranges. The harness verifies these against the production parser/folding/projection, and checks that the compact result has the same complete fingerprint for each case. It does not skip identity verification to improve a timed sample. No published text enters JNI; the native index stores disposable match keys and identity metadata.

Rust matchers typically return UTF-8 byte offsets. Validate character boundaries, convert coordinates to UTF-16, then project through the original scalar/combining-cluster map. UTF-8 bytes, Unicode scalar counts and Kotlin string offsets are different coordinate systems. The prototype checks native bounds against the production projection and resolves source IDs/references to the unchanged imported text.

The current projection access uses private-field reflection in the harness to avoid modifying the app's API. A shipping adapter requires an explicit supported projection interface, APK ABI packaging, coroutine cancellation/thread ownership, release/R8 checks and iOS-specific bindings. The Linux and Android ART JNI results prove this interface shape; they do not establish those later layers.

## Generated bindings are a separate choice

Handwritten JNI is the current Android choice. The [deferred UniFFI assessment](../../../Research/rust_On_Android.md#uniffi-comparison-2026-10-29) retains the released JNA versus experimental JNI distinction, Gobley's KMP role and a possible same-engine comparison. No generated adapter was implemented or benchmarked, and this research is not an instruction to replace the bridge. This prototype pins `jni` 0.21.1; the physical ARM64 run remains deferred.
