# Gradle test caching

The initial review found build caching and configuration caching already enabled. The question is whether the current tasks correctly reuse and invalidate results, and what happens after a source change.

## Existing setup, read 2026-10-21

`gradle.properties` enables both caches. The wrapper pins Gradle 9.7.1. `shared/build.gradle.kts` combines `commonTest` and `jvmTest` in the JVM target; the latter includes headless Compose UI tests. Its Test configuration passes the external asset directory as a system property. The static snapshot contains 185 Kotlin test/support files, 1,053 `@Test` declarations and 62 files recognised as UI tests by their use of the shared FlowTest or Compose test runner; runtime totals are authoritative when available.

Gradle distinguishes local unchanged-task reuse (`UP-TO-DATE`), restoring previous task outputs (`FROM-CACHE`), and skipping configuration using the configuration cache. These are separate observations. [Gradle build-cache documentation](https://docs.gradle.org/current/userguide/build_cache.html) explains output caching and the requirement to declare complete inputs.

## External data boundary

`ImportQuranAssets` declares its manifests, catalogues and explicitly bundled asset files, then verifies their hashes before copying. It is not annotated `@CacheableTask`; up-to-date reuse and build-cache restoration are different here. Tests including `TranslationPacksTest` and `RecitationPacksTest` also read files outside the bundled subset directly. A directory path passed as a system property does not by itself fingerprint every file read under that path. The runtime task-input inspection and a synthetic file experiment assess this without editing any Quran text, translation or original asset.

## Measurements

Completed on the frozen snapshot. Times below are wall-clock seconds from the runner; XML class times are reported separately. Excluded and interrupted runs are in [Method and resources](method.md).

| Experiment | Seconds | Observed test-task result |
| --- | ---: | --- |
| Full suite, compiled inputs already available, tests execute | 547.222 | 1,053 tests, 177 classes, zero failures |
| Identical full repeat 1 | 1.930 | `UP-TO-DATE`, configuration cache reused |
| Identical full repeat 2 | 2.368 | `UP-TO-DATE`, configuration cache reused |
| Delete both report directories, repeat full command | 1.477 | `FROM-CACHE`, reports restored |
| First JavaZonedClockTest-only run | 2.971 | Executes the selected class |
| Add unrelated Markdown, repeat scoped command | 0.922 | `UP-TO-DATE`, configuration cache reused |
| Identical scoped repeat | 0.766 | `UP-TO-DATE`, configuration cache reused |
| Run all classes except the identified UI classes | 14.954 | 738 tests, 115 classes, zero failures |

The full XML reports total 494.723 seconds: **483.629 seconds in 62 UI classes (315 tests), 11.094 seconds elsewhere**. The independently executed non-UI subset totals 9.450 seconds in XML. It includes data, file and local HTTP-fixture tests; it is not a claim that every test in it is pure logic. The slowest full-suite classes are PageAndJuzPlayFlowTest (39.456 s), PlayerOptionsFlowTest (38.262 s), AppFlowTest (33.152 s), ShareCardFlowTest (30.086 s) and PlayerSheetFlowTest (27.718 s). Startup/configuration/reporting time is outside summed XML times. These observations identify where to reduce fresh-run cost; neither a new outer cache nor another task name makes an invalidated UI suite intrinsically faster.

## Verified input-contract problem

The actual `:shared:jvmTest` model reports 710 file inputs, **none in the original external asset directory**, and a `systemProperties` input holding only that directory's path. Bundled assets are nevertheless covered indirectly through the generated resources/JVM classpath and importer dependencies. The gap is data read outside that bundle, such as the other translations and the recitation files read by TranslationPacksTest and RecitationPacksTest. Gradle also records test filters, JVM arguments and Java launcher language/vendor/implementation metadata. Exact external data and relevant environment still need an explicit contract.

To prove the failure mode without touching sacred text or original assets, a Scratch-only test reads a synthetic file whose path is a system property, matching the existing pattern:

| Case | Result |
| --- | --- |
| Untracked fixture says `good` | Test executes and passes, 6.029 s including incremental test compilation |
| Change only its contents to `bad` | **False cached pass**, `UP-TO-DATE`, 0.766 s |
| Force only the test task with `--rerun` | Assertion fails as expected, 1.818 s |
| Declare `inputs.file(fixture)`, keep `bad` | Assertion fails, 2.419 s |
| Declared fixture restored to `good` | Executes and passes, 1.417 s |
| Declared fixture changed to `bad` again | Executes and fails, 1.267 s |
| Restore identical declared `good` contents | Passing reports restored `FROM-CACHE`, 0.816 s |

The deliberate failures were verified as `:shared:jvmTest FAILED`, not failures to configure or find a test. This reproduces a missing-input cache bug; it does not claim that a real asset was corrupted. No original asset was edited.

## Recommended implementation, not yet adopted

1. Keep Gradle as the execution/cache owner. Use scoped `--tests` filters during a feature change; use the full suite at explicitly chosen regression checkpoints. A scoped pass is never reported as a full pass.
2. Give the non-UI checks and Compose flows clear independent entry points, preserving all 1,053 tests. A split alone does not narrow invalidation: both groups still share the JVM classpath. Prove affected selection before automatically omitting consumers after a source change.
3. Fix the external-data contract before relying on cached asset verification. Hash exactly the bytes a test verifies and model size/existence inventories where that is what it checks. Do not blindly hash every recitation on every UI run: the catalogue names tens of thousands of audio files. A manifest alone cannot detect an unrecorded local byte change. If a correct inexpensive contract is unavailable, explicitly run that integrity check fresh and document why.
4. Keep a single test fork and modest heaps for the local loop; do not raise parallel forks to hide the UI cost. Investigate repeated app setup/rendering in the five slowest classes next, preserving assertions and coverage. Real device/system-state checks remain distinct from cached JVM evidence.
5. Use `--rerun` on the test task when fresh execution is required; the probe verified it reruns tests without recompiling every prerequisite. Avoid making `clean` or broad `--rerun-tasks` the everyday entry point.
