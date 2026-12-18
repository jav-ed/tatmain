# Setup: External Reference Repos

Third-party or external repos cloned locally for source-code or documentation reference. The clones live in `/Repos/` at the repo root, which is fully gitignored. This file lives under `Project_Manag/Docs/Setup/` so it stays under git, and is the source of truth for what should be present in `/Repos/`. To repopulate on a fresh machine, run the clone commands below.

First-party repos do not belong here. Track those in [Internal repo paths](internal_Repo_Paths.md).

Convention: every clone uses `git clone --depth 1` and lands inside `/Repos/`. The full rules are in `.agents/skills/doc-start/Tooling/repos_Convention.md`.

## Repos

- **omarchy-apple-dev**: the toolkit that builds, signs, installs and uploads our iOS app from Linux with no Mac (xtool, the Swift SDK made from Xcode.xip, `kmp/build-app.sh` for the Kotlin framework). Used as a tool, not only read: `install-toolchain.sh` builds into `~/.local` and `~/.cache` from this checkout, so keep it in place. Cloned 2026-12-17 at `7ca1530` under MIT. See [iOS setup](Ios/linker_Ios.md).
  - URL: https://github.com/joshuaswarren/omarchy-apple-dev
  - Clone: `git clone --depth 1 https://github.com/joshuaswarren/omarchy-apple-dev.git Repos/omarchy-apple-dev`

- **RikkaUi**: source reference for theme presets, tab selection, button variants and slider interaction. Reviewed 2026-12-14 at `43ac1bcb2534a3f292a652cdaf3754b476350bc0` under Apache-2.0. See [Control libraries](../Investigation/Ui_Assets/control_Libraries.md).
  - URL: https://github.com/rainxchzed/RikkaUi
  - Clone: `git clone --depth 1 --single-branch https://github.com/rainxchzed/RikkaUi.git Repos/RikkaUi`

- **lfm3-audio**: pinned upstream Hugging Face source/configuration for the local ASR audit, checked 2026-10-28 at `9d49701c372d6011d900f6abb40c6b296fb706dd`, custom LFM Open License v1.0. The source-only clone was removed on the owner's 2026-10-28 request; the clone command remains provenance, not authorization to reacquire. [Configuration audit](../Investigation/Audio_Timing/liquid_Lfm3.md#configuration-audit-after-the-owners-challenge).
  - URL: https://huggingface.co/LiquidAI/LFM3-Audio-2B
  - Clone: `GIT_LFS_SKIP_SMUDGE=1 git clone --depth 1 --filter=blob:none --no-checkout https://huggingface.co/LiquidAI/LFM3-Audio-2B Repos/lfm3-audio`, then select source/config files with `git sparse-checkout set --no-cone`, fetch the explicit pinned revision with `git fetch --depth 1 origin REVISION` if needed, and use `GIT_LFS_SKIP_SMUDGE=1 git checkout --detach REVISION`. Never check out LFS weights implicitly.

- **llama.cpp**: source reference for the local LFM3 audio comparison, checked 2026-10-28 at tag `b11960`, commit `8642541b255bfb5dc39cd351a178be09013a55d6`, MIT. Sparse `common/`, `tools/mtmd/` and later `tools/tts/` explain supported CLI flags and native output handling. The clean clone and release runtime were removed on the owner's 2026-10-28 request; the clone command remains a provenance record, not authorization to reacquire. [LFM3 comparison](../Investigation/Audio_Timing/liquid_Lfm3.md).
  - URL: https://github.com/ggml-org/llama.cpp
  - Clone: `git clone --depth 1 --single-branch --branch b11960 --filter=blob:none --sparse https://github.com/ggml-org/llama.cpp.git Repos/llama.cpp`, then `git -C Repos/llama.cpp sparse-checkout set common tools/mtmd tools/tts`

- **silero-vad**: CPU-only voice-activity diagnostic for the Al-Ma'idah timing investigation, checked 2026-10-27 at `066409f3d9db45a30d21dfcbf9147826ffdd7052`, MIT. The sparse reference includes the unchanged ONNX model and upstream state/context contract; no app dependency or recording modification is selected. [Window pilot](../Investigation/Audio_Timing/maidah_Window_Pilot.md).
  - URL: https://github.com/snakers4/silero-vad
  - Clone: `git clone --depth 1 --filter=blob:none --sparse https://github.com/snakers4/silero-vad.git Repos/silero-vad`, then `git -C Repos/silero-vad sparse-checkout set src/silero_vad`

