# Start brief: the web scenes on the phone

The goal: the adhan player in the app looks as beautiful as the one on Tatmain_Web. The [options](options.md) cannot be judged on paper, so the first step is a prototype on the phone, outside the app. Nothing enters `shared/` until the owner has seen the scenes side by side.

## Where

In [Tatmain Motion](../motion_Lab.md) (`Code/Development/Design/MotionLab/`), as one more screen beside Dawn and the journal. It is a separate debug app, so the real player, its tests and the shared build stay untouched. It already has a [probe](../../../../../../Code/Development/Device_Checks/MotionLab/measure.py) for frames, CPU and memory.

## The shaders come by script, never by hand

The shaders belong to Tatmain_Web. A scene's shader is put together there from several strings (`common + sky + makkah + main`). So the web repo gets a small export that writes each scene's finished vertex and fragment text to files. The app copies them with a script and a header naming the source file. A check fails when the app's copy differs from the web's. One source, two screens.

## Blocks, in this order

1. **Makkah with B (GL surface).** The painting plus its fragment shader on `AndroidExternalSurface` with OpenGL ES 3. It is the plainest case: one texture, one full-screen pass, and it shows at once whether rain, rings and lit marble come out as on the web.
2. **Makkah with C (WebView).** The built web scene, loaded offline in a WebView behind a Compose label. This is the "Three.js itself" answer and our upper bound for looks. Measure what it costs.
3. **Makkah with A (AGSL).** The same fragment text translated to AGSL in a `ShaderBrush`. It shows how close the Compose way comes and how much the translation costs.
4. **Fjord with B.** The hardest scene: three curtains of 1,120 segments, an offscreen texture and the tone pass. If B does Fjord well, the fireflies, petals and flag are the same kind of work.
5. Optional: **one rendered loop (D)** of Makkah from headless Chrome, as a reference for size and look.

## What is measured, for each block

- **Looks.** Side by side with the web page in Chrome on the same phone, pictures at real size into `Scratch/Design/Doc_References/Adhan/`. The owner judges on the phone.
- **Start.** Time from opening the screen to the first lit frame. The adhan at prayer time opens over the lock screen, so this counts.
- **Running cost.** Frames, CPU and memory with the MotionLab probe at the web's own pace (30 frames a second, 16 when paused), and how warm the phone gets over five minutes, about one adhan.
- **Size.** The APK difference in a shrunk build.
- **Phones.** The Galaxy S24+ first. An older phone if one is at hand, because the third of devices below Android 13 decides between A and B. The emulator does not count for looks or speed.

## Rules for the prototype

- Keep the web's pacing and quality rules (`Landscapes/display.ts`): 30 frames a second, a resolution cap, a step down when frames come late, a still frame for reduced motion. Battery saver does not stop the motion.
- When the GPU cannot run a scene, fail with a clear message and show the still painting, as the web does. No silent fallback.
- The flag moves out of the words' way through uniforms that Compose fills from the layout, as `FlagLayout` does today.
- No Quran text is involved. The adhan words stay in Compose above the scene.

## What decides

B goes into the app when Makkah and Fjord match the web by eye on the phone, start without a visible delay and cost no more than the Compose Dawn did in the [measurements](../performance.md). If B looks right but starts too slowly or runs hot, compare with C's numbers before choosing. If the iOS app comes first, A moves up. The verdict then goes into [the linker](linker_Web_Scenes.md), and the rule into [UI helpers](../../../../Decisions/ui_Helpers.md).
