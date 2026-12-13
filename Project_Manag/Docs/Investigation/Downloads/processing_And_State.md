# Downloads: processing after the download, saved state and resume

*The owner (2026-10-10): what we download often cannot be used as it arrives, so it must be processed; things should run in the background and show the state where they left off; downloads should resume. This page lists how, with the options rated.*

## Does anything need processing today

No. A translation is read as it is, an ayah recording plays as it is. So the first two kinds have an empty processing step, and that is fine: the step exists in the model so the kinds that need it do not need a new installer. What is coming and needs one:

| Kind | Processing | Weight |
| --- | --- | --- |
| Per-surah recitation with times | read the times file once and prove it fits the ayah count of the surah | light |
| Reciter picture | cut to the sizes the screens use | light, needs the platform's image decoder |
| Tafsir, word by word, Mushaf layout | unpack, then build a SQLite database so search is fast | heavy: tens of seconds to minutes, must run in the background and report steps |
| Font | register it and draw a test line | light, platform call |
| Adhan voice | on Android a copy into the notification sound folder | light, platform call |

## The stages of one pack

```
Available -> Queued -> Fetching -> Checking -> Processing -> Placing -> Ready
                 \________________ Paused or Failed(reason) can interrupt any stage ______/
```

The network policy checks each chunk. Each transfer has its own `PackState.Working`. Only components reading its progress observe the byte counts. The first count is immediate, then `ProgressUpdates` allows one per 200 ms. Verification follows the same interval and always reports the last check. Changes of stage, retries, pauses, failures and completion remain immediate. A callback from a cancelled attempt can only update its own detached instance. The first-run loader observes the current attempt with `snapshotFlow`.

`DownloadStates` shares unchanged entries between catalogue snapshots and keeps the pending IDs in request order. Bulk actions publish and persist one batch. The locked inventory read supplies ready IDs by kind to fonts and translations as well as the queue. Receipt changes, new catalogue entries and a failed recheck invalidate that view. A queued or paused pack can still be available through a shared receipt.

Every stage ends at a mark that is saved, and every stage can be run again without harm:

| Stage | What is saved at its end | If the app is killed here |
| --- | --- | --- |
| Fetching | each finished file stays in the staging folder, a cut file stays as `.part` with its `ETag` | the next start fetches only the missing files and continues a cut one from its byte |
| Checking | the check is a function of the staged files | it runs again, it is cheap (1 MB hashes in milliseconds) |
| Processing | the processor writes into a staging folder of its own and a mark says which step finished; heavy processors say how to continue (for example the number of the last chapter written to the database) | the processor continues from its mark or, if it has none, starts the step again |
| Placing | files are moved one by one, a `pack.ok` file with the verified list is written last | a pack without `pack.ok` is not Ready, so the next start places the rest |

Ready means `pack.ok` exists and its files are there with their sizes. A full re-check by hash is an action on the pack ("Check the files again"), like the page that checks the text (SD8).

## Where the state is kept (rated)

| Criterion | S1: the disk is the truth (staging folders, marker files, a small queue file) | S2: a SQLDelight table of pack states | S3: one DataStore JSON document |
| --- | --- | --- | --- |
| Right after a crash | **best**: nothing can disagree with the files because the files are the state | needs a reconcile step between table and disk, a kill between the two leaves them different | needs the same reconcile, plus a rewrite of the whole document per change |
| Reactive screens | a `StateFlow` built at launch from the catalog and the disk, updated by the queue | **best**: queries as flows, sums per kind | flow of the document |
| Thousands of packs | fine: the catalog is in memory, a state is a few `exists` checks | **best** | poor: the document grows and is rewritten |
| Cost and risk | no schema, no migration, deleting a folder resets it, same on iOS | a second database file and its schema snapshots, fine because it can be rebuilt from disk | small |
| Testable here | **yes**, with a temp folder | yes | yes |
| Fits "carry only what you use" | **yes** | adds a database for cache state | yes |

Verdict: **S1 for the truth, a `StateFlow` for the screens, one small `queue.json` for what the reader asked to run and what is paused.** The totals the Asset Center shows (space per kind, counts) are sums over the in-memory states, which is thousands of items at most. S2 stays the way up if the lists ever grow into the hundreds of thousands: because the state can always be rebuilt from the disk, adding the table later loses nothing.

## What the reader sees when they come back

The queue is read at launch. Packs that were running show as "Waiting to continue" on the Downloads page, and a small banner at the top of the home screen says so with the Bismillah and a Continue button. Whether they continue by themselves is the reader's setting: the default is on Wi-Fi only, and on mobile data only after a tap, size first. Processing that was interrupted shows its last finished step ("Building the search index: step 4 of 9").

## Background, honestly

Running while the app is open is the first version: the queue and the processors live in an app-level scope, so leaving the Downloads page changes nothing, and the app asks the system to keep the screen on only when the reader allows it. Continuing after the app is closed is a platform job (WorkManager on Android, a background session on iOS) and is judged in [Background and storage](background_And_Storage.md). The stage marks above are what make that later step cheap: a worker only calls "continue the queue".