- **brotli**: Google's Java decoder source for the isolated Android codec comparison, checked 2026-10-27 at tag `v1.2.0`, commit `028fb5a23661f123017c060daa546b55cf4bde29`, MIT. The comparison compiles only unchanged non-test decoder sources to Java 8; it does not bundle the upstream native wrapper or alter the app. Android codec comparison (Quran_Resources, `Project_Manag/Docs/Investigation/Compression/Codecs/linker_Codecs.md`).
  - URL: https://github.com/google/brotli
  - Clone: `git clone --depth 1 --single-branch --branch v1.2.0 --filter=blob:none https://github.com/google/brotli.git Repos/brotli`

- **meilisearch, openviking and needle (removed 2026-11-18)**: the search comparison and the offline milli prototype used clones here. The shared clones at their latest state now live in `Installations` (`Repos/Search/`: `meilisearch`, `openviking`, `hindsight`, `cactus`; commits in its `Project_Manag/Docs/Setup/repos_List.md`, map of all studies in its `Project_Manag/Docs/Investigation/Search/engine_Candidates.md`). Needle 3 moved from `cactus-compute/needle` to `cactus-compute/cactus`, so the old repository is only a pointer.
  - Milli prototype pin: it builds only against Meilisearch `731937cf5231e3e9ebbb858b94f65f9469b0f494` (workspace 1.55.0, checked 2026-10-27), not against the latest state. Before a build recreate the pinned clone here: `git clone --depth 1 https://github.com/meilisearch/meilisearch Repos/meilisearch`, then `git -C Repos/meilisearch fetch --depth 1 origin 731937cf5231e3e9ebbb858b94f65f9469b0f494` and `git -C Repos/meilisearch checkout --detach FETCH_HEAD`. Source and build provenance: [Offline milli prototype](../Investigation/Search/milli_Prototype.md).
  - Comparison revisions of 2026-10-25, for repeating it: OpenViking `4ab22a4923452362b60aef2826c2083ce36168d2` (AGPL-3.0; the runtime pins the published wheel `0.5.2`), Needle SDK `b4fc11b04f1852888d375c8c6dfbaca44572d014` (Apache-2.0), Hindsight `d863f78aa24408583d69bbc32203649fc6fc230a`. See [Search investigation](../Investigation/Search/linker_Search.md).

- **moon**: source and docs for the test-caching investigation, including system-task inputs, environment hashing and output restoration. Shallow sparse reference clone checked 2026-10-21, pinned to `v2.5.3` (`ec132a7`) to match the installed CLI. Read the investigation before adopting it for Kotlin.
  - URL: https://github.com/moonrepo/moon
  - Clone: `git clone --depth 1 --branch v2.5.3 --filter=blob:none --sparse https://github.com/moonrepo/moon Repos/moon`, then `git -C Repos/moon sparse-checkout set website/docs docs`

- **nx**: Gradle plugin source and official docs for checking inferred inputs, outputs, cache behaviour and Kotlin Multiplatform compatibility. Shallow sparse reference clone checked 2026-10-21, pinned to `23.3.0` (`2b305ee85b8db033e4ab998f31282cbff66ac2a8`); no shared Nx installation is made by this investigation.
  - URL: https://github.com/nrwl/nx
  - Clone: `git clone --depth 1 --branch 23.3.0 --filter=blob:none --sparse https://github.com/nrwl/nx Repos/nx`, then `git -C Repos/nx sparse-checkout set packages/gradle astro-docs/src/content/docs`

- **compose-multiplatform**: source code and documentation reference for Compose Multiplatform. Useful parts: `examples/` (chat, imageviewer, nav_cupcake and more, each a complete Android + iOS + desktop project), `gradle-plugins/` (the Gradle plugin source), `docs/`, and `CHANGELOG.md` for version-by-version changes. Shallow clone is about 110 MB. Cloned on 2026-10-08 at the commit "Migrate CodeViewer sample to Kotlin Toolchain (#5743)", when 1.12.1 was the latest stable release.
  - URL: https://github.com/JetBrains/compose-multiplatform
  - Clone: `git clone --depth 1 https://github.com/JetBrains/compose-multiplatform Repos/compose-multiplatform`

- **kotlin-multiplatform-dev-docs**: the Markdown source of JetBrains' official Kotlin Multiplatform and Compose Multiplatform documentation (the pages behind kotlinlang.org/docs/multiplatform and jetbrains.com/help/kotlin-multiplatform-dev). Use it to grep exact setup steps, project structure, AGP migration notes, iOS integration, publishing and compatibility tables without network calls. Shallow clone is about 140 MB, mostly images. Cloned on 2026-10-08 at "feat: add 2.4.21 release details (#791)".
  - URL: https://github.com/JetBrains/kotlin-multiplatform-dev-docs
  - Clone: `git clone --depth 1 https://github.com/JetBrains/kotlin-multiplatform-dev-docs Repos/kotlin-multiplatform-dev-docs`

