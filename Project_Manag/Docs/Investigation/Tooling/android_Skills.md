# Investigation: Android skills

*The `android/skills` repository from Google: 25 skills that teach an agent how to do specific Android jobs. This is the skills repo, not the tool: the `android` binary is judged in [Android CLI](android_Cli.md).*

**Verdict: keep one, shelve the rest with a trigger each.** `android-cli` is installed and tracked. The other 24 are real, well written and Apache-2.0, but they target native Android projects (Jetpack, Wear, TV, XR, Play services), and our UI lives in shared Compose Multiplatform code. Installing all of them would put 25 descriptions into every session for nothing. Each one below has the moment at which it becomes worth installing.

Cloned on 2026-10-08 to `Repos/android-skills` at "Bump plugin version to v1.0.13" (2026-09-25), listed in [External reference repos](../../Setup/repos_List.md). The skill texts stay in that clone and in `.agents/skills/`. They are not copied into these docs.

## Decision table

| Skill | What it does | For us |
| --- | --- | --- |
| `android-cli` | Manual for the `android` tool | **Installed.** |
| `play-policy-insights` | Audits the app against Google Play policy with scripts | Install before the first Play release. Read its scripts first and run it sequentially (its "Mode B"). It delegates to sub-agents in "Mode A", which this project forbids. |
| `r8-analyzer` | Finds redundant or too broad R8 keep rules | Install when the first release build exists. It needs AGP 9.3 or newer for its standalone task (we have 9.3.3) and calls the module `:app`, ours is `:androidApp`. |
| `android-permissions-security`, `android-intent-security` | Manifest and IPC security review | Install before release, the manifest is tiny today. |
| `android-profiler` | Records and reads performance traces | Install if scrolling long surahs stutters. |
| `edge-to-edge` | Fixes insets and system bars in Compose | Install when the first real screens exist. `MainActivity` already calls `enableEdgeToEdge()` and the manifest has `adjustResize`, so the two basic steps are done. |
| `testing-setup` | Plans unit, UI and screenshot tests | Read when tests start. It asks whether a multiplatform app wants Koin or kotlin-inject, an owner decision, and it assumes Android-only testing libraries. |
| `adaptive` | Layouts for tablets, foldables, desktop | Possible later for tablets. Check which parts exist in Compose Multiplatform first. |
| `navigation-3`, `navigation-event` | Jetpack Navigation 3, predictive back | Android-only libraries. Our navigation choice must work on iOS too, so decide that first. |
| `styles` | Jetpack Compose Styles API | Android Jetpack artifact, same caveat. |
| `agp-9-upgrade` | Migrates a project to AGP 9 | **Not for us.** It says so itself: not for Kotlin Multiplatform. Our scaffold already uses the AGP 9 layout. |
| `migrate-xml-views-to-jetpack-compose` | XML to Compose | Not applicable, there are no XML views. |
| `play-billing-library-version-upgrade`, `engage-sdk-integration` | Play Billing, Play Engage | Not applicable unless the app sells something. |
| `camerax`, `media3-cast-integration` | Camera, Google Cast | Not applicable. |
| `appfunctions`, `ml-kit-genai-prompt-api` | On-device AI features | Not applicable. |
| `restore-credentials`, `verified-email` | Credential Manager flows | Not applicable, the app has no accounts. |
| `leanback-to-compose-tv-migration`, `wear-compose-m3`, `display-glasses-with-jetpack-compose-glimmer` | TV, Wear OS, XR glasses | Not applicable. |

## How to install one later

The owner's command works: `npx skills add https://github.com/android/skills --skill <name> -y --copy`. It copies the skill into `.agents/skills/` and writes a `skills-lock.json` entry.

**Watch out:** without `-a` the installer also wrote identical copies into `skills/`, `.crush/` and `.windsurf/` at the repo root, for agents this project does not use. They were removed on 2026-10-08 after a `diff` showed they were exact duplicates. After every install run `git status` and delete such folders. Passing `-a` to name the agent is untested here.

The CLI has its own installer for the same repo: `android skills add <id>`, `android skills list`, `android skills find <keyword>`. Not tried, because `npx skills` already records the lock entry we keep.

## Safety notes

- The installer prints "Review skills before use; they run with full agent permissions". The `android-cli` skill was read in full before use. It contains instructions only, no scripts.
- Several skills ship Python scripts (`r8-analyzer`, `play-policy-insights`, `android-profiler`). Read the scripts before the first run, the same rule as for any download.
- The skills call `android` commands, so the SDK path caveat in [Android CLI](android_Cli.md) applies to them too.
