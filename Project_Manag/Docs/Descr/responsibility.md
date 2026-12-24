# Descr: What this repo is responsible for

Quran_Code is Tatmain, the app: Kotlin Multiplatform for Android and iOS, with its code, screens, design, features, prayer times and calendar, the docs about them, the build, the tests and the agent skills. The whole family of repositories, one line each, is in [the repos of this project](project_Repos.md).

## This repository

- The reader, search, player, personal tools and every other feature: [Features](Features/linker_Features.md), [Design](../Design/linker_Design.md).
- Prayer times, the call to prayer, the calendar and the duas section as app features: [Azan](../Azan/linker_Azan.md), [Calendar](../Calendar/linker_Calendar.md), [Duas](../Dua/linker_Dua.md).
- The app side of downloads: the catalogues of addresses, the installer that asks, downloads and checks on the phone, the thanks and credits screens: [Downloads (architecture)](../Architecture/downloads.md), [Downloads (decision)](../Decisions/downloads.md), [Thanks](../Thanks/linker_Thanks.md).
- The app's own releases: GitHub and the Play Store, the signing key, the version number and how a reader hears of an update: [Release](../Release/linker_Release.md). How people hear of the app: [Outreach](../Outreach/linker_Outreach.md).
- The app's name, icon and voice: [Brand](../Brand/linker_Brand.md). The one support address: [Contact](../Contact/linker_Contact.md).
- Build, tests, device checks and the agent skills: [Setup](../Setup/linker_Setup.md).

## Quran_Resources

The media of the app and their licences. Start at its `Project_Manag/Docs/doc_Start.md`.

It owns source permissions, Tatmain’s [resource selections](../Assets/linker_Assets.md), the export and the decision about which files receive hashes. See Quran_Resources (`Project_Manag/Docs/Decisions/hash_Policy.md`).

- **The publication.** Quran_Resources (`Project_Manag/Docs/Delivery/linker_Delivery.md`) owns the Tatmain-specific export and signing workflow. Check the app’s pinned addresses and local fixtures against a changed export. `hosting.publication_code` in `app_skills.toml` points to its publication writer.

- **What the app may show and fetch.** The register there says what is allowed; the app's catalogues of addresses here follow it. Check the register before adding a source to a catalogue.

- **The letters.** Every message to a provider, reciter or maker, its answer and what we said we would inshallah do are kept there: Quran_Resources (`Project_Manag/Docs/External/Communication/linker_Communication.md`). When an answer allows, limits or takes back something, the code and the credits here follow the same day. Before the public launch, check its `our_Word.md`: these people wait for the link of the app. What readers write to us stays here ([Contact](../Contact/linker_Contact.md)).

## Auxiliary_Tools

The local CLI reads the adhan drafts through Quran_Resources. The validator uses this app's catalogue and imported wording. The app owns playback and highlighting. Its build does not depend on the CLI.

From the root of Auxiliary_Tools run `just adhan --help` for queries. The examples live in Auxiliary_Tools (`Project_Manag/Docs/Descr/adhan_Cli.md`).

## Hosting

Hosting (`Project_Manag/Docs/Architecture/file_Verification.md`) owns the shared SHA-256 explanation, including how signatures, byte counts and cache names differ. Its `Project_Manag/Docs/Architecture/static_Publication.md` owns the shared publication checks and Brotli tools.

- **The phone.** [Asset hosting](../Setup/asset_Hosting.md#where-the-app-gets-the-expected-bytes) covers where this app gets each expected hash and what it checks before installation.
- **The shared format.** Check the [local Brotli review](../Setup/asset_Hosting.md#local-brotli-review) when Hosting changes the catalogue or compressed file format. Resolve [Hosting and other shortcuts](../Setup/internal_Repo_Paths.md) on the current machine.

## Tatmain_Web

The website of Tatmain (Astro). Start at its `Project_Manag/Docs/doc_Start.md`.

It owns the pages, their words, the drawn screens and the motion, and its own contact page with its reasons (its `Project_Manag/Docs/Decisions/contact.md`).

- **Claims, palettes, icon, month names.** It reads the feature catalogue, the palettes (`AppTheme.kt`), the icon's numbers (`make_icons.py`) and the Hijri month names (`HijriDate.kt`) from here, so a change to one of them is copied there; each of its files names its source here.
- **Prayer times.** Its prayer page holds a TypeScript copy of `core/prayer` (model, solar, times and the schedule's rules) and of the city list (`composeResources/files/places/cities.tsv`), proven by a test that runs this repo's own Kotlin: after a change to either, run `Code/Development/Prayer/Fixtures/make_Fixtures.py` and `bun test` there (its `Project_Manag/Docs/Setup/prayer_Times.md`).
- **Reciters.** Its reciters page holds a copy of the app's voices, made by its `Code/Development/Reciters/reciters.py` from `Reciter.kt` and the selections here (its `Project_Manag/Docs/Setup/reciters.md`).
- **Where to get the app.** The site links to the app's GitHub release, and later to the Play Store; the channels and their order are owned [here](../Release/channels.md). When a channel opens or moves, the site's link follows.
- **"Tatmain is still young" and writing to us.** The site and the app both say the app is early and both offer a letter to the one address. The app's note and its letter are designed here (the early-version note in the design work, [Contact](../Contact/linker_Contact.md)); keep the two in the same words, and the site's later GitHub issue templates (its contact decision) ask what the app's letter asks: what happened, the app version and the Android version.
- **Outreach.** Posts about the app point to the site's landing page ([Outreach](../Outreach/linker_Outreach.md)).

## Web_Runtime

The Caddy configuration, DNS and TLS on g12, with the public route of the hosted files (`/objects/` on `tatmain.javedab.com`, no password since 2026-12-18). Start at its `Project_Manag/Docs/doc_Start.md`. The host `tatmain.javedab.com` (the Tatmain website and the app's files) is written there.

## Quran_Provider_Copies

A plain folder, not a repository: working copies of what other providers serve (recitations, translations readers download, files held for study), not hashed. Its README says what it holds. The build reads it through the property `quran.providerCopies.dir`.

## Writing a fact that touches two repositories

Some pages here still belong to Quran_Resources and are moving out in batches ([open issues](../../Live_Working/open_Issues.md)). When a fact seems to belong in two places, write it in the repository that owns it according to this page, and leave one sentence and a pointer by the shortcut name in the other. The names resolve in [internal repo paths](../Setup/internal_Repo_Paths.md).
