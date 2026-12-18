# Build a release

How an APK for readers is made (owner, 2026-12-11: a script first, our own CI later calls the same script). One command builds the signed APK of what is pushed and puts it into a **draft** release on GitHub; publishing it is a separate step on the owner's word.

## The version

One place: `tatmain.version` in `gradle.properties`, as `major.minor.patch` (0.9.0 now; 0.x while the app is young). The build derives the version code from it (`major * 10000 + minor * 100 + patch`), so a higher version always has a higher code, which Android and the update check compare. Raise it in the commit that prepares a release; the script refuses a version that already has a release on GitHub.

## The command

```bash
just release-apk
```

It runs `Code/CI_CD/Steps/release_apk.sh` inside `fnox exec -c Code/Secrets/app_signing.toml`, so the key reaches only that process ([Signing key](signing.md)). Its values (the GitHub repository, our asset service, the certificate fingerprint, the assets folder, apksigner) are in `Code/CI_CD/Config/env.env`. The script:

1. Takes `origin/main` as GitHub has it, never the working tree, so a release is always the public code. Push first.
2. Needs the notes `Project_Manag/Docs/Release/Notes/<version>.md` in that commit (written for readers, in our voice).
3. Builds in a clean worktree under `Scratch/Release/` with the shared build lock (`/tmp/quran-gradle.lock`, the one of the app-skills builds), reading the Quran text, translations and fonts from the assets folder.
4. Checks the package, version name, version code and launcher against the release checkout with `Code/CI_CD/Steps/check_apk_identity.py` and aapt2 (2026-12-13). Rejects APKs containing the retired Nastaleeq JSON even when the version matches (2026-12-14). Checks with apksigner that the APK carries our release key and no other.
5. Writes `tatmain-<version>.apk` and its `.sha256` to `Scratch/Release/Out/` and creates the draft release `v<version>` with both.

A release build without the key in its environment stops at `preReleaseBuild` and names what is missing.

## Publishing a draft

Nobody sees a draft. Before the first one is published, three gates (open issues, [going public](../../Live_Working/open_Issues.md)):

- each text, translation and font the APK carries has a yes for public bundling in the Quran_Resources register;
- our asset service has its public path (Quran_Resources, `Project_Manag/Docs/Decisions/object_Access.md`, "Before the public launch"), and `TATMAIN_ASSET_ORIGIN` names it;
- the application id is `com.javedab.tatmain`.

Then, on the owner's yes: `gh release edit v<version> --repo jav-ed/tatmain --draft=false`.

## Later: our CI

The script is the execution layer, as the `ci-cd` skill wants, so CI only calls it. The repository is on GitHub, but the build needs the assets folder and the key, which only our machines hold, so the runner is ours (Woodpecker with a local backend), not GitHub's. The `ci-cd` skill has no Android shape yet (Gap).
