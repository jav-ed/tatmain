# Asset acquisition: from permission to availability

Owner request, 2026-10-25: one reusable workflow for acquiring original resources and making them usable, with clear progress, safe resumption and integrity checks. Apply it to each asset kind, using the existing components rather than a new downloader per feature. The [download architecture](downloads.md) owns implementation details; [asset import](asset_Import.md) owns the build's text boundary.

## Before transferring bytes

1. **Resolve rights for this resource and use.** Read its primary terms, including the original maker behind an aggregator. Record source/version, date checked, conditions and allowed scope in the permission register (Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`). Assess the [intended public release](../Decisions/repo_License.md), including app distribution, source redistribution and website use where relevant. A repository's code licence does not license its recordings or data. Clearly permitted use can proceed; unresolved use gets a concrete unsent question. Never infer permission from a download button.
2. **Identify the expected input.** Record the source, revision when available and size when known. Follow Quran_Resources `Project_Manag/Docs/Decisions/hash_Policy.md` for what we host or make. A changed approved hash requires review. For direct provider downloads, follow the provider catalogue’s size and content checks. An ETag helps resume a transfer. See [where the app gets the expected bytes](../Setup/asset_Hosting.md#where-the-app-gets-the-expected-bytes).
3. **Check access and room.** The actual provider request is the reachability check; a network icon cannot prove the provider is reachable. Use platform connection information for offline/Wi-Fi policy when available, without sending a probe to an unrelated service. Report connection, timeout, server and disk failures separately. Reserve room for input, output and temporary processing, not only the compressed archive.

## Transfer, prepare and publish

| Stage | Contract | Current reusable owner |
| --- | --- | --- |
| Transfer | Stream to a partial file, show received/total bytes and queue state, and retain progress away from the page. Never present partial input as available. | `core/download/transfer`; `DownloadCenter` and existing download components |
| Resume | Persist request identity, partial bytes and validator. Append only when a server's response proves the requested range; a full response explicitly restarts the partial. Keep a clear pause/continue/discard choice. | `PackInstaller` staging and `DownloadStore` queue |
| Verify input | Check the exact length when known and the SHA-256 when provided. A size hint is for progress estimates. Apply the pack’s content checks before installation. | Installer and selected catalogue |
| Extract | Only when the kind needs it: select declared members, reject traversal/absolute paths, duplicates, unexpected members and size expansion beyond a bound. Keep original bytes intact. | No generic archive download kind is implemented yet; the contract is in [downloads](downloads.md) |
| Prepare | Use a kind-specific, versioned transformation only where its licence and the Quran boundary permit it. Show processing progress; build a separate output rather than editing an original. | Existing build/import readers; a downloadable processing hook remains planned |
| Verify output | Validate required files, format/schema, counts and relationships. Text strings stay exactly as imported; no trimming, normalization, repair, translation or generation. Unsupported input stops. | The owning kind/parser; no generic “success anyway” path |
| Publish | Move a complete verified set into its final home and write its readiness record last. Availability must identify the catalogue/input/output version; a mere existing folder is insufficient. | `DownloadStore` and the consumer |
| Use/remove | A consumer accepts only ready data, handles failed verification explicitly, and removal invalidates readiness before deleting files. Reuse shared files safely when several requested groups reference them. | Store, repository/player and the owning feature |

## Closing, background work and recovery

The [asset delivery decision](../Decisions/asset_Delivery.md) owns the owner's small-app/self-hosting direction. The [local hosting setup](../Setup/asset_Hosting.md) owns the synthetic Caddy simulation and package measurements; the download contract remains independent of the current server.

For plain Latin fonts, the [font contract](../Decisions/font_Downloads.md) applies: own-service delivery and internal rights/notices, with ordinary font choices rather than legal/provider details in the reader's flow. Verification and safe recovery still apply.

Leaving the Downloads page does not stop the current queue: it belongs to the app's view model, not the page. This is **not an OS-managed background job**. Android may stop the process; iOS may suspend it. After restart, persisted unfinished requests are shown as paused with their retained bytes, and the reader explicitly continues them. Never promise completion after force-stop, reboot or process death from this coroutine implementation.

The input remains staged through cancellation or failure. Restart rechecks completed staged files before installation and continues partial bytes only when the provider supports it. An interrupted placement is recovered before readiness is written. A future Android worker or iOS background transfer must use this same installer/state contract, have one queue owner, and expose cancellation and progress; it must not race the app's queue or become a second downloader.

## Where things belong

| Material | Home and ownership |
| --- | --- |
| Original developer resources | Quran_Resources, grouped by kind/provider as Local copy (Quran_Resources, `Project_Manag/Docs/Descr/inventory.md`) records. Existing originals remain read-only, byte-for-byte, with tracked manifests in this code repo. No source text is moved or rewritten for this investigation. |
| Rights and provenance | Provider/resource facts and unsent questions in Permissions (Quran_Resources, `Project_Manag/Docs/External/Permissions/linker_Permissions.md`); manifests/catalogues and fetch/import code in Quran_Resources (`Manifest/`, `Code/`). Licence evidence must point to the exact resource/revision, not only the provider homepage. |
| Disposable investigation output | `Scratch/Audit` or `Scratch/Screenshots`. Durable decisions and required inputs must not depend on Scratch. |
| On-device partial input | `<app files>/Downloads/.staging/<pack>/`, outside the ready-data contract. It persists until continue, completion or explicit discard. |
| On-device installed data | Existing per-kind paths (`Audio/<reciter>/…`, `Downloads/<kind>/…`) and readiness records under `Downloads/ready`; [downloads](downloads.md) owns the precise layout. |
| Generated build resources | Gradle-generated output, derived only through the verified import task. Never adopt a generated copy as a new original. |

No broad file move is needed. `core/download` already separates `model`, `transfer`, `install` and `kinds`; feature screens share the existing download controls. New processors belong with the kind they prepare, shared transfer/state rules stay in core, and platform background scheduling stays in its platform. The original fetch scripts keep their established import/path contracts.

## Shared-core hardening, 2026-10-25

The checkpoint before this implementation is `d8e3862`. The existing tree remains appropriate: `transfer/ResponseRange.kt` owns HTTP response checks; `install/AtomicFiles.kt` owns atomic metadata publication; the queue, store and installer keep their current responsibilities. All affected source files remain below 300 lines, including comments.

- A range is appended only with a strong ETag and a matching requested start, final byte and total length. The fetcher asks for original/identity encoding, checks any response length before opening the output and bounds streamed bytes by the catalogue. An incorrect range leaves the retained file untouched. The rule follows [RFC 9110, Content-Range and combining parts](https://www.rfc-editor.org/rfc/rfc9110.html#name-content-range). Weak tags or legacy Last-Modified sidecars require a full request; a 200 response explicitly restarts the partial. Old bytes are truncated before publishing the replacement validator, so interruption cannot associate a new ETag with an old prefix.
- A complete `.part` file goes straight to the applicable file checks rather than asking for a range beyond its last byte. Queue, validator and ready records are written to a temporary sibling and atomically renamed. An interrupted queue write retains the previous complete list; malformed persisted IDs fail descriptively. Readiness compares every expected path/hash/size entry with the marker, in addition to checking file sizes. Existing matching marker records keep their format.
- Hashing and installation disk work run off the UI thread, using the same common dispatcher choice as repository reads. Progress cannot overwrite a newer pause/discard choice. Cancellation during publication reconciles availability from disk; discard waits until the installer closes and removes a just-published pack too. This remains app-scoped work, with the closing/background limits above.
- The existing verification-failure sheet rated 8/10 visually at 375 points, so its layout stays. Its claim that a newer app would know changed bytes was removed: the copy now states the verification failure without assuming a release or permission to accept another file. The scripted `downloads: changed` state reports that failure without changing any source text.
- A failed transfer records its retained byte count and offers explicit discard as well as retry. The sheet animation retains the state belonging to each outgoing phase instead of passing a new phase's state into it; impossible phase/state combinations now fail descriptively. The synthetic `downloads: interrupted` flow proves discard returns to the original Get ask. The 375×667 Light walkthrough and the same flow in Dark at 2× text with RTL passed; scroll-to-action remains available at large text. Retained references: verification before/after, recovery, large-text RTL recovery. The visual score remains 8/10; no redesign was justified.

Android, desktop and JVM regression compilation passed with the bounded helper on 2026-10-25. New synthetic regressions cover wrong ranges before append, chunked size bounds, full-response validator ordering, complete partial recovery, equal-size catalogue changes, interrupted queue publication and pause/discard during publication plus scope closure. They are compiled, **not executed**: the standing test pause remains in force. Native CDN, cancellation/restart and iOS behavior still need the [phone check](../../Live_Working/Owner_Checks/on_The_Phone.md).

Processing/extraction must be implemented and proven before offering a kind that needs them. Persistent OS scheduling, Wi-Fi-only policy and bulk removal remain explicit product work in [Open features](../Descr/Features/Open/downloads_And_Settings.md). The developer fetch helpers have their own capabilities in Local copy (Quran_Resources, `Project_Manag/Docs/Descr/inventory.md`); this shared on-device hardening does not make every original-fetch script resumable.

The local-copy audit (Quran_Resources, `Project_Manag/Docs/Descr/inventory.md#how-it-is-protected`) already records 22 unregistered graphics. This work does not hide that failed audit, adopt those files, change established hashes or remove their originals. Their provenance/credits need the existing asset inventory work.

## Proof owed for a new kind

Compile its affected targets, inspect its actual UI at the supported minimum of 375 logical points and larger, and prove interruption, resume, changed bytes, insufficient room, processing failure and interrupted publication with synthetic non-Quran fixtures when automated tests are authorized. The standing test pause remains in force; compile justified regression sources and record execution gaps while it is paused. Native background, notification, restart and storage behavior needs device evidence; headless captures cannot establish it. Keep the evidence with the kind's decision and link human checks from [Open issues](../../Live_Working/open_Issues.md).
