# Compile original RML with OpenRive

**Verified 2026-12-14.** [OpenRive](https://github.com/UpstandPlatform/OpenRive/blob/55775067f358f85e30d2ffca7550e71a9bc17543/docs/rml.md) is a third-party project. Its TypeScript importer reads RML, and its writer produces a binary that the official Rive runtime can load. This path starts from our own source. It uses no signed export, service account, Editor or modified player.

## Author once

1. Keep the scene in a project folder with `rive.yaml` and `scene.rml`. Start with [Harbour](../../../../../../Code/Development/Design/Rive/CLI/Markup/). Put the water ahead of the sun in the draw order to hide the bottom edge of the disc.
2. With the official CLI, run `rive <folder> --verify`, then `rive inspect <folder> --json`. Check the problems as well as the exit code. Preview with `rive <folder>`. Use `rive <folder> --advance=60 --screenshot=middle.png` in Scratch for Harbour's midpoint. These steps do not export a runtime file.
3. Give OpenRive the **same RML**. Our [tested adapter](../../../../../../Code/Development/Design/Rive/OpenRive/compile.ts) uses `importRml`, rejects importer warnings and calls `exportRiv`. Keep `keepAnimationNames: true` for direct lookup of named timelines such as Breathe. OpenRive also documents `openrive rml <folder> output.riv --json`. We tested the underlying library, not that full CLI installation.
4. Play the binary in the target runtime, inspect the first frame and verify movement, layering, looping and the reduced motion pose. Use the same elapsed time for every renderer. Dawn runs at 30 authored frames per second. The official CLI's numeric `--advance` counts 60 steps per second, so Dawn frame 45 corresponds to `--advance=90`.

The official tool is optional for generating the binary. It earned its place as a validator. OpenRive returned bytes and no warnings for a dangling animation target, an unknown ellipse attribute and a nonnumeric position. Rive CLI 1.14.1 rejected all three. Keep validation and reference images even when import reports success.

## Reproduce the offline check

The [runner](../../../../../../Code/Development/Design/Rive/OpenRive/check.py) runs offline on Linux. It requires Bubblewrap, the [approved Rive CLI archive](official_CLI.md#repeat-the-offline-check), Bun 1.4.5 at `/usr/local/bin/bun`, cached nanoid 5.1.16 and the [web check dependencies](playback.md#offline-web-check). It does not install or download anything.

The seven source files are pinned to [OpenRive commit 5577506](https://github.com/UpstandPlatform/OpenRive/tree/55775067f358f85e30d2ffca7550e71a9bc17543). [sources.tsv](../../../../../../Code/Development/Design/Rive/OpenRive/sources.tsv) records upstream paths, sizes and Git blob IDs. For the check, `Scratch/Investigation/Animation_Options/openrive/` holds LICENSE and the six files from `packages/rive/src/` under `src/`. Only disposable copies go into the sandbox. If missing, follow the [download rule](../../../../Decisions/ui_Helpers.md) before obtaining them. Preserve the [MIT notice](https://github.com/UpstandPlatform/OpenRive/blob/55775067f358f85e30d2ffca7550e71a9bc17543/LICENSE) when redistributing the tool.

From the repo root, generate a fresh independent reference and compile both RML fixtures.

```sh
uv run python -m Code.Development.Design.Rive.dawn
uv run Code/Development/Design/Rive/OpenRive/check.py
```

With Playwright Core on `NODE_PATH`, pass the printed path ending in `Dawn.riv` to the [offline player](../../../../../../Code/Development/Design/Rive/playback.cjs).

```sh
node Code/Development/Design/Rive/playback.cjs --compare-openrive /path/printed/by/check/Dawn.riv
```

The check compares 181 frame hashes from separate offline Chromium runs. On the pinned versions, the independent file was 120,997 bytes and the OpenRive file 120,073 bytes. All frames matched, with no network requests or visible splash. [The RML generator](../../../../../../Code/Development/Design/Rive/OpenRive/dawn_rml.py) uses the same original drawing to make this a controlled comparison. It is unnecessary for hand-written RML.

## Limits

This covers a self-contained fragment, shapes, paths, gradients, a parent transform, linear keyframes and a simple loop. OpenRive's importer excludes Luau and does not fully support Editor bundles. We did not establish support for arbitrary rigs, constraints, data binding, embedded assets or multi-state interaction. Test those before choosing this route for them. The [official export test](official_CLI.md#signed-harbour-test) is a separate workflow.
