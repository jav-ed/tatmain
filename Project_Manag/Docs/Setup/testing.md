# Run and cache the tests

The JVM suite has independent fast and headless Compose UI tasks. Both use the existing test compilation, keep every test, and store separate reports and native Gradle cache entries. The full `jvmTest` task remains available; a group pass is only evidence for that group. These commands run on Linux, not an Android phone or an iOS simulator.

## Everyday commands

Run from the repository root:

```bash
just test-fast
just test-ui
just test-all
just test-fast --tests 'com.example.quran.core.download.TranslationPacksTest'
just test-ui --tests 'com.example.quran.feature.home.HomeFlowTest' --fresh
```

`--fresh` reruns the selected test task without forcing compilation again. `--tests` selects a class or method; report that scope. Repeat it for several classes of the same group in one run (before 2026-11-01 only the last one was kept, without a message); a class of the other group needs its own run, or one `just test-all` run with the classes of both groups (2026-11-02: two fast and two UI classes, 30 tests, one Gradle run, one turn on the lock instead of two). `--wait-lock SECONDS` (0 to 1,800, default 0) queues behind another command that owns the runner lock and looks again every 3 seconds. Without it a second command stops at once with "Another command owns the test-runner lock" (or the build lock), which means a run, a compile or an offscreen capture of another session is in progress; the cap is above the 1,200-second limit of a UI run, so one wait can outlast it (2026-11-01). `--timeout SECONDS` overrides the 300-second fast or 1,200-second UI/full command limit. A timeout or an empty selection fails, never counts as a pass.

On termination, the runner stops its process group and private Gradle daemon while holding both locks. The `INTERRUPTED` report in `Scratch/Test_Runs` includes the reason and any cleanup failure. `uv run Code/Development/Testing/test_runner.py` checks cancellation using an isolated stand-in for Gradle.

The recipes call `uv run Code/Development/Testing/run.py` with `fast`, `ui` or `all`. The helper checks UI categories, serializes these commands with a lock, holds the shared build lock `/tmp/quran-gradle.lock` of `compile.py`, `offscreen.py` and the emulator tools as well (without it a compile or an offscreen run of another session rewrote `shared/build` under a running test batch and the tests died with `NoClassDefFoundError`, 2026-11-02; `--wait-lock` covers both), refuses startup below 4,096 MiB available RAM, and cancels its own run if available RAM drops below 1,024 MiB. It uses one Gradle worker, a 1,536 MiB Gradle heap, in-process Kotlin compilation, and one 512 MiB test heap. Native Compose memory is additional to heap. Its separate registry lives under `.gradle/test-runner-home` and reuses dependency/build caches from the caller's Gradle User Home. A single-use daemon exits after each command to release RAM; disk caches persist. This trades daemon startup time for lower idle memory. Do not stop other sessions' daemons.

Logs and count/status JSON go under `Scratch/Test_Runs/`; the helper does not print assertion details that could expose imported text. A failure points to the log. Native reports are under `shared/build/test-results/<task>/` and `shared/build/reports/tests/<task>/`, where the tasks are `jvmFastTest`, `jvmUiTest` and `jvmTest` respectively.

A UI test that times out says only "Condition still not satisfied after 15000 ms". To see the screen at that point, put `println(onRoot().printToString(maxDepth = 40))` before the failing step (`onRoot` and `printToString` are in `androidx.compose.ui.test`), run that one class and read the tree in the `<system-out>` of `shared/build/test-results/jvmUiTest/TEST-<class>.xml`; Gradle clears that folder on the next run, so copy the file first (checked 2026-10-31). Every text comes with its bounds in pixels. The flow tests run in a window of 824 × 1784 px (412 × 892 dp at density 2): `performClick` taps the centre of a node, so a node that ends far below 1784 needs `performScrollTo()` first, and the rows of a list that scrolls are found by their `testTag` (`reader-ayah-2:36`), not by their place among the nodes, which changes with the scroll. The tree can hold imported Quran text: it stays in `shared/build`, never goes into a document, and the line comes out again after the run. **A choice made on a page shows at once and is written to the store 300 ms later** (`ReadingChoices.update`), so a test that starts the app a second time on the same store first waits until `store.load()` holds the choice, as `FontsFlowTest` does; otherwise the second start reads the old file and times out on a screen it never reaches (2026-11-02).