- **KMP-App-Template**: JetBrains' official template for a Kotlin Multiplatform app with a shared Compose interface for Android, iOS, desktop and web. Our `iosApp/` and the module layout started from it. Shallow clone is about 3 MB. Cloned on 2026-10-08 (last pushed upstream 2026-09-18). It is Apache-2.0, so files carried over need an attribution note before the repo goes public, see [Repo license](../Decisions/repo_License.md).
  - URL: https://github.com/Kotlin/KMP-App-Template
  - Clone: `git clone --depth 1 https://github.com/Kotlin/KMP-App-Template Repos/KMP-App-Template`

- **android-skills**: Google's `android/skills` repository, 25 agent skills for Android jobs plus the `android-cli` manual. Cloned to read the skills before installing any of them, the verdicts are in [Android skills](../Investigation/Tooling/android_Skills.md). Shallow clone is about 6 MB. Cloned on 2026-10-08 at "Bump plugin version to v1.0.13" (2026-09-25), Apache-2.0.
  - URL: https://github.com/android/skills
  - Clone: `git clone --depth 1 https://github.com/android/skills Repos/android-skills`

- **argent**: Software Mansion's toolkit that lets an agent drive iOS simulators, iPhones, Android devices and more (77 tools, 18 skills). Cloned to read its skills and docs, the verdict is in [Argent](../Investigation/Tooling/argent.md). Apache-2.0 source, with closed-source binaries that are not in the clone. A normal shallow clone crawled because of videos, so this one is sparse and skips `assets/` and `packages/docs/static/`: about 23 MB. Cloned on 2026-10-08 at "feat(ios-device): pass launch arguments on a physical iPhone (#1281)".
  - URL: https://github.com/software-mansion/argent
  - Clone: `git clone --depth 1 --filter=blob:none --sparse https://github.com/software-mansion/argent Repos/argent && git -C Repos/argent sparse-checkout set --no-cone '/*' '!/assets/' '!/packages/docs/static/'`

- **lucide**: the Lucide icon set (ISC, MIT for the Feather-derived icons), only the `icons/` folder (1,877 SVG files with their tag files), the licence and the `lucide-static` package folder. Cloned on 2026-10-09 to count what the SVG files contain and to be the source for our icon converter, see [UI assets investigation](../Investigation/Ui_Assets/linker_Ui_Assets.md). Sparse clone, about 17 MB.
  - URL: https://github.com/lucide-icons/lucide
  - Clone: `git clone --depth 1 --filter=blob:none --sparse https://github.com/lucide-icons/lucide Repos/lucide && git -C Repos/lucide sparse-checkout set --no-cone '/icons/' '/LICENSE' '/README.md' '/packages/lucide-static/'`

## Deliberately not cloned

