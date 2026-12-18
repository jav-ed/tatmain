# Painted Home landscapes (owner, 2026-12-17)

The Home pictures painted by our designer, each drawn by its own shader (OpenGL ES on Android) so its light follows the prayer times and its own weather moves. They replaced the drawn Dunes, Oasis, Olive tree, By the sea, Lattice light and Moon of the month (same names, so saved choices follow) and took the place of the drawn Tree, Town, Valley and Sundial, because the shaders look much better than the drawn animations. This page is how a designer's package becomes Home pictures on the phone. Repos are named by shortcut, resolved in [internal repo paths](../../Setup/internal_Repo_Paths.md).

## What lives where

| Piece | Where | Why |
| --- | --- | --- |
| Masters (PNG paintings, guides) and the shaders as delivered | Quran_Resources `Images/Landscapes/Masters/<scene>/`, `Masters/plane.vert` | Kept unchanged, never hosted, not in git |
| The record: which scenes, their master and shader SHA-256, what was made | Quran_Resources `Code/Landscapes/selection.json` | The one list the app imports from, whatever package brought a scene |
| Hosted files (painting WebP q90, guide lossless) | Quran_Resources `Images/Landscapes/Hosted/landscapes/<scene>/<sha12>.webp`, served at `https://assets.tatmain.javedab.com/landscapes/...` | Fingerprint names, immutable; pinned in the app, so a file is never remade or changed |
| Wide paintings (1672 × 941) and previews (800 × 450) for wide screens | Quran_Resources `Images/Landscapes/Wide/landscapes-wide/<scene>[-preview]-<sha12>.webp`, served at `https://assets.tatmain.javedab.com/landscapes-wide/...`; the designer's README, sums and `wide.json` beside the folder, never uploaded | Delivered encoded by the designer and kept as delivered (owner, 2026-12-18); not made by `landscapes.py make`. `Static_Hosting/landscapes.py upload`, `verify` and `remove` cover both folders |
| The route | Web_Runtime `assets_tatmain.caddy`, `@landscape` and `@landscape_wide` | Already live for every scene name `[a-z]+` |
| Shaders in the app | `shared/src/commonMain/composeResources/files/home_landscapes/` | Code ships in the app, never downloaded |
| Pins | `core/scene/painted/PaintedLandscape.kt` (generated) | Written by the import script, never by hand |
| The pictures | `core/scene/ScenePicture.kt`, entries with `painted = PaintedLandscape.X` | Label and line are ours |

## Steps

1. **Unpack and check** the package in the scratchpad (`unzip`, then `sha256sum -c SHA256SUMS`). Read its `Integration.md` for anything new: a uniform (the Moon's `moonLit`, `waxing`), a scene without a picture (Ebru), what weather 2 means per scene.
2. **Take** in Quran_Resources: `uv run Code/Landscapes/landscapes.py take <Runtime> <scene>...`. It checks every file against `scenes.json`, keeps masters and shaders, and keeps the hosted record of a master taken again unchanged. A package with another `plane.vert` stops it.
3. **Make**: `landscapes.py make`, then `make --check`. For a guide, confirm the WebP decodes byte-exact to the master (the shader reads its channels as data).
4. **Publish**: `uv run Code/Static_Hosting/landscapes.py upload`, then `verify` (200, image/webp, same bytes, immutable, CORS; folders 404).
5. **Import** into the app: `uv run Code/Development/Design/Home_Landscapes/import_into_app.py` (no argument: it reads the record).
6. **Pictures**: add or change the `ScenePicture` entry (label, line, `followsLight = true`, `sways = true` when the shader has weather, `painted = ...`). Keep the enum name when a painting replaces a drawn picture, so saved choices follow. Build; the compiler names every `when` to extend; search `ScenePicture.<Name>` for `==` uses the compiler cannot see.
7. **Phone**: get each download on the picture page, choose each scene, look at several hours (Time tab: Fajr, Maghrib, Isha), Breeze and Rain, the cards (they show a still of the shader in the same light), Home itself, and the background (the GL thread stops).
8. **Website**: the Home gallery of Tatmain_Web draws the same scenes in the browser. There, `uv run Code/Development/Landscapes/take.py take` copies the shaders and the list, and the scene goes into `scenes.list` of its landing words with `painted: true` (that site's `app_Screens.md`, Home gallery).
9. **Commit** with explicit paths in the app, in Quran_Resources (record and scripts only) and in Tatmain_Web.

## Remove or replace

- **A shader-only update** (the designer refines movement or light and keeps the paintings, as on 2026-12-18): when several packages arrive, take the newest that says it supersedes the rest, and check with `cmp` that it holds the others' shaders. Then steps 1, 2 and 3 (`make --check` says the masters are unchanged, and only shader digests move in `selection.json`), skip 4 (nothing to upload; `Static_Hosting/landscapes.py verify` still answers), then 5 (the generated `PaintedLandscape.kt` stays the same, it pins the paintings), 7 and 8. A patch to the app beside the shaders (a preset's movement, what a scene offers) is applied by hand, its comments in our words.
- **Replace a painting**: take the new package's scene again; a changed master gets a new file and a new pin, the old file stays on the server for older apps.
- **Remove a scene**: `landscapes.py drop <scene>`, import again, follow the compiler and the search for the picture's name, move any `FINISHED_LOOKS` entry. Take its files off the server only when no released app pins them (`Static_Hosting/landscapes.py remove <scene>/<file>`).
- **A saved name that no longer exists** (a removed scene, light or movement): map it in `ScenePicture.fromSavedName`, `savedLight` or `savedMovement` to the nearest choice that remains, else the load stops with the name. The drawn places once downloaded (town, valley, coast, courtyard) are listed in `WITHDRAWN_DRAWINGS`, so their files and receipts leave the phone at start and an old queue cannot bring them back.

## Gotchas

- `home` = 1: the shader calms itself behind the date and the prayer line, tuned per painting; the app lays no veil over painted pictures, and their ink is chosen from `paintedBehindWords`; if it ever asks for a veil, the home stops with a message.
- `t` is unscaled seconds here (the adhan's website scenes take seconds·π/12).
- The hour comes from `SkyMoment.paintedHour` (prayer times mapped to the designer's anchors, wrapped past midnight); Fixed light is noon.
- The Moon keeps the night's tone for the ink and still takes the hour, so its stars turn.
