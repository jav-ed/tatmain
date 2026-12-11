# Reciter catalogue startup

A4 measures and reduces catalogue construction, streaming indexing and download-state restoration. The profile screen's existing loading state and design are retained. This page owns the implementation and repeatable measurements, separate from [source verification and playback](catalogue_Verification.md).

## Repeat the measurement

```sh
uv run Code/Development/Downloads/profile.py \
  --into Scratch/Audit/catalogue-startup-new --samples 3 --wait-ready 600
```

The output directory must be new and beneath this repository's `Scratch/Audit`. The shared Build helper holds the execution lock, rejects a running/booting emulator and applies the existing memory/worker limits. The task compiles the development JVM entry point and runs production `QuranRepository.recitationPacks` and `DownloadCenter.finishCatalogue` without a window. It executes no JUnit suite.

The input is the unchanged, manifest-verified metadata XML, plus the build's audio catalogues. No Quran/translation corpus, original audio, provider request, app setting or device is used. Sources and input identities accompany the JSONL samples; a changed source/metadata identity fails the run. A pack/file identity fingerprint must agree across samples. The job's cancelled coroutine scope disables observers/workers, isolating synchronous registration rather than pretending to measure an active download lifecycle. Every empty temporary store must still be empty on cleanup; an unexpected write fails.

## What it showed (2026-10-27)

A4 added `DownloadInventory`, a one-operation readiness and state view beside the store and receipt owners. On the JVM with 100 voices (11,640 groups and 119,093 file references, the same fingerprint before and after) the median empty-install registration fell from 1,198.813 ms to 63.378 ms (94.7%) and the metadata calls of a sample from 46,561 to 3. That is a JVM figure, not phone performance.

On the Android 14 emulator (debug build, two cold-process samples each, same booted device) the production phases changed as follows:

| Production phase, median | Before | After | Duration reduction |
| --- | --- | --- | --- |
| Catalogue construction | 16.085 s | 15.841 s | 1.5%; no material Android speedup claimed |
| Streaming-source indexing | 26.991 s | 18.887 s | 30.0% |
| Download-state restoration | 26.039 s | 2.439 s | 90.6% |

The sum of the phase medians fell from 69.115 s to 37.167 s (46.2%). It excludes initial Quran and settings loading and first-frame latency, and it is a debug software-emulator observation, not a physical-phone, release-build, allocation or cold-OS benchmark. Streaming indexing remains the largest measured stage: measure release behavior on a phone before changing complete catalogue ownership or adding more caching.

The [native phase workflow](../../Setup/App_Skills/Device_Checks/catalogue_Startup.md) owns the repeatable Android observations and their guards. The [central verification list](../../Descr/Features/Open/Platform_And_Quality/linker_Platform_And_Quality.md) keeps the phone, populated and partial-inventory and regression-execution obligations open.
