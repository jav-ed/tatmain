# The web adhan scenes on the phone

*Asked by the owner on 2026-12-17: the adhan player of Tatmain_Web (Three.js) looks far more beautiful than the one in the app. Can we reuse Three.js, or what it does, in the Kotlin app?* Verdict: **the same shader text on an OpenGL ES surface (option B), proven on the phone on 2026-12-17; the owner's look on the phone is still open.** The [prototype](prototype.md) draws the website's scenes unchanged, picture for picture, at half the CPU and memory of Three.js in a WebView. See [options](options.md).

**In short.** Three.js is not what makes the web scenes beautiful. The beauty is about 1,000 lines of our own GLSL shaders: small programs that the graphics chip runs for every pixel, and they read the painting underneath. Three.js only carries them to the screen. The app copies the scenes with Compose Canvas lines and dots drawn over the painting, and no amount of Canvas craft reaches per-pixel light. Compose can host the same kind of GPU program, so the real question is how to run our shaders on the phone, not how to run Three.js.

## Pages

- [Why the web looks better](why_The_Web_Looks_Better.md): what the web scenes do scene by scene, what the app draws in their place, and why the compose-motion skill cannot close the gap with Canvas alone.
- [Options](options.md): six ways that differ in kind (shaders in Compose, the same GLSL on a GL surface, Three.js in a WebView, pre-rendered video, a 3D engine, better Canvas), with cost, reach and what each rules out, and the direction.
- [Start brief](start_Brief.md): the first block to build and measure, where it lives and what decides between the options.
- [Prototype](prototype.md): what was built in Tatmain Motion, how to run and compare it again, and the results on the Galaxy S24+ (same picture, costs, what is not shown yet).

## Where the code is

- The web scenes: Tatmain_Web, `src/Scripts/Browser_Client/Adhan/` (`Landscapes/renderer.ts` is the whole Three.js part; the shaders are in `Fjord/`, `Landscapes/Light/`, `Landscapes/details.ts` and `Landscapes/Aqsa/`). Its `Project_Manag/Docs/Setup/adhan_Review.md` says which file owns what.
- The app's player: [LandscapeLight.kt](../../../../../../shared/src/commonMain/kotlin/com/example/quran/feature/prayer/adhan/player/LandscapeLight.kt) and [AqsaFlag.kt](../../../../../../shared/src/commonMain/kotlin/com/example/quran/feature/prayer/adhan/player/AqsaFlag.kt); the decision for native drawing is in [listening player](../../../../Azan/Adhan/listening_Player.md).
- The place to try things on the phone: [Tatmain Motion](../motion_Lab.md).
