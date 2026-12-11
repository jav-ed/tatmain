# Rust interoperability

**Owner decision, 2026-10-29: keep handwritten JNI for Android Rust integration for now.** Extend the existing approach when another crate fits an assigned feature. UniFFI and Gobley remain researched alternatives; their comparison is deferred. This chooses the binding approach, not a replacement search engine or UI framework.

## Reason and tradeoff

The existing isolated JNI prototype gives us explicit control over the interface, result representation, handle ownership, loading and optional native-pack boundary. The owner prefers retaining that control. The main benefit expected from UniFFI is generated Kotlin/Swift bridge code and reduced manual maintenance; neither approach inherently makes the underlying Rust crate faster or more capable.

We accept responsibility for maintaining JNI signatures, threading, native-resource ownership, errors, cancellation behavior and release preservation. Keep that interface small. Android's [JNI guidance](https://developer.android.com/ndk/guides/jni-tips) supports minimizing conversion and crossings; [UniFFI's guide](https://mozilla.github.io/uniffi-rs/latest/) separates binding generation from shipping native libraries.

This is an Android decision. JNI is not the iOS boundary. Rust core logic may be reusable there, but its iOS build, adapter and lifecycle still need separate work and Mac/device proof. The Kotlin Multiplatform/Compose application remains in place, with Kotlin translation search as its default.

## Applying it to more crates

Use the [new-crate guide](../Architecture/Rust_Integration/adding_Crates.md) for the repeatable path: assess and pin the crate, build a small isolated JNI adapter, measure the complete boundary, then select bundled or optional delivery for that capability. It links to existing source and scripts instead of introducing a second native build framework.

Choose Rust for a measured cost or a useful existing implementation. Audio playback sessions, sensors, permissions and background behavior still need their platform adapters. Do not start unrelated audio, compass or UI migrations merely because a Rust crate exists. Quran/translation originals remain unchanged; derived native data must resolve back to those exact imported sources.

Our loader exposes reviewed, fixed app entry points. Compiled modules must match that base interface and device ABI. Adding unfamiliar crate APIs can require a new base-app adapter/release. This decision does not establish a general installer capable of downloading and activating arbitrary crates, nor does it make every crate suitable for Android.

## Evidence and remaining work

The [JNI boundary detail](../Architecture/Rust_Integration/Detail/jni_Boundary.md) describes the working handles, compact results and source projection. The [search experiment](../Investigation/Search/milli_Prototype.md) owns Linux and Android ART observations; the [delivery investigation](../Investigation/Rust_Delivery/linker_Rust_Delivery.md) owns installed x86-64/private/offline proof. These establish this particular component, not all future dependencies.

The [ARM64/release record](../Investigation/Rust_Delivery/Validation/linker_Validation.md) distinguishes completed build/static checks from physical execution. The owner deferred the ARM64 native phone test on 2026-10-27; it remains deferred. No iOS or 16 KiB-kernel runtime success is claimed. No application implementation changed with this decision.

The dated [UniFFI assessment](../Research/rust_On_Android.md#uniffi-comparison-2026-10-29) stays available as research. Reconsider generated bindings if the owner requests it or concrete maintenance/cross-platform costs justify proposing a comparison. Keep its prospective measurements separate from the current JNI evidence.
