# Build a release

Every build starts by hand, on one machine, with a `just` command. A push builds nothing.

| Command | What it does | Who sees the result |
| --- | --- | --- |
| `just phone-apk` | Builds the working tree, signed, committed or not | Nobody, it stays on the machine |
| `just test-apk` | Builds the pushed `main` and replaces the [Latest build pre-release](https://github.com/jav-ed/tatmain/releases/tag/latest-build) | Everybody, as a test version |
| `just release-apk` | Builds the pushed `main` as the numbered version | Nobody, it is a **draft** on GitHub |
| `just release-publish` | Checks the draft, makes it public and checks it again | Everybody |

`test-apk` and `release-publish` change what the public sees: run them only with the owner's approval.

## The building machine

`TATMAIN_BUILD_MACHINE` in [env.env](../../../Code/CI_CD/Config/env.env) names the one machine that builds, by its `hostname`. On any other machine the three building commands stop before they start anything and say where to go. `release-publish` builds nothing and may run anywhere the tools are.

- **Why one machine, started by hand (owner, 2026-12-24).** A push used to start the build on javPc by itself, through a GitHub runner. With a second person working there, it took the machine's memory and processor in the middle of their work, and the person who pushed did not see it. Now nothing runs that nobody asked for.
- **To move the builds,** change that one line. The new machine needs its paths in `Code/CI_CD/Config/Machines/<hostname>.env`, the signing key ([Signing key](signing.md)), Quran_Resources and a signed-in `gh`.
- **The old runner** on javPc (`tatmain-runner`, in `/home/jav/Progs/actions-runner-tatmain`) has nothing left to do. Removing it: stop the service, `./config.sh remove --token <token from the repository's runner settings>`, delete the folder and the unit.

## The version

Choose the public version in `gradle.properties` as `tatmain.version=major.minor.patch`. Raise it and add the matching release notes when preparing a release. No script edits this file.

A test build appends `-dev.N`, where N is the number of commits up to the one it is built from (2026-12-24; before that it was GitHub's run number, up to 31). It grows with every commit and is the same on every machine, so no server has to count. `main` is never rewritten, otherwise the number could fall and Android would refuse the update. Local Gradle builds use the base version unless given `-Ptatmain.devBuild=N`.

| APK | Android version code |
| --- | ---: |
| 0.9.0 (previous scheme) | 900 |
| 0.10.0-dev.18 | 9,990,018 |
| 0.10.0 | 10,000,000 |
| 0.10.1-dev.144 | 10,000,144 |

A numbered APK uses `(major × 10000 + minor × 100 + patch) × 10000`. Its previews use that code minus 10,000 plus N. Gradle and [the APK checker](../../../Code/CI_CD/Steps/apk_version.py) enforce the Android limit and refuse an N outside 1–9,999. Extend the scheme before commit 10,000. Once the chosen version is public, previews target the next patch until the owner selects another version. This keeps Android upgrades possible in both directions between preview and numbered channels. No draft is created for that automatic patch target.

## See it on the phone first

Before anything is committed or pushed, the owner sees it on their own phone (owner, 2026-12-22). A debug build cannot replace the release there, so build the working tree with the release key. It gets its number like a test build, so the next one still installs over it.

```bash
just phone-apk
```

The APK goes to `Scratch/Release/Phone/` and is published nowhere. Install it with `build_and_run.py --no-build --no-launch --apk`, which keeps the reader's data.

## Prepare a numbered draft

```bash
just release-apk
```

It runs `Code/CI_CD/Steps/release_apk.sh release` inside `fnox exec -c Code/Secrets/app_signing.toml`, so the key reaches only that process ([Signing key](signing.md)). The values of the release (the GitHub repository, our asset service, the certificate fingerprint) are in `Code/CI_CD/Config/env.env`, the paths of each machine (assets folder, Android tools, Java) in `Config/Machines/`. The script:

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

A test build leaves an existing numbered draft untouched. Before publication compare the draft target and assets with the reviewed commit. When a draft is stale, save its files and metadata, then replace the target, notes, APK and checksum together while it is still private. Build the numbered APK separately. Renaming a preview would leave the development name and code inside the signed APK.

Run `Code/CI_CD/Steps/verify_release.sh draft` from the reviewed checkout. This checks the commit, APK checksum, signing certificate, package, version and launcher without installing anything. Reserve a fresh installation for first launch or changes to onboarding, signing, storage or delivery.

With the owner's approval, publish with `just release-publish`, from the same checkout. It runs that check, makes the draft public, then runs `verify_release.sh latest`, which checks the published files and the tag used by the README. Never promote the rolling `latest-build` tag in place.

## Update the test version

```bash
just test-apk
```

It builds `origin/main` like a numbered draft and replaces the APK and checksum of `latest-build`. The [latest numbered release](https://github.com/jav-ed/tatmain/releases/latest) keeps its tag, APK and **Latest** label. The test version stays at its commit until the next run, so `main` may be ahead of it.

`Code/CI_CD/Steps/verify_release.sh preview`, run from the commit it was built from, checks the uploaded files: signing certificate, manifest and checksum.

## Options dropped

- **A build on every push,** on javPc through GitHub's runner: see [the building machine](#the-building-machine).
- **GitHub's own machines** cannot build the app: they have neither Quran_Resources nor the signing key.
- **Woodpecker** needed a copy of the code on Forgejo for the same result (owner, 2026-12-18).