**A UI test that never ends and keeps one core busy is `performScrollTo` on a name that starts in the margin of the page (2026-11-04).** The library loops `do { scrollToNode } while (…)` (`Actions.kt`) and asks for a sideways scroll whenever the node's left edge is left of the scroll parent's, which is the case for the first tab of an `UnderlineTabs` row and for a `TextButton` with `atStart = true` (both are pulled into the margin so their letters line up with the page); the scroll parent of a sheet also reports a horizontal axis, so the call goes to `ScrollBy` again and again with nothing moving. A thread dump shows the test thread in `performScrollTo` and the `AWT-EventQueue` thread at 100 % in `RenderNode_nDrawInto`; the states written per frame show the scroll flag of a scrollable going true and false. Scroll the page by its own action and click the node where it then stands: `onNodeWithText(text).onAncestors().filter(hasScrollAction()).onFirst().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 2_000f) }` (the helper `scrollToTheEndAndClick` in `SheetPageScroll.kt`, beside the tests of the player sheet; it scrolls to the end of the page, so it suits a name in the last screen of its page, and a name higher up is scrolled out of view). The test library's source is in the Gradle cache (`ui-test-desktop-<version>-sources.jar`). **A run that reaches its time limit leaves the thread dump of its test worker beside the log** (`Scratch/Test_Runs/<stem>.threads.txt`, two dumps three seconds apart, taken by `run.py` with `jcmd` before it stops the run, 2026-11-04): read the test thread ("Test worker") and `AWT-EventQueue` first; a thread at the same place in both dumps is stuck, one that moved is looping.

After executing both groups, `uv run Code/Development/Testing/check_reports.py` verifies that their reports have no failures, skipped tests or overlap and cover the current source declarations. Run this after changing the grouping; it refuses stale or incomplete source coverage rather than guessing.

**Back in a desktop flow (2026-12-13).** Use `systemBack()` from `FlowTest` to deliver a completed Back through the scene’s navigation dispatcher. Sending Escape to a node does not exercise the Android Back handler. This covers the destination after Back. A predictive gesture still needs a device.

**Playback fixtures.** Use `perAyahStore()` only for checks that count individual files or assert queue indexes. Use `newStore()` for the default voice. A single file per surah can still follow the ayat when it has timings.

## Which tests this app keeps

Owner, 2026-12-26: there were far too many. Ask first who would suffer if it broke, as in the `coding` skill (`Tooling/Testing/testing.md`). A test stays or is written when it guards one of these:

- the words of the Quran, its translations and the duas, shown and shared exactly as imported,
- what the reader owns: saved ayat, notes, collections, goals, backups and choices,
- the right thing at the right time: prayer times, the call, the calendar, the ayah that is recited, a download that is whole,
- credits, licences, privacy and what the law or a promise of ours asks for,
- one way through each main page.

It is not written for how something looks or moves, for the wording of a label, for a second variant of the same way, or on a screen when a quick test already proves it. A screen test costs 1 to 15 seconds in every full run, so a feature gets one or two, not ten. Look at a picture of the page instead (`offscreen.py`).

**The bar, in seconds (2026-12-27).** Gradle can reuse a result, but any change of the app runs the whole group again, so a slow test pays its price at every change. A test of two seconds and more therefore needs a benefit above 6 of 10, and first the question why it is slow:

- **It is written wastefully.** Most slow data tests were: the rest of a file copied for every explanation, a list read again for every surah, a message built for each of a million days. Make it fast and it proves the same.
- **It waits for motion.** `FlowTest.runApp` starts the app as on a phone with animations turned off, which took the full run from 6 to under 3 minutes. Only a test of a motion itself passes `reducedMotion = false`, or one whose effect jumps in a list, because a Compose test runs effects at once and a phone posts them.
- **It walks to its point.** Open the page by its start route, or prove the point without a screen.
- **Something quick proves it already.** Then it goes.

**A test that always fails switches the cache off.** Gradle never stores the result of a failed run, so one known failure makes every full run a real one. Repair it or take it away the same day. What depends on the machine, such as the time zone data of its Java, belongs in the script that makes the data and not in a test.

Some files that look like tests are tools and stay: `SplashThemesTest` writes the start screen styles of Android, `LucideIconsTest` draws the contact sheet of the icons, and `AqsaClothTest` proves the scene that `import_into_app.py` brings.

## Which group and which result

**Tests never go online (owner, 2026-11-01).** No test downloads an asset from a provider or reaches a server on the internet. Every install in a test is served by `FakeFetcher`, a server in memory that hands out the bytes of the files we hold on this disk, so addresses such as `cdn.mp3quran.net` in a test are only strings that the code under test reads. The one test with a real HTTP stack, `KtorFileFetcherTest`, talks to a small JDK web server on `127.0.0.1`. The scripts that do contact providers (the `fetch_*` scripts, the preflight, the device checks) are tools run by hand, never part of a test run. A new test that needs bytes reads them through `AssetFiles` from the held copies.

**The Quran text in a test.** The app does not ship the text, so a flow test starts it with the reading pack already installed: `FlowTest.runApp` hands the store of `ReadingText.shared` (the held real files, installed once per JVM through the real installer and its checks) to the app as `PlatformServices.quranTextStore`; `runApp(textInstalled = false)` leaves it out, for a test of the first start itself. A test that brings its own downloads gets the pack installed into their store. The offscreen host does the same. Details: [the reading pack](../First_Run/reading_Pack.md).

