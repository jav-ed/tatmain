# Research

*Facts we looked up and want to keep, so nobody has to look them up again: library and tool versions with the date and source of each check. The research about Quran assets (sources, licenses) is its own area: [Assets](../Assets/linker_Assets.md).*

- [Versions snapshot](versions_Snapshot.md): every version the build uses, grouped by platform and by library, with how and when it was verified, plus libraries seen but not adopted. Read it before upgrading or adding a dependency, and update it with the date when you do.
- [Rust on Android](rust_On_Android.md): support checked on 2026-10-26, the distinction between Android platform and app development, native-library and UI options, integration costs, and the assessment for Tatmain without adopting a migration.
- [Rust UI frameworks](rust_Ui_Frameworks.md): Dioxus and Leptos/Tauri against Compose, shared-core and embedded-screen options, platform integration, and the phone/iOS evidence needed before choosing a UI stack.
- [Optional Rust delivery](optional_Rust_Delivery.md): Kotlin by default with an optional search engine, native code versus data packs, Play on-demand modules, iOS limits, and the next separate delivery proof.
- [Search profiling](search_Profiling.md): measured translation-cache/index churn, allocation and CPU attribution, Arabic highlight costs, the standalone desktop/Android workflow, and the limits before a phone-performance claim or Rust adoption.
- [Translation search optimization](translation_Search_Optimization.md): the bounded cache fix, character/offset allocation reductions, paired baseline comparison and verification without changing Arabic highlighting.
