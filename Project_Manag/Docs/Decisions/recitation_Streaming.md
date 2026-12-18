# Decision: recitation streaming and device cache

**Owner authorization, 2026-10-27:** implement A7 independently, first checking the load on our server. Use the existing provider route for Quran recitations. Hosting those recordings ourselves is a later task, conditional on permission for the exact recordings and intended distribution; a provider's download link does not establish a mirror licence. Keep the existing design where it works well.

## Delivery and permissions

Recitation bytes travel directly between the reader's device and the permitted provider, not through Tatmain’s static host. The selected surah recordings use MP3Quran; the original ayah recordings primarily use Islamic Network. Our current fonts, photographs and adhan publication stays separate. A7 adds no recitation proxy, server-side cache, mirror or hosting bill on g12.

The first-party pages were rechecked on 2026-10-27: [MP3Quran's policy](https://www.mp3quran.net/eng/privacy) permits developers' material/link use; [Islamic Network's terms](https://alquran.cloud/terms-and-conditions) expressly permit personal/educational streaming and downloading and request caching. Their respective provider (Quran_Resources, `Project_Manag/Docs/External/Providers/Recitations/mp3quran_Net.md`) records (Quran_Resources, `Project_Manag/Docs/External/Providers/Collections/islamic_Network.md`) and the permission register (Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`) own the allowed scope. Unresolved EveryAyah exceptions are not newly enabled as streams. Commercial release and our own redistribution remain separate questions.

Provider bandwidth still exists: one hour at 64 kbit/s is approximately 28.8 MB of audio; 128 kbit/s is 57.6 MB, before protocol overhead. Those are bitrate calculations, not measurements or a throughput promise. Device reuse reduces repeated provider requests. Do not contact a provider or publish a mirror as part of this task.

## Implementation boundary

Android is the native streaming target for this change, reusing the installed Media3 version and its progressive player/cache. The shared queue continues to own exact ayah/range/span boundaries. Desktop and iOS retain their local-file path until their own native streaming adapters are implemented and proven; iOS still requires a Mac. No replacement player or new third-party library is selected.

Ownership, alongside the existing local library, queue and downloader:

```text
shared/.../core/audio/
  streaming/              # pinned source lookup and verified timing preparation
  queue/                  # cancellable queue preparation, existing range composition
androidApp/.../audio/
  streaming/              # Media3 device cache and checked provider transport
Project_Manag/Docs/Decisions/recitation_Streaming.md
                          # this contract and its evidence
```

New responsibilities get purposeful files; no unrelated file or symbol move is planned. If a move becomes necessary, use the Refac workflow. Existing manually downloaded recordings remain in their normal installer-owned paths and retain their shared-file ownership.

## Playback and storage contract

- A deliberate Play action may open a permitted provider stream when the original is not installed. Opening a screen never starts an audio transfer. An existing verified installed recording remains the local choice.
- A source is the exact URL and length pinned by the app catalogue (no hash since 2026-11-01: the recordings are the providers', who may change them without telling us, so they are held by size), never a URL guessed from a display name or a server-controlled replacement catalogue. Missing or contradictory metadata fails explicitly.
- A timing response must be fully downloaded and checked against its pinned size before parsing or following it (its parse is the content check). Unsupported/rejected timing coverage remains explicit; never manufacture word/ayah boundaries.
- The temporary audio payload cache is bounded to **256 MiB**, evicting least-recently-used data. Timing metadata has a separate bounded cache. Neither becomes an installed download or a promise of offline availability. The operating system may remove temporary files.
- HTTPS, source/range and length checks constrain the live transport. They are not described as cryptographic verification, and since 2026-11-01 there is none: a complete cached original must have exactly its pinned length before trusted offline reuse, and a different length stops playback and invalidates that cache identity. A changed byte of the same length cannot be seen, which is the price of not pretending to control the provider's files. It never updates the catalogue or becomes a permanent download.
- Cache keys include the pinned original identity (address and length, a dash in the place of the missing hash), so another reciter, revision or recording cannot occupy the same entry. Cache errors are visible; do not use Media3's ignore-cache-error flags or switch providers on failure.
- Respect the existing saved Wi-Fi-only policy at the actual network boundary. Complete verified cached sources can play without opening a connection. An uncached request while offline or disallowed says what is needed. Do not download ahead across an entire catalogue.
- Starting another request or pressing Stop cancels pending preparation; an old timing fetch must never start sound later. Preserve native background playback, exact source-relative seeks, repeated selections and intentional pause.
- A recording that streams starts at the time of an ayah exactly as an installed one (owner's question, 2026-11-04): the times of its surah are fetched first, the player is told to start at that time and requests the byte range of that place at once; the listening cache of a phone holds pieces that begin in the middle of a file. Whether a surah is installed never decides where it starts, only whether its times fit does (`Reciter.startsAtAyah`): a surah whose times do not fit plays whole from its start, installed or streamed. `StreamedStartTest` pins both.
- Explicit Get continues through the common installer with full verification before publication. Cache eviction cannot remove those recordings; streaming does not mark their download groups ready.

## Evidence and remaining limits

**Android implemented and natively checked, 2026-10-27.** Automated regression execution remains paused by the existing owner instruction. The affected Android/desktop and justified regression sources compile. Native verification distinguishes real provider transport, offline cache reuse and decoder lifecycle from audible/hardware acceptance. An existing screen at 8/10 retains its design.

**Platform API check, 2026-10-27:** the existing Media3 1.11.1 progressive player and cache are reused. Network wake mode needs the already declared `WAKE_LOCK`; it adds no location or Wi-Fi-state permission. The [current WifiLockManager reference](https://developer.android.com/reference/androidx/media3/common/util/WifiLockManager) places that helper under `media3-common`, not the old ExoPlayer-internal package. Native permission/manifest evidence remains distinct from a physical-device background-playback check.

**Verification tooling:** the maintained [native streaming workflow](../Setup/App_Skills/Device_Checks/recitation_Streaming.md) audits a named installed APK, permanent-original absence and bounded cache payloads, and can alter exactly one verified temporary emulator blob for an integrity check. It reuses the media-session observer with an additional diagnostic tag. The [silent state walkthroughs](../../../Code/Development/Preview/Flows/Streaming/check.py) cover preparation/cancel, failure/retry and buffering/pause; they cannot establish native transport or sound quality.

**Native integration findings:** the catalogue's disk-state registration now suspends under the store's existing install/removal lock, returning to the center's thread only to publish a revision-consistent result. Pack ownership and state priority stay the same; this removes that scan from the main thread rather than claiming an isolated Android speedup. [Catalogue startup](../Assets/Reciters/catalogue_Startup.md) retains the separate performance investigation. Media3's [load-error policy](https://developer.android.com/reference/androidx/media3/exoplayer/upstream/DefaultLoadErrorHandlingPolicy) requires an explicit `C.TIME_UNSET` retry decision; setting its minimum retry count to zero alone still allows loader retries. `ExplicitPlaybackRetry` disables that decision and alternative-source selection, preserving an integrity or policy failure for the reader's deliberate retry.
