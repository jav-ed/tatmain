# The web adhan scenes on the phone

*Asked by the owner on 2026-12-17: the adhan player of Tatmain_Web (Three.js) looks far more beautiful than the one in the app. Can we reuse Three.js, or what it does, in the Kotlin app?* Verdict: **the same shader text on an OpenGL ES surface (option B). The owner saw the prototype and asked for it in the app (2026-12-17); the Android adhan player draws all nine scenes this way.** The [prototype](prototype.md) draws the website's scenes unchanged, picture for picture, at half the CPU and memory of Three.js in a WebView. See [options](options.md).

**In short.** Three.js is not what makes the web scenes beautiful. The beauty is about 1,000 lines of our own GLSL shaders: small programs that the graphics chip runs for every pixel, and they read the painting underneath. Three.js only carries them to the screen. The app copies the scenes with Compose Canvas lines and dots drawn over the painting, and no amount of Canvas craft reaches per-pixel light. Compose can host the same kind of GPU program, so the real question is how to run our shaders on the phone, not how to run Three.js.

## Pages

- [Why the web looks better](why_The_Web_Looks_Better.md): what the web scenes do scene by scene, what the app draws in their place, and why the compose-motion skill cannot close the gap with Canvas alone.
- [Options](options.md): six ways that differ in kind (shaders in Compose, the same GLSL on a GL surface, Three.js in a WebView, pre-rendered video, a 3D engine, better Canvas), with cost, reach and what each rules out, and the direction.
- [Start brief](start_Brief.md): the first block to build and measure, where it lives and what decides between the options.
- [Prototype](prototype.md): what was built in Tatmain Motion, how to run and compare it again, and the results on the Galaxy S24+ (same picture, costs, what is not shown yet).

## Where the code is

- The web scenes: Tatmain_Web, `src/Scripts/Browser_Client/Adhan/` (`Landscapes/renderer.ts` is the whole Three.js part; the shaders are in `Fjord/`, `Landscapes/Light/`, `Landscapes/details.ts` and `Landscapes/Aqsa/`). Its `Project_Manag/Docs/Setup/adhan_Review.md` says which file owns what.
- The app's player: [LandscapeLight.kt](../../../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/web/LandscapeLight.kt) and [AqsaFlag.kt](../../../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/web/flag/AqsaFlag.kt); the decision for native drawing is in [listening player](../../../../Azan/Adhan/listening_Player.md).
- The place to try things on the phone: [Tatmain Motion](../motion_Lab.md).

## In the app

- **Import.** `uv run Code/Development/Design/Web_Scenes/import_into_app.py` exports every scene from Tatmain_Web (through `Web_Scenes/export.ts`, the same exporter the lab uses) into `shared/src/commonMain/composeResources/files/web_scenes/`. Run it after any change to a web scene; the files are never edited by hand. It takes no options (even `--help` imports), so it is also the check that the app is current: an empty `git status` of that folder afterwards means the app draws the website's present shaders (2026-12-18).
- **Moving leaves draw the whole picture.** Most painting scenes draw only their light, screened over the painting. A scene whose leaves move (Andalusia's garden, 2026-12-18) draws the painting itself, bent by the wind. `export.ts` reads which scenes do so from the `lightOnly` line of the website's `renderer.ts` and writes them with composite `copy`; every scene carries its `overlay` as a fixed value, and the app's renderer no longer feeds one. A changed `lightOnly` line stops the import with a message.
- **Code.** [scene/](../../../../../../shared/src/commonMain/kotlin/com/example/quran/feature/prayer/adhan/player/scene) holds `PaintedLandscape` and the flag's places; its `web/` the scene file reader with its checks, the places with their framing and the Al-Aqsa cloth port; its `canvas/` the Compose studies that desktop and iOS keep. The Android drawing is in `scene/web/gl/` of the Android source (an OpenGL ES 3 context on its own thread, 30 frames a second, on a TextureView-backed surface so sheets can fade over it).
- **Proof.** `AqsaClothTest` holds the cloth port to frames the website's own code wrote into `aqsa.json`.
- **Flag rooms.** The full-screen player keeps the website's flag place; the listener and editor screens pass their own room (`flagRoom` in `scene/FlagLayout.kt`), as AqsaFlag did.
- **Cost.** The scene thread takes about 14% of one core on the Galaxy S24+ while the adhan plays and nothing while it is paused or the app is in the background.
