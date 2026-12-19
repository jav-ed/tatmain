# Build a release

A successful build on `main` replaces the signed Android test APK and checksum in the public [Latest build pre-release](https://github.com/jav-ed/tatmain/releases/tag/latest-build). A numbered release starts as a **draft**. Only publish it with the owner's approval.

## The version

One place: `tatmain.version` in `gradle.properties`, as `major.minor.patch` (0.9.0 now; 0.x while the app is young). The build derives the version code from it (`major * 10000 + minor * 100 + patch`), so a higher version always has a higher code, which Android and the update check compare. Raise it in the commit that prepares a release; the script refuses a version that already has a release on GitHub.

## Prepare a numbered draft

```bash
just release-apk
```

It runs `Code/CI_CD/Steps/release_apk.sh` inside `fnox exec -c Code/Secrets/app_signing.toml`, so the key reaches only that process ([Signing key](signing.md)). Its values (the GitHub repository, our asset service, the certificate fingerprint, the assets folder, apksigner) are in `Code/CI_CD/Config/env.env`. The script:

1. Takes `origin/main` as GitHub has it, never the working tree, so a release is always the public code. Push first.
2. Needs the notes `Project_Manag/Docs/Release/Notes/<version>.md` in that commit (written for readers, in our voice).
3. Builds in a clean worktree under `Scratch/Release/` with the shared build lock (`/tmp/quran-gradle.lock`, the one of the app-skills builds), reading the Quran text, translations and fonts from the assets folder.
4. Checks the package, version name, version code and launcher against the release checkout with `Code/CI_CD/Steps/check_apk_identity.py` and aapt2 (2026-12-13). The launcher is read from the packaged manifest: exactly one entry enabled by default, since 2026-12-14 the alias of the chosen app icon, which `aapt2 badging` does not list (2026-12-18). Rejects APKs containing the retired Nastaleeq JSON even when the version matches (2026-12-14). Checks with apksigner that the APK carries our release key and no other.
5. Writes `tatmain-<version>.apk` and its `.sha256` to `Scratch/Release/Out/` and creates the draft release `v<version>` with both.

A release build without the key in its environment stops at `preReleaseBuild` and names what is missing.

## Publishing a draft

Numbered drafts are private. Check the [release requirements](../../Live_Working/open_Issues.md) and review any new files or permissions before publishing.

- each text, translation and font the APK carries has a yes for public bundling in the Quran_Resources register;
- our asset service has its public path (Quran_Resources, `Project_Manag/Docs/Decisions/object_Access.md`, "Before the public launch"), and `TATMAIN_ASSET_ORIGIN` names it;
- the application id is `com.javedab.tatmain`.

A successful development build updates `latest-build` and leaves any existing numbered draft untouched. Before publication compare the draft target and assets with the reviewed commit. When a draft is stale, save its files and metadata, then replace the target, notes, APK and checksum together while it is still private. A signed APK from the successful workflow for that exact commit can be reused. Give it the numbered filename and regenerate the checksum line for that filename.

Run `Code/CI_CD/Steps/verify_release.sh draft` from the reviewed checkout. This checks the commit, APK checksum, signing certificate, package, version and launcher without installing anything. Reserve a fresh installation for first launch or changes to onboarding, signing, storage or delivery.

With the owner's approval, publish with `gh release edit v<version> --repo jav-ed/tatmain --draft=false --prerelease=false --latest`. Run `Code/CI_CD/Steps/verify_release.sh latest` to verify the published files and the tag used by the README. Never promote the rolling `latest-build` tag in place.

## When GitHub builds the APK

The [APK workflow](../../../.github/workflows/build_apk.yml) checks the files changed by a push to `main`. One included file is enough to start a build. A README change pushed alongside Kotlin code still builds.

| Files changed on `main` | Result |
| --- | --- |
| [App settings](../Setup/App_Skills/app_skills.toml), anything in `Project_Manag/Docs/Release/Notes/`, or packaged assets and resources, including Markdown | Always build |
| Other Markdown, README artwork under `.github/assets/`, issue templates, `LICENSE`, `LICENSES/`, `NOTICE`, or other files in `Project_Manag/Docs/` and `Project_Manag/Live_Working/` | Skip if the entire push is in this group |
| App code, shaders, Gradle files, release scripts, workflow changes or any other path | Build |

Keep the exceptions **after** the exclusions in `push.paths`. Gradle and the APK identity check read the settings file. The release script looks for the version’s notes when creating a numbered draft. If a new build input lives in an excluded folder, include it explicitly.

A documentation-only push can leave `main` ahead of `latest-build`. To build the current commit on demand, use **Actions → Build the APK → Run workflow** on `main`. Use the same control if a large push hits [GitHub’s path filter limits](https://docs.github.com/en/actions/reference/workflows-and-actions/workflow-syntax#git-diff-comparisons) and a needed run is missing.

The signed `tatmain-<version>-<commit>.apk` and checksum replace the previous development files. The [latest numbered release](https://github.com/jav-ed/tatmain/releases/latest) keeps its tag, APK and **Latest** label. If the version has notes and no existing release or draft, the workflow creates a private numbered draft.

## Runner

- **Where it runs:** on javPc, by a GitHub runner of our own (`javpc-tatmain`, label `tatmain-apk`), because only javPc holds Quran_Resources and the signing key. GitHub's own machines cannot build the app. The workflow is `.github/workflows/build_apk.yml`; it calls `Code/CI_CD/Steps/push_build.sh`, which runs `release_apk.sh latest` inside fnox with the key file of the owner's checkout (`TATMAIN_SIGNING_CONFIG` in `env.env`). One build at a time, under the shared build lock.
- **When javPc is off,** the job waits on GitHub and runs when the PC is back. The Actions tab of the repository shows each run.
- **Strangers' code never runs on javPc:** the workflow has no pull request trigger, and the repository requires the owner's approval before any outside contributor's workflow runs (Settings, Actions, "Require approval for all external contributors").
- **The runner:** installed in `/home/jav/Progs/actions-runner-tatmain` (GitHub's official runner, checksum checked), run by the user service `tatmain-runner` that starts at login: `systemctl --user status|stop|start tatmain-runner`, its log in `journalctl --user -u tatmain-runner`. Its environment is in `.env` and `.path` there (the fnox key file, Java, the Android SDK, the tools' folders). To update it, download the new release, stop the service, unpack over it and start it again. To remove it: stop the service, `./config.sh remove --token <token from the repository's runner settings>`, delete the folder and the unit.
- Woodpecker was the earlier plan and is dropped: with the code on GitHub it needed a copy on Forgejo for the same result (owner, 2026-12-18).
