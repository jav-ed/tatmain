# Setup: Internal Repo Paths

This file records first-party repo shortcut names and host-scoped full checkout paths. Use shortcut names in docs first, then resolve them here only when an absolute path matters.

Full paths can differ between hosts and clones. Before relying on a full path, run `hostname` and match it against the table heading below (the `remote-helper` skill describes the known hosts). The development machine reports `javPc`.

External or third-party reference clones do not belong here. Track those in [External reference repos](repos_List.md).

## Repo Shortcuts

| Shortcut | Full path on `javPc` | Use |
|---|---|---|
| `Quran_Code` | `/home/jav/Schreibtisch/Javed/0_Right_Sirat/1_Code/01_Projects/03_Apps/02_Quran/01_Quran_Code` | This repo: the Quran app (Kotlin Multiplatform with Compose Multiplatform, Android and iOS), its docs, and its agent skills. |
| `Hosting` | `/home/jav/Schreibtisch/Javed/0_Right_Sirat/1_Code/01_Projects/07_Infrastruc/06_Hosting` | Shared SHA-256 guidance, publication checks, compression tools and registry. |
| `Quran_Resources` | `/home/jav/Schreibtisch/Javed/0_Right_Sirat/1_Code/01_Projects/03_Apps/02_Quran/02_Quran_Resources` | A git repo since 2026-11-01 (docs, skills, scripts and lists are tracked; the media files stay outside git, read-only): the media of the app. Only what we host or make ourselves is hashed. The recitations and other providers' files live in `Quran_Provider_Copies` (next row). Start at its `Project_Manag/Docs/doc_Start.md`; who owns what: [the three repos](../Decisions/repo_Boundaries.md). Never serve the entire directory. |
| `Auxiliary_Tools` | `/home/jav/Schreibtisch/Javed/0_Right_Sirat/1_Code/01_Projects/03_Apps/02_Quran/06_Auxiliary_Tools` | Local command-line tools for Tatmain. Run `just <Auxiliary_Tools>/adhan --help` for adhan timing queries. |
| `Quran_Provider_Copies` | `/home/jav/Schreibtisch/Javed/0_Right_Sirat/1_Code/01_Projects/03_Apps/02_Quran/04_Quran_Provider_Copies` | Working copies of what other providers serve (recitations, translations readers download, files held for study). A plain folder, not a repo, not hashed; its README says what it is. Build property `quran.providerCopies.dir`. |
| `Tatmain_Web` | `/home/jav/Schreibtisch/Javed/0_Right_Sirat/1_Code/01_Projects/03_Apps/02_Quran/05_Tatmain_Web` | The website of Tatmain (Astro, since 2026-12-03). It presents the app and takes its claims, palettes, icon numbers and Hijri month names from here; each of its files names the source here. Start at its `Project_Manag/Docs/doc_Start.md`. |
| `Kids_Game_Code` | `/home/jav/Schreibtisch/Javed/0_Right_Sirat/1_Code/01_Projects/03_Apps/05_Games/02_Kids_Game/01_Kids_Game_Code` | Another app of ours; its image decisions (`Project_Manag/Docs/Decisions/image_Assets.md`) are the model for our photograph optimisation. Read-only for us. |
| `Rishta_Web` | `/home/jav/Schreibtisch/Javed/0_Right_Sirat/1_Code/01_Projects/05_Shadi/01_Rishta_Web` | The Rishta web site. Its landing page has the book whose cover generator (`src/Scripts/Astro_Frontmatter/Common/Ink/cover_Ornament.ts`) the Quran mark of this app is built from, see [the Quran mark](../Design/quran_Mark.md). |
| `Web_Runtime` | `/home/jav/Schreibtisch/Javed/0_Right_Sirat/1_Code/01_Projects/07_Infrastruc/10_Web_Runtime` | Caddy/DNS/TLS and the existing Tatmain preview gate; its explicit Fnox config supplies runtime-only preview access for delivery checks. |
| `Installations` | `/home/jav/Schreibtisch/Javed/0_Right_Sirat/1_Code/01_Projects/07_Infrastruc/01_Installations` | Shared service installation/maintenance research, including Meilisearch and Caddy, and the shared source clones of Meilisearch, OpenViking, Hindsight and Needle 3 (`Repos/Search/`). Its `Project_Manag/Docs/Investigation/Search/engine_Candidates.md` maps which repository holds which search study. |
| `Compressor` | `/home/jav/Schreibtisch/Javed/0_Right_Sirat/1_Code/01_Projects/07_Infrastruc/02_Web_Tools/02_Workfl_Comp/Compressor` | Shared Rust sidecar compressor; explicit native/data inputs and artifact reports, with the source-owned local binary reached through the `web-comp-tools` skill's path map. |
| `Unfair_Code` | `/home/jav/Schreibtisch/Javed/0_Right_Sirat/1_Code/01_Projects/03_Apps/05_Games/03_Unfair/01_Unfair_Code` | The Unfair game repository (called Ludo until 2026-10-27, `Ludo_Game` in earlier docs). Maintained Hindsight skills (`.agents/skills/hindsight-memory`), service scripts (`Tools/Workspace/Hindsight/`) and runtime state (`Local_State/Hindsight_Trial/`). The Hindsight source is the shared clone in `Installations`. |
| `Refac_Cli` | `/home/jav/Schreibtisch/Javed/0_Right_Sirat/1_Code/01_Projects/07_Infrastruc/03_AI_Tools/01_AI_Helper/01_Refac/Refac_Cli_Code` | The owner's refac tool. Its `LICENSE` (Islamic Software License, Copyleft, ISL-C 1.2) is the one this app takes when it goes public (owner, 2026-12-11). |
