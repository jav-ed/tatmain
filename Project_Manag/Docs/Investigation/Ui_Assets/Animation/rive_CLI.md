# Rive CLI preview and publishing

**Verified locally on 2026-12-14 with Rive CLI 1.14.1 for Linux x64.** We can draw, animate, test and preview without the Editor, an account or our own binary writer. The signed-out preview kept the build in memory. It left no `.riv` to bundle with the Android app.

## What we verified

| Input | Result with networking disabled |
|---|---|
| [RML scene](../../../../../Code/Development/Design/Rive/CLI/Markup/scene.rml) | The CLI verified and rendered the scene. The live preview reported a 358-byte build, reloaded a color edit and displayed the updated scene. Neither build saved a runtime file. |
| [Luau layout](../../../../../Code/Development/Design/Rive/CLI/Script/Harbour.luau) with no RML | The CLI verified the code and rendered the scene. The preview build reported 1,456 bytes. Only captures and logs were written. |

For each version we saw the sun rise and return. Independently rendered frames 0 and 120 matched exactly and frame 60 differed. A repeated capture in one headless command stream once returned a blank second frame. The check uses a fresh process for each capture. These are CLI previews. The [phone and web results](rive_Playback.md) used the independent Dawn file.

The [online getting-started guide](https://rive.app/docs/cli/getting-started) describes a preview writing a file under `build/`. That claim conflicts with our actual run and the release's bundled `docs/getting-started.md` and `docs/publishing.md`. Use the versioned behavior when planning an offline workflow.

## What publishing changes

- The [command reference](https://rive.app/docs/cli/reference/commands) documents `--verify` as a compile check. The unflagged command opens a preview. Neither produced a runtime file in this check.
- `--publish` and `--publish=local` request a signed runtime file through Rive's service. Local specifies the output destination. Both need login. The Editor can stay closed. A `.rev` is an editable project and cannot replace a `.riv` in the Android player.
- For RML projects, the [workspace plan](https://rive.app/docs/cli/monthly-allowance) determines the splash on publication. [Free exports](https://rive.app/docs/account-admin/pricing) include it and Cadet or higher can omit it. In 1.14.1, `alwaysWatermark: true` forces the splash. False leaves the decision to the plan.
- **Possible exception for scripts only.** The 1.14.1 archive's `docs/project/rive-yaml.md`, under `alwaysWatermark` (lines 307–314), says projects made entirely from scripts publish without the splash. The general pricing page does not describe that exception. A script-only project draws the art in code and still requires authenticated publishing and signing. We did not log in, send a project, publish, change an export or verify Free-plan output on a phone. Treat this as a lead until tested.
- We found no documented CLI operation to remove a splash from a previously published file. [Independent generation](rive_Authoring.md) starts with our own geometry. It does not depend on processing a third-party export.

## Repeat the offline check

Use the [release manifest](https://releases.rive.app/cli/v1.14.1/manifest.json) for the approved Linux archive. The [check](../../../../../Code/Development/Design/Rive/CLI/preview.py) expects `Scratch/Investigation/Rive_CLI_1_14_1/rive-linux-x64.tar.gz` (28,288,974 bytes), checks its SHA-256, extracts the executable to a fresh temporary folder and runs it with a private home and network namespace. The archive is disposable. The check downloads nothing and needs Linux, Bubblewrap, D-Bus and KWin with its virtual display backend.

```sh
uv run Code/Development/Design/Rive/CLI/preview.py
```

Python only runs and checks the tools here. The two scenes are authored directly in RML and Luau. There is no system installation. For a different release, review the [download rule](../../../Decisions/ui_Helpers.md) and its bundled documentation before updating the version and checksum.
