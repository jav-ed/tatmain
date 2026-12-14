# Rive CLI preview and publishing

**Verified locally on 2026-12-14 with Rive CLI 1.14.1 for Linux x64.** We can draw, animate, test and preview without the Editor, an account or our own binary writer. The signed-out preview kept the build in memory. It left no `.riv` to bundle with the Android app.

**The script-only publishing exception failed our test.** On 2026-12-14 a signed [Harbour export](#signed-harbour-test) carried a Rive splash. It was visible on the web. We did not observe a logo in the sampled Android version. Do not rely on that difference for an unbranded release.

## What we verified offline

| Input | Result with networking disabled |
|---|---|
| [RML scene](../../../../../../Code/Development/Design/Rive/CLI/Markup/scene.rml) | The CLI verified and rendered the scene. The live preview reported a 358-byte build, reloaded a color edit and displayed the updated scene. Neither build saved a runtime file. |
| [Luau layout](../../../../../../Code/Development/Design/Rive/CLI/Script/Harbour.luau) with no RML | The CLI verified the code and rendered the scene. The preview build reported 1,456 bytes. Only captures and logs were written. |

For each version we saw the sun rise and return. Independently rendered frames 0 and 120 matched exactly and frame 60 differed. A repeated capture in one headless command stream once returned a blank second frame. The check uses a fresh process for each capture. These were offline CLI previews. The separate [Dawn test](playback.md) used our own writer.

The [online getting-started guide](https://rive.app/docs/cli/getting-started) describes a preview writing a file under `build/`. That claim conflicts with our actual run and the release's bundled `docs/getting-started.md` and `docs/publishing.md`. Use the versioned behavior when planning an offline workflow.

## What publishing changes

- The [command reference](https://rive.app/docs/cli/reference/commands) documents `--verify` as a compile check. The unflagged command opens a preview. Neither produced a runtime file in this check.
- `--publish` and `--publish=local` request a signed runtime file through Rive's service. Local specifies the output destination. Both need login. The Editor can stay closed. A `.rev` is an editable project and cannot replace a `.riv` in the Android player.
- For RML projects, the [workspace plan](https://rive.app/docs/cli/monthly-allowance) determines the splash on publication. [Free exports](https://rive.app/docs/account-admin/pricing) include it and Cadet or higher can omit it. In 1.14.1, `alwaysWatermark: true` forces the splash. False leaves the decision to the plan.
- We found no documented CLI operation to remove a splash from a previously published file. [Independent generation](authoring.md) starts with our own geometry. It does not depend on processing a third-party export.

## Signed Harbour test

The 1.14.1 release's `docs/project/rive-yaml.md` under `alwaysWatermark` (lines 307–314) says script-only projects publish without a splash. We tested the claim with the existing account and its only writable workspace. The source directory contained exactly [Harbour.luau](../../../../../../Code/Development/Design/Rive/CLI/Script/Harbour.luau) and [rive.yaml](../../../../../../Code/Development/Design/Rive/CLI/Script/rive.yaml), with no RML, Editor binding or forced watermark.

One authenticated `--publish=local --format=json` signed a single script and returned a 15,541-byte file. It made no public page or Editor project. The CLI status stream explicitly said the workspace plan watermarked the output, even though the JSON warnings array was empty. **Check both streams.** The CLI did not expose a plan name or report a credit charge. The result is consistent with the [Free plan](https://rive.app/docs/account-admin/pricing). A new account was unnecessary.

Both tests used the unchanged file with SHA-256 `74e13b527e60a5a8b2037afb2935442d296f9d30feb47fd1bbb16cdfa00ef951`.

| Player | Observation |
|---|---|
| Web Canvas Advanced 2.59.0 in offline Chromium 156 | A white Rive logo appeared against black. The first sampled Harbour frame was about 2.5 seconds after playback began. The sun then moved. No runtime network requests or errors. |
| Android 11.17.2 on the Galaxy S24+ | A temporary [Motion Lab](../motion_Lab.md) build loaded the Harbour artboard and its default state machine. Cold-start snapshots and a continuous recording of a second activity launch showed the scene without a visible logo. This does not establish behavior on other player versions or every cold start. The original demo was restored and its APK hash verified. |

For a repeat with the original file, use the [web dependencies](playback.md#offline-web-check) and put the unchanged export in `Scratch/Investigation/Rive_CLI_1_14_1/Harbour.riv`. With Playwright Core on `NODE_PATH`, run `node Code/Development/Design/Rive/CLI/playback.cjs`. The [probe](../../../../../../Code/Development/Design/Rive/CLI/playback.cjs) verifies hashes, draws the first frame and advances in real time. Inspect the samples under `Scratch/Screenshots/Rive_Harbour/` to identify branding. The original file is disposable. A new publish sends source to the service, consumes an allowance and can produce a different hash. The offline checks never sign in or republish.

## Repeat the offline check

Use the [release manifest](https://releases.rive.app/cli/v1.14.1/manifest.json) for the approved Linux archive. The [check](../../../../../../Code/Development/Design/Rive/CLI/preview.py) expects `Scratch/Investigation/Rive_CLI_1_14_1/rive-linux-x64.tar.gz` (28,288,974 bytes), checks its SHA-256, extracts the executable to a fresh temporary folder and runs it with a private home and network namespace. The archive is disposable. The check downloads nothing and needs Linux, Bubblewrap, D-Bus and KWin with its virtual display backend.

```sh
uv run Code/Development/Design/Rive/CLI/preview.py
```

Python only runs and checks the tools here. The two scenes are authored directly in RML and Luau. There is no system installation. For a different release, review the [download rule](../../../../Decisions/ui_Helpers.md) and its bundled documentation before updating the version and checksum.
