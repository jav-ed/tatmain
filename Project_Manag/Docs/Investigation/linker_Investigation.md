# Investigation

*Write-ups of tools, repos and ideas the owner asked us to check before adopting them. Each write-up ends in a verdict (keep, shelve, drop) so nobody repeats the check. Findings that become a standing rule move to Decisions, and how-to steps that work move to Setup. This folder only keeps the evidence and the verdict.*

The rule for everything in here: one fact lives in one place. A write-up links to the skill or the repo it judges and never copies its text. When two write-ups touch the same fact, the one that owns it is named in the other.

The long evidence behind a design decision of our own screens (a measurement, findings over many screens) lives here too, in a folder named for what it is about. The design page keeps the verdict, the versions dropped and the rules, and links here, so the folders outside this one hold only what a reader needs later and no protocol of checks.

## Tooling

- [Running and caching the tests](Tooling/Test_Caching/linker_Test_Caching.md): Gradle cache correctness and timings against Moon and Nx, external asset inputs, headless test costs, isolated experiments and RAM limits. Read it before changing the test runner or trusting a cached pass.

- [Device workflows](Tooling/device_Workflows.md) covers the proposed division of work between Android CLI, app-skills and mobile quality, including safe targets, phone updates and launcher proof.
- [Android CLI](Tooling/android_Cli.md): the `android` command from Google (install and launch an APK, annotated screenshots, on-screen layout as JSON, offline Android docs search). Verdict keep, tested against our emulator. Read it for the SDK path pitfall on this machine and the `layout --full` detail for Compose screens.
- [refac on Kotlin Multiplatform](Tooling/refac_Kotlin_Multiplatform.md): hand-over for the maintainers of `refac`. A batch of six Kotlin moves works in one call on this project (1 min 47 s), but the moved files lost the import of the one overloaded function of their old package so the module did not compile, and the tool reformatted a line and dropped an unused import it was not asked to touch. Evidence, the likely cause, proposed fixes, a script and a list of cases still to test.
- [Argent](Tooling/argent.md): Software Mansion's toolkit for driving iOS and Android devices (taps, screenshots, recorded UI flows, screenshot diffs). Tested on the phone from Linux, works without MCP. Verdict shelve for Android (the Android CLI covers it), adopt when a Mac makes iOS testing possible. Read it for the side effects it has on a phone and the cleanup, and before installing it.
- [UI test tools](Tooling/ui_Test_Tools.md): Maestro (YAML end-to-end flows, Android, iOS and web), UI Automator, Appium, screenshot-test libraries and cloud device farms, against the layers we already have (JVM flow tests, the offscreen driver, `device.py`). Verdict shelve with four triggers; Maestro cannot open the notification shade, UI Automator can. Read it before adding any end-to-end or device test tool.
- [iOS from Linux](Tooling/ios_From_Linux.md): how to build, sign, install on the iPhone and publish the iOS app without a Mac (omarchy-apple-dev links our Compose Multiplatform app on Linux; GitHub Actions macOS runners as fallback), what the Apple Developer Program needs, and why iOS has no APK-like route for us (EU Web Distribution only for qualifying organizations). Read it before setting up any iOS build.
- [Android skills](Tooling/android_Skills.md): the `android/skills` repo with its 25 skills, one decision per skill (installed, install at a named moment, or not for us), and how to install one without the installer scattering copies into other agents' folders. Read it before adding any Android skill.

## Performance