- **kotlin-web-site** (https://github.com/JetBrains/kotlin-web-site): the source of kotlinlang.org. Its full history is about 1.2 GB and most of it is unrelated to our work, so read the few pages we need online instead.

- **compose-multiplatform-template** (https://github.com/JetBrains/compose-multiplatform-template): archived since December 2023 and pinned to the Compose 1.5 era. Its layout and versions are out of date, so it must not be used as a starting point.

- **haze** (https://github.com/chrisbanes/haze): about 4 GB with history and media. `gh` was enough to read its README and issues.
- **Valkyrie** (https://github.com/ComposeGears/Valkyrie, about 108 MB) and **compottie** (https://github.com/alexzhirkevich/compottie, about 16 MB): read through `gh api` and `gh issue`, the verdicts are in [UI assets investigation](../Investigation/Ui_Assets/linker_Ui_Assets.md). Clone one only if a trial needs its source.

- **quranic-universal-library**: the source of QUL (Tarteel's Quranic Universal Library, a Rails app) and its developer documentation. Cloned on 2026-10-11 at the request of the owner, to read how the datasets are built and described without a login. Useful parts: `app/views/docs/markdown/` (the guides to every resource type: quran-script, fonts, recitations, translations, data model, downloading data, FAQ), `app/models/` (`word.rb`, `token.rb`: which script column is which text, for example `text_indopak`, `text_indopak_nastaleeq`, `text_digital_khatt_indopak`), `public/compare-font.html` and the script comparison tool. The repository is MIT for its code. It holds **no data licence**: the only line about it is the FAQ answer "check repository license terms and dataset-specific licensing details". The data itself is not in the repo, it comes through the downloads behind the login. Shallow clone about 31 MB (14 MB of files).
  - URL: https://github.com/TarteelAI/quranic-universal-library
  - Clone: `git clone --depth 1 https://github.com/TarteelAI/quranic-universal-library Repos/quranic-universal-library`

## Prayer time and calendar libraries (cloned 2026-10-11, owner's request)

Cloned shallow, to be read and for the checks in `Code/Development/Prayer_Check` and `Code/Development/Calendar_Check`. Verdicts and evidence: [Libraries](../Investigation/Libraries/linker_Libraries.md). None is code of ours; **LGPL, AGPL and unlicensed ones are read, never copied**.

- **adhan-kotlin** (MIT, 1.0 MB, commit `e23d143` of 2026-08-20): Adhan for Kotlin Multiplatform. Its `commonMain` is compiled unchanged by `Code/Development/Prayer_Check` and is what we take over. The `Shared/Times` test data has **no licence**: read, never copied into our repo.
  - Clone: `git clone --depth 1 https://github.com/batoulapps/adhan-kotlin Repos/adhan-kotlin`
- **Adhan-Kotlin-Multiplatform** (no licence, 0.8 MB, 2023-11-12): an abandoned Compose project holding Adhan files. Reference only.
  - Clone: `git clone --depth 1 https://github.com/Qiblah/Adhan-Kotlin-Multiplatform Repos/Adhan-Kotlin-Multiplatform`
- **Prayer-Times-KMM** (LICENSE says MIT, README says proprietary, 0.6 MB, 2025-11-26): a copy of Adhan. Dropped, kept to show the contradiction.
  - Clone: `git clone --depth 1 https://github.com/Alims-Repo/Prayer-Times-KMM Repos/Prayer-Times-KMM`
- **persian-calendar-praytimes** (LGPL-3.0, 0.5 MB, 2026-10-02): a Kotlin port of PrayTimes.js. Read only.
  - Clone: `git clone --depth 1 https://github.com/persian-calendar/praytimes Repos/persian-calendar-praytimes`
- **HijrahDateTime** (MIT, 6.1 MB, 2026-06-28): Kotlin Multiplatform Hijrah dates. Its Umm al-Qura table is compared by `Code/Development/Calendar_Check/compare_tables.py`.
  - Clone: `git clone --depth 1 https://github.com/abdulrahman-b0/HijrahDateTime Repos/HijrahDateTime`
- **HijriCalendar** (MIT, 4.7 MB, 2026-10-11): a Compose calendar widget on top of HijrahDateTime. Read only.
  - Clone: `git clone --depth 1 https://github.com/muazdev26/HijriCalendar Repos/HijriCalendar`
- **hijri-date-picker** (Apache-2.0, 1.8 MB, 2025-10-27), **SonicMuslimCalendar** (no licence, 2.2 MB, 2026-04-14) and **ummalqura-calendar** (MIT, 0.5 MB, 2021-05-01): read, dropped.
  - Clone: `git clone --depth 1 https://github.com/Helmy2/hijri-date-picker Repos/hijri-date-picker`, `git clone --depth 1 https://github.com/orbitalsonic/SonicMuslimCalendar Repos/SonicMuslimCalendar`, `git clone --depth 1 https://github.com/msarhan/ummalqura-calendar Repos/ummalqura-calendar`
- **Not cloned:** `metinkale38/prayer-times-android` (Apache-2.0, 220 MB, a Turkish prayer times app: read through `gh api` when we get to notifications and widgets), `rsktash/prayer-times` (its GitHub repository does not exist, the sources came from Maven Central), the Rust, JavaScript and Swift libraries of [Other languages](../Investigation/Libraries/other_Languages.md).
- **lore** (MIT, 43 MB, 2026-10-29): Epic Games' open source version control for large binary assets (Rust), cloned for the asset sync and tracking investigation, checked 2026-10-30 at `b8fc623d5b064e910012957c58dc6d3597c45b41` (workspace 0.12.1-nightly, pre-1.0). The docs under `docs/` (FAQ, architecture, how-to) are the reference. Read only.
  - URL: https://github.com/EpicGames/lore
  - Clone: `git clone --depth 1 https://github.com/EpicGames/lore.git Repos/lore`
- **rustic** (Apache-2.0, 5.6 MB, 2026-09-01): the restic-compatible backup tool (Rust), cloned for the same investigation, checked 2026-10-30 at `143d073f6039fcf29b64191ceb36c926744b6fe4` (0.11.4). Its user documentation is the separate `rustic-docs` repo below.
  - URL: https://github.com/rustic-rs/rustic
  - Clone: `git clone --depth 1 https://github.com/rustic-rs/rustic.git Repos/rustic`
- **rustic-docs** (MPL-2.0, 0.8 MB, 2026-08-15): the user documentation of rustic (backends, commands, comparison with restic), checked 2026-10-30 at `716e29d450d59318b6dd7bbe322f747c09fc8ca4`.
  - URL: https://github.com/rustic-rs/docs
  - Clone: `git clone --depth 1 https://github.com/rustic-rs/docs.git Repos/rustic-docs`
