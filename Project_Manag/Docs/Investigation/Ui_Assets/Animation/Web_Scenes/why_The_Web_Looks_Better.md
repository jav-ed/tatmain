# Why the web adhan scenes look better

Read from the code of both repositories on 2026-12-17 (Tatmain_Web on `three` 0.180.0).

## What Three.js does on the web

`Landscapes/renderer.ts` (146 lines) is the only place that uses Three.js. It opens a WebGL 2 context, draws full-screen rectangles and a few meshes with `ShaderMaterial`, adds light with additive blending and, for the Fjord, draws into an offscreen texture before a second pass. Everything you see is decided in our own GLSL: about 1,000 lines in `Fjord/`, `Landscapes/Light/`, `Landscapes/details.ts` and `Landscapes/Aqsa/`. No Three.js lights, materials, loaders or post-processing are used. So "reusing Three.js" really means reusing these shaders, and those are plain text that any GPU program can take.

## Scene by scene

| Scene | Web (shader, per pixel or per vertex) | App today (Compose Canvas) |
|---|---|---|
| Makkah, Madinah, Sahel, Dusk, Java, Andalusia | One fragment shader per scene reads the painting at every pixel (`pigment(p)`), finds windows, clay, snow and marble by their colour and lights them; clouds from layered noise, rain as hashed streaks, rings on wet marble, a shimmering reflection, lamps that flicker | Circles, ovals and lines drawn over the picture, blind to it: 108 rain lines for Makkah, 24 dots for Java and Andalusia, one soft radial glow for Sahel and Madinah |
| Fireflies, sand, blossoms (Java, Sahel, Andalusia) | 83 to 110 small quads moved by a vertex shader, each with its own path, pulse and three-step glow; petals are curved, tapered meshes that turn and show two lit faces; ripples where they land | 24 circles or ovals on a sine path |
| Fjord (northern lights) | Three curtains, each a strip of 1,120 segments bent in 3D by the vertex shader, coloured by height with noise rays, rendered into a texture and toned over the painting with snow light (`Fjord/light.ts`) | 128 straight gradient lines on a wave |
| Al-Aqsa flag | A 120 × 52 cloth integrated fold by fold, with normals, shaded by `Aqsa/fabric.ts` so the light changes across each fold | The same folds projected into Canvas paths (a careful port), filled without per-fold light |

The web also adapts: 30 frames a second, 16 when paused, a resolution cap at 1.65 × the screen density and a quality step down when frames come late (`Landscapes/display.ts`). The app should keep those rules whatever renderer it uses.

## Is it Compose's fault?

Partly yes, mostly no. Canvas drawing (`drawLine`, `drawCircle`, paths) places shapes; it has no program that runs for every pixel and reads the picture beneath. That is the gap, and the compose-motion skill, applied fully, still works within Canvas. It can make better shapes, not per-pixel light.

But Compose can run GPU programs too:

- **AGSL** (`RuntimeShader` in a `ShaderBrush`) runs a fragment shader from Android 13 (API 33). On iOS and desktop, Compose Multiplatform draws through Skia, whose `RuntimeEffect` takes the same language (SkSL).
- **A GL surface** inside the Compose tree (`AndroidExternalSurface`) runs ordinary OpenGL ES 3, the same API WebGL 2 is made from, on every Android version we support (minSdk 24).

So the comparison is Canvas against shaders, not Compose against Three.js. With shaders, the app can look exactly like the web.