- [Performance](Performance/linker_Performance.md): asked on 2026-11-06 after the ayah scrubber: is our code written in a performant way, and should Rust take over? The tools (the timing of a move of a finger on the seek bar, the Compose compiler's reports, the frame counters of the phone), the cost of one move on the scrubber and the changes that cut it by a third, and the review of the rest with the verdict: the app is Kotlin, the cost found was repeated work and garbage, and what is still unmeasured is listed, not guessed. Read it before measuring anything, before changing the seek bar, the lens or the page of the player sheet, and before proposing a rewrite or another language for speed.

## Recitations

- [Recitation sources](Recitation_Sources/linker_Recitation_Sources.md): the rule that MP3Quran gives the audio and QUD the times, and what it means for our 91 voices (75 work, up to 2,188 of 2,761 gaps could close); whether QUD's other sites hold the same recording, found without downloading audio; and the list of all limitations. Read it before adding a voice, a source or a feature on ayah times.
- [Recitation audio issues](Recitation_Audio_Issues/linker_Recitation_Audio_Issues.md): faults in the sound of the recordings rather than their times: an A'udhu Billah or Bismillah recorded apart and joined in front of a surah, found by a script (proven on Ahmad Al Nufais: 18 of 114 surahs, other voices open), and why no AI noise remover touches a recitation (it fades held sounds). Read it before checking a voice's sound or deciding what the player does with such an opening.

## Storage

- Keeping our assets in sync with g12 (Quran_Resources, `Project_Manag/Docs/Investigation/Asset_Sync/linker_Asset_Sync.md`): what we want from a sync and a tracking method (hashes in git, big files outside git, links as pointers, only the difference sent, changes reported, the hash list cut into many small files), compared across our own hash-and-link method, rustic, Lore and today's bundle copy. Both trials are run (our own method and rustic, each on 6,303 files locally and to g12) and rsync's `--link-dest` is probed. The owner chose our own method on 2026-10-31; the manifest is built as a tree of small files (layout (Quran_Resources, `Project_Manag/Docs/Investigation/Asset_Sync/manifest_Layout.md`)). Still waiting for the owner: the home of the manifest and the start of the archive of the originals on g12; `--link-dest` for the publication can wait until releases grow. Read it before changing how files move to g12 or how the originals are tracked.

- [Search engines and embeddings](Search/linker_Search.md): the owner's 2026-10-25 investigation for N5: CPU-only local trials of Hindsight, OpenViking and Needle 3, comparison with Meilisearch and native lexical/vector retrieval, mobile versus server/Caddy delivery, and the boundaries that keep imported text exact.

- [Where the reader's own data is stored](database_Options.md): typed DataStore documents, SQLDelight, Room for Kotlin Multiplatform, plain `androidx.sqlite`, with Realm and Exposed ruled out, each with its pros, cons, licence, current version and the open GitHub issues that matter for our toolchain (AGP 9, KSP, iOS). The recommendation: typed documents for notes, highlights, collections, goals and backup now, a SQL database (lean SQLDelight) with the first feature that needs queries at scale. Read it before adding a storage library or choosing where notes and highlights live.

## UI assets and helpers

- [UI assets and helpers](Ui_Assets/linker_Ui_Assets.md): can we use Lucide icons, animated icons, Motion JS, Lottie, blur and the rest? Every option compared with its pros, cons, licence, current state and GitHub issues, ending in the choice (Lucide through our own converter, Compose's own animation, the rest shelved or dropped). The standing rule is [UI helpers](../Decisions/ui_Helpers.md). Read it before adding any icon, animation or effect library.

- [The web adhan scenes on the phone](Ui_Assets/Animation/Web_Scenes/linker_Web_Scenes.md): asked on 2026-12-17 why the adhan player of Tatmain_Web looks better and whether Three.js can be reused. The beauty is our own GLSL shaders, not Three.js, and Compose Canvas cannot light the painting per pixel. Six options (shaders in Compose, the same GLSL on a GL surface, Three.js in a WebView, video loops, a 3D engine, better Canvas). The prototype on the phone proved the GL surface: the website's picture, unchanged, at half the cost of Three.js in a WebView. Read it before changing how the adhan scenes are drawn.

## Readability of our own screens

- [The contrast of small text](Readability/small_Text_Contrast.md): the first measurement of every theme and colour role against the WCAG limits, taken before the second gold existed: the gold that failed as the letters of the labels in the four light themes and the Contrast theme, the lighter start of the deep card as the worst place, the outline of a field at 1.3. The design record with the versions drawn and the rules is [the contrast of small text](../Design/Navigation/theme_Contrast.md). Read it for the numbers behind the roles `ornamentText`, `edge` and `heroQuiet`; `theme_contrast.py` prints today's table.
- [Large text and right to left](Readability/large_Text_And_Rtl.md): what the daily screens did at twice the text size and mirrored, picture by picture: names broken letter by letter, a time between its digits, glue inside a word, arrows that did not turn round, an English sentence with its period on the wrong end. The rules and the gotchas that came out of it are in the design record, [large text and right to left](../Design/Navigation/large_Text_And_Rtl.md). Read it for why a rule of the cap, the glue or the mirrored icons exists.

## Downloads

- [Audio timing from known text](Audio_Timing/linker_Audio_Timing.md): Assabile's permission gate, Cloudflare versus Colab/Lightning compute, and the real Whisper turbo pilot with 18/19 exact source anchors. The working API workflow has its own Setup page; acoustic accuracy and app adoption remain unproven. Also the full Al-Ma'idah run and the speaker consistency check, which found that this recording changes sound at three ayahs.

- [Rust delivery under our control](Rust_Delivery/linker_Rust_Delivery.md): optional native milli packs while Kotlin remains default, source-owned hosting/GitHub, authenticated app-private loading, offline restart proof, and APK/Wasm/TUF alternatives. Read before choosing a module installer or extending the asset downloader into executable-code delivery.

- [Downloads for the reader](Downloads/linker_Downloads.md): the requirements the owner gave on 2026-10-10 (download from the original source, hash check, thanks and du'a for the provider, licence shown, processing in the background with saved state and resume, an asset center, high polish animation, the Bismillah on every loading banner, reusable for every kind of asset) and every option for each part, rated, ending in the choice (Ktor behind our own interface, tracked catalogs from the manifests, the disk as the truth, a hub with lists per kind, Compose's own animation). Read it before writing or changing any download, any loading banner, or before adding a kind of asset.

## Speech generation

- [Text to speech (TTS)](Tts/linker_Tts.md): speech made from text, in its own folder since 2026-10-29. First topic is English audio for the translations: a TTS voice reads an imported translation ayah by ayah (paused by the owner on 2026-10-29; the first clips and a fully open route with Kokoro are kept as the record). Separate from Audio timing.
- [Local LFM3 speech samples](lfm3_Speech.md): the owner's small local Arabic, German and English TTS comparison using ordinary authored text, the existing original-weight CPU runtime, complete token/waveform retention and playable samples. Separate from Quran recitation and ayah timing; speech quality needs listening review.

## Libraries for the prayer times and the calendar

- [Libraries for the prayer times and the calendar](Libraries/linker_Libraries.md): asked on 2026-10-11 before building Azan and the Islamic calendar. The answer in one table: Adhan (MIT) is right to the minute against Aladhan and official timetables and **we take its code over** into our own `core/prayer` instead of depending on it; for the calendar no library fits, the tabular calendars are arithmetic and Umm al-Qura is a table whose range **1420 to 1450 AH is confirmed by two independent sources**; JavaScript, Rust and Swift libraries are witnesses, not parts. Each sub-folder ends with its own task list. The standing rule is [Prayer and calendar code](../Decisions/prayer_And_Calendar_Code.md). Read it before adding a library for times, dates or the calendar.
