# Libraries in other languages: JavaScript, Rust, Swift and the bridges

*Asked by the owner on 2026-10-11: we should not be limited to Kotlin, maybe there are JavaScript or Rust libraries that can be included easily. Checked the same day with `gh`, Maven Central and the repos' own files. The test for each route is one question: **what does it take to run on Android, iOS and the desktop from one codebase, and is that less than the Kotlin code we would otherwise have?***

## What exists

| Library | Language | Licence | State | What it is |
| --- | --- | --- | --- | --- |
| [adhan-js](https://github.com/batoulapps/adhan-js) | TypeScript | MIT | 4.4.6 (2026-08-31), 536 stars, **no dependencies** | the same algorithm as the Kotlin one, the original of the family |
| [adhan-swift](https://github.com/batoulapps/adhan-swift) | Swift 6 | MIT | 1.5.0 (2026-06-12), 235 stars, iOS 13 and up | the same algorithm |
| [salah](https://github.com/insha/salah) (Rust, home at Codeberg) | Rust | MIT | 0.7.6 (2026-01-02), 50 stars, depends on `chrono` | prayer times with the usual methods |
| [tyme4rs](https://github.com/6tail/tyme4rs) and siblings | Rust, Swift, Java, TypeScript, Python | MIT | active | many calendars, the Hijri one among them |
| [Aladhan's libraries](https://github.com/islamic-network) (PHP) and pyIslam, al-falak (Python) | PHP, Python | each its own (pyIslam is LGPL-3.0) | active | server and script side |

## The bridges that could carry them

| Route | What it takes | Cost |
| --- | --- | --- |
| **JavaScript in an embedded engine** ([quickjs-kt](https://github.com/dokar3/quickjs-kt), Apache-2.0, 1.0.15 from 2026-09-03, 154 stars) | bundle adhan-js (it has a bundle build), start an engine on each platform, pass dates and parameters as text or objects, read the times back | a native engine in the APK and in the iOS binary, one more thing to start and keep in memory, a JavaScript `Date` that has its own time zone rules, and a bridge for **about 1,500 lines of math** that exist in Kotlin already |
| **Rust through UniFFI and Gobley** ([gobley](https://github.com/gobley/gobley), MPL-2.0, v0.3.7 from 2025-10-08, 85 open issues; [UniFFI](https://github.com/mozilla/uniffi-rs), MPL-2.0, 296 open issues) | a Rust toolchain on every machine that builds the app, cross compilation for every Android ABI and for iOS (the iOS part **needs a Mac**, which we do not have), generated bindings, a Gradle plugin that is not from JetBrains | the whole build changes for one small library, and the crate has fewer methods than Aladhan lists |
| **Swift for the iOS side only** | `expect` and `actual` with Swift code behind it | cannot be tested on this machine, two implementations of the same math that may differ by a minute |
| **Kotlin/JS or Wasm** | none: they are targets of Kotlin, not a way to call JavaScript libraries from Android | not relevant, the app targets Android, iOS and the desktop |

## The verdict

**Do not include any of them.** The code the owner could not do without is mathematics that fits in a few thousand lines, and **Kotlin common code is the only form that runs on all our targets without a second toolchain**. That is why we take over the Kotlin version of Adhan ([Prayer time libraries](Azan/linker_Azan_Libraries.md)).

**Do use them as witnesses.** A calculation that three implementations in three languages agree on is much safer than one that only we have checked:

- adhan-js and adhan-swift are the same algorithm by the same authors, so they check our port for mistakes of **translation**, not of astronomy.
- Aladhan is a different implementation and the official timetables are the ground truth, both already used in the [accuracy test](Azan/accuracy_Test.md).
- salah (Rust) is a third, independent port. Running it on the same grid would be a cheap extra witness; not done yet.

## Tasks

- [ ] Run adhan-js (Node) and salah (Rust) on the grid of `Code/Development/Prayer_Check` once our own port exists, and write the three-way comparison in the [accuracy test](Azan/accuracy_Test.md). Only worth the time if our port differs from Adhan-Kotlin anywhere.
- [ ] Look again at the bridges when something appears that is **not math and not small**: a large dataset with its own query code, say, or a library with no Kotlin version. Not before.
