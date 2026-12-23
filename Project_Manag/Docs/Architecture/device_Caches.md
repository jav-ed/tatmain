# Architecture: Caches Made on the Device

*Owner, 2026-11-07, while the ayah scrubber was made cheaper: only a clear performance bug is optimized, like work done over and over again, and only when that is needed ("something like 1 + 1 does not need a cache"); and when we want a cache, the code creates it in the phone's data, not in our source, so the APK stays small: it carries the code that makes a cache, never the cache. The same day: a cache will inshallah become a reusable component, so it gets a good first shape here, and this page says plainly that the shape will change as we learn ([a first shot](#a-first-shot)). The case that led to it: [the cost of a move](../Investigation/Performance/scrubber_Cost.md).*

## The rules

1. **A cache has to be needed.** The only reason for one is work that is done again and again, where doing it costs more than looking it up. The place that makes a cache says in a short comment what is repeated and how often, and when the cost was measured it names the page with the number ([how to measure](../Investigation/Performance/how_To_Measure.md)). Measure first; a guess is no reason.
2. **The code makes it, on the device, when something needs it.** The source holds the code that makes the values and no value, and the package holds none either, so the app stays small. A cache starts empty and fills while the app is used. What is cheap to make again and ends with its screen lives in memory; what costs more lives in the app's own folder, and in the cache folder of the phone when the system may clear it.
3. **It has a bound.** A table is bound by its range. Every other cache has a budget (bytes or characters) and a stated order of what goes first when it is full.
4. **It is made from named inputs, and made again when one changes.** In a composition `remember(inputs)` does it; on disk the name of the file carries the identity (the hash, or the address and the size). A value made from old inputs is never shown.
5. **No soft fallback.** An empty cache is a miss, and the value is made. A cache that is wrong (a file that fails its check, a number outside the range of a table) stops with a message that names it, and a file that failed is deleted so that only a later, explicit request makes it again ([hard stops](app_Structure.md)).
6. **What can grow on disk is shown, and the reader can clear it.** The listening cache has its row in the downloads center.

## The shapes in the app today

| Shape | Where | Bound, and what goes first | Made | Dropped |
| --- | --- | --- | --- | --- |
| A table with one value for each number of a small range, in memory | `core/cache/LazyTable.kt`; for the text of numbers drawn in a canvas `core/design/components/text/NumberTexts.kt` (`rememberNumberTexts`), used by the ruler of the seek bar | Its range: the ayat of a surah, at most 286 | The first time a number is drawn | When the lens leaves the screen, or its style, range or the density of the phone changes |
| A search index for each installed translation, in memory | `core/search/translation/TranslationSearch.kt` | 11,000,000 characters (`DEFAULT_MAX_CACHED_CHARACTERS`); the oldest goes first, but never a source that the running search uses | The first search that reaches the source | When its pack is removed (`keepOnly`) or the budget needs room |
| The timing answers of a recitation heard online, on disk | `core/audio/streaming/StreamTimings.kt`, folder `recitation-times` in the app's own storage | 4 MiB for one answer, 8 MiB in all; in sorted order of the file names | The first time that recitation is prepared | When the budget needs room, or the file fails its size or its hash |
| The recordings heard online, on disk | `androidApp/.../audio/streaming/RecitationCache.kt` (Media3 `SimpleCache`), folder `recitation-audio` of the cache folder (`ListeningCacheFolder.kt`) | 256 MiB (`MAX_BYTES`); the least recently used goes first | While the reader listens online | When the reader clears it in the downloads center, or the system empties its cache folder |

## Adding a cache

1. Measure, and write the reason and the number where the cache is made (rule 1).
2. Take the nearest shape of the table. A small range of whole numbers is a `LazyTable`. A budget over things of different sizes is what `TranslationSearch` does; it is written inline today and **moves to `core/cache` the day a second place needs one**, so that there is never a third copy.
3. Put it where its subject lies. A shape that two subjects use goes to `core/cache` (pure Kotlin, nothing of Compose in it), and a piece that needs Compose lies by kind in `core/design` (for texts `components/text`), with the words of the feature taken out ([the file tree plan](../../Live_Working/file_Tree_Plan.md)).
4. Test the contract of a shared shape, not its speed: made once, bounded, loud on a mistake (`LazyTableTest`). Speed is measured with the tools of the [performance pages](../Investigation/Performance/linker_Performance.md).
5. Add the cache to the table above.

## A first shot

The shape on this page is the first good one, made with what we knew on 2026-11-07, not a promise. What it does not think of yet, so that nobody takes the absence for a decision:

- **Gap: a cache on disk that the app builds from its own data and keeps** (the search index of an installed translation, say, if building it in memory ever costs too much at every start), named by the hash of what it is built from and rebuilt when that changes, so the APK carries only the code. No code exists for it; the first feature that needs one will inshallah settle the shape with the storage rules of [how downloads are built](downloads.md), and write it into the table.
- **Gap: only the table is shared.** The budget in `TranslationSearch`, the folder rules of `StreamTimings` and the Media3 cache each have their own code. They differ in kind, so a common base was not forced; a second user of any of them is the moment to lift it.
- **Gap: low memory.** The app does not listen for the system's call to let go of memory (`onTrimMemory`, searched on 2026-11-07, no hit). The memory caches today are short-lived (the table goes with its screen) or bounded by a budget; the first long-lived one will inshallah add it.
- **A table is for one thread,** the one that draws. A cache that several threads reach needs a lock, as the `Mutex` of `TranslationSearch` does.

When a day shows that this does not hold, because a second user came, a folder grew or a name hides what a file does, changing it is expected and welcome. Look with the `file-tree-optimization` skill, move with `refac` or `move_by_hand.py`, and write the reason and the options dropped into this page and into [the file tree plan](../../Live_Working/file_Tree_Plan.md#a-first-good-shot-changed-as-we-learn), so that the next change starts from what was learned. Nobody has to defend today's layout.