- **Fast:** all non-UI JVM tests, including imported-data parsing, file checks and downloads served by local fake fetchers. It is not a claim that every test is a pure unit test.
- **UI:** headless Compose flow, drawing and motion tests. `FlowTest` carries the inherited JUnit `UiTests` category. Standalone Compose tests need `@Category(UiTests::class)` too; the helper rejects known Compose entry points without it. New tests belong beside their feature, not in a separate copy of the suite. A `--tests` class of the other group selects nothing and fails, so choose the recipe by the group of the class: a flow test with `test-ui`, a plain one with `test-fast` (2026-11-01).
- **A flow test that plays or follows a finger (2026-11-06).** A recitation of any surah but 1 and 9 begins with the Bismillah file of surah 1, so the fake library of a test for surah 2 holds `setOf(1, 2)`, or the player stops with "not on this device yet" and the bar never says its ayah. The queue of the engine counts that file, so read the ayah that is recited from `player.state` and not from `FakeAudioEngine.index`. `performTouchInput` works in pixels (the flow screen has density 2): a finger above the bar is `centerY - n.dp.toPx()`, and each `moveTo` or `moveBy` is one event, so assert after one move at a time. The tick of a slide (`StepTicker`) keeps 28 ms apart by the real clock, so a flow test asserts the ticks one crossing at a time and never counts them over several moves (`AyahScrubFlowTest`).
- **A flow test that reads where a list stands (2026-11-07).** The place a lazy list tells a screen reader (`SemanticsProperties.VerticalScrollAxisRange.value()`) is an estimate in a scale of its own: it was 138500 with the 277th item at the top (500 for each item), not 277. A test compares that number with itself (before and after, or while a finger is still down and after it lets go) and takes the ayah from something that says it in words, such as the `StateDescription` of the slider, never from the scroll range. A list that loads the surah before it moves the items by that surah's length, so a test of a position near the start of a surah does not count items either.
- **Full:** the existing unfiltered `:shared:jvmTest`. `check` does not acquire extra dependencies on both new group tasks. No source-change selection is inferred from the split: groups share their compiled classpath and can both be invalidated by an app change.

The group tasks reuse `jvmTest`'s configured test directories, runtime classpath and Java launcher. Keep that KMP-owned setup: a manually assembled compilation classpath produced missing app classes after configuration-cache reuse during implementation on 2026-10-21. Reusing the original task's configuration fixed it; the fast suite passed with configuration-cache reuse. The new tasks do not depend on executing the original test task.

`UP-TO-DATE` reuses existing outputs; `FROM-CACHE` restores them. Neither executes tests. Configuration-cache reuse only skips build setup. The helper reports outcomes, selected counts and wall time. Do not infer fresh execution from the durations inside a restored XML report. The low-memory recipe is the normal entry point; direct task invocation needs equivalent resource limits.

## Maintain the cache contract

The original asset directory stays read-only. Tests' paths are supplied through `quran.assets.dir` (what the app ships) and `quran.providerCopies.dir` (recitations, the translations readers download, the unbundled simple script); passing those paths alone is insufficient. Tests read files through `AssetFiles.file(relative)`, which finds the one folder that holds the file. `shared/build.gradle.kts` now declares:

- The actual imported files and the additional unbundled simple script, so direct source reads do not depend only on generated resource outputs.
- Translation and recitation catalogues, Android manifest/backup XML, the city TSV, and Kotlin source text inspected by privacy/icon assertions. Comments can affect these checks even when compiled bytecode is unchanged.
- Every catalogue translation's contents, including unbundled translations used in installation flows, and the surah-112 audio bytes the current recitation tests hash or install.
- A live size/existence inventory for every catalogue download used by the non-UI size assertions. `buildSrc/src/main/kotlin/quran/build/testing/DownloadTestInputs.kt` computes this metadata input with a Gradle ValueSource; it never hashes the whole audio collection. UI runs omit the catalogue-wide size inventory. Missing required fixtures cause descriptive errors.

When a test starts reading another external file or audio sample, update this contract in the same change. A manifest change is not required for a local file to change; do not use the manifest as a substitute for actual bytes or size/existence checks. The optional icon contact sheet is declared as an output for UI/full runs so restoration can bring it back.

Focused runs retain their group's declared fixture inputs; selecting one clock class does not automatically trim the group's asset dependencies. The size inventory preserves the current catalogue assertions, not a full hash audit of every audio file.

After changing the contract, verify unchanged reuse, deleted-output restoration, and deliberate invalidation using synthetic fixtures in an isolated workspace. Never change Quran text, translations or original assets for a cache experiment. Keep native Gradle as the cache owner; Moon/Nx remain shelved for this app.

## Known limits

The fast group's cache works as described above: an identical repeat is `UP-TO-DATE`, and after its reports are moved aside the results are restored `FROM-CACHE`. A second test command while one runs is refused by the lock unless it queues with `--wait-lock`. **The full UI group has not completed:** a run on 2026-10-21 was stopped by the memory guard when the available RAM fell to 896 MiB (the private daemon and its workers reached about 1.25 GiB RSS), so the complete UI execution and the group coverage audit are still pending.

- [Caching investigation](../Investigation/Tooling/Test_Caching/linker_Test_Caching.md): the earlier frozen baseline, measured Gradle/Moon/Nx comparison, original defect and limits of those measurements.
