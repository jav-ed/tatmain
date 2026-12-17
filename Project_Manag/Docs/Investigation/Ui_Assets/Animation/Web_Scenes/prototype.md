# The web scenes prototype

**2026-12-17 · Galaxy S24+ (SM-S926B), API 37, 1080 × 2340, debug build unless a table says release.** Built from the [start brief](start_Brief.md). The website's shaders run on the phone unchanged and draw the same picture as the website's own code. All nine scenes are in. The six painting scenes match it nearly pixel for pixel, the two Al-Aqsa scenes exactly, the Fjord differs in about one pixel of a thousand, invisible at phone size.

## What it is

"Tatmain Scenes" is a second screen of [Tatmain Motion](../motion_Lab.md), the separate test app in `Code/Development/Design/MotionLab/`. It has nine scenes (Al-Aqsa at sunset and at blue hour, Makkah, Madinah, Java, Sahel, Andalusia, Dusk, Fjord) and three ways of drawing each:

| Way | What runs | Code |
|---|---|---|
| GL (option B) | The website's GLSL, copied as text, on OpenGL ES 3 through our own small renderer (programs, meshes, render targets with depth, additive and normal blending, and the screen blend the web does in CSS) | `src/main/kotlin/scenes/gl/` |
| WebView (option C) | Tatmain_Web's own `renderer.ts` with Three.js 0.180, bundled into one script, in a page that mirrors `display.ts` | `scenes/WebViewScene.kt`, `art/webview/index.html` |
| AGSL (option A) | The Makkah fragment shader rewritten for AGSL by a script, in a Compose `ShaderBrush` | `scenes/AgslScene.kt`, `art/to_agsl.py` |

Al-Aqsa is the one scene with JavaScript that runs every frame: the cloth of `Aqsa/flag.ts`, the crop and hoist of `Aqsa/scene.ts` and Three.js's normals. `scenes/AqsaShot.kt` ports those lines. The exporter also saves three frames made by the website's own code (0 s, 20 s, and 31.5 s at blue hour), and the screen refuses to open unless the port agrees with them to a Float's rounding.

The shaders, the geometry the web builds for them and the paintings come by script, never by hand: `art/web_scenes.py` runs `Code/Development/Design/Web_Scenes/export.ts` on the website's own modules (the website is only read), copies the hosted WebPs from Quran_Resources and checks their SHA-256 against the website's list, bundles the WebView script and writes the AGSL. `generate.sh` runs it with the other artwork.

## Run it again

```sh
uv run Code/Development/Design/MotionLab/art/web_scenes.py      # or bash Code/Development/Design/MotionLab/generate.sh
bash Code/Development/Design/MotionLab/build.sh --offline assembleDebug
uv run Code/Development/Device_Checks/MotionLab/phone.py --install
uv run Code/Development/Device_Checks/MotionLab/scenes.py                  # pictures and 15 s costs of every pair
uv run Code/Development/Device_Checks/MotionLab/scenes.py --compare 20     # hold the clock at 20 s, compare against the WebView
```

A release build runs Kotlin as the app would. Build it with `build.sh --offline assembleRelease`, then zipalign it and sign it with the debug key (`apksigner sign --ks ~/.android/debug.keystore`, alias `androiddebugkey`, password `android`). Install it with `adb install -r` and measure it with `scenes.py --apk <that file>`. Put the debug build back afterwards with `phone.py --install`.

`scenes.py` starts each pair afresh without controls (`--ez bare true`), reads the first-frame time the app logs, captures into `Scratch/Screenshots/Web_Scenes/` and counts the WebView's renderer process with the app. `--ef at 20` holds a scene's clock at 20 seconds, so two ways can be compared picture against picture. On the phone the launcher icon "Tatmain Scenes" opens it with chips to switch, and a line with frames per second and draw time.

## Results

**Same picture.** Clock held at 20 s, status bar cut off, each way against the WebView:

| Scene | Way | RMSE of the whole picture | Pixels off by more than 4 % |
|---|---|---:|---:|
| Al-Aqsa | GL | 0.01 % | 0 |
| Al-Aqsa blue hour | GL | 0.01 % | 0 |
| Makkah | GL | 0.33 % | 73 of 2.4 million |
| Makkah | AGSL | 0.44 % | not counted |
| Madinah | GL | 0.49 % | 226 |
| Java | GL | 0.30 % | 26 |
| Sahel | GL | 0.22 % | 12 |
| Andalusia | GL | 0.41 % | 81 |
| Dusk | GL | 0.32 % | 51 |
| Fjord | GL | 1.37 % | 3,238 (0.13 %) |

The Fjord's sky light on snow and water reads blurred levels of its light texture (`textureLod`), and every GPU driver builds those levels its own way. Side by side at real size the three Makkah ways show the same lamps, shimmer and rain.

**Cost at 30 frames a second, 15 s each.** First frame is counted from the moment the screen is composed; the screen itself opens in about 0.45 to 0.7 s in every way.

| Scene | Way | First frame | Frames/s | Draw call | CPU (% of one core) | Memory (PSS) |
|---|---|---:|---:|---:|---:|---:|
| Al-Aqsa | GL | 888 ms | 30 | 16.3 ms | 82 | 152 MiB |
| Al-Aqsa | WebView | 475 ms | 30 | 13.7 ms (JS) | 127 | 285 MiB |
| Al-Aqsa blue hour | GL | 884 ms | 30 | 16.0 ms | 84 | 149 MiB |
| Al-Aqsa blue hour | WebView | 509 ms | 30 | 12.5 ms (JS) | 128 | 285 MiB |
| Makkah | GL | 87 ms | 30 | 2.0 ms | 48 | 137 MiB |
| Makkah | WebView | 368 ms | 30 | 0.8 ms (JS) | 103 | 301 MiB |
| Makkah | AGSL | 42 ms | 30 | 0.4 ms (record only) | 52 | 122 MiB |
| Madinah | GL | 84 ms | 30 | 1.8 ms | 47 | 139 MiB |
| Madinah | WebView | 411 ms | 30 | 0.9 ms (JS) | 103 | 296 MiB |
| Java | GL | 123 ms | 30 | 2.3 ms | 50 | 139 MiB |
| Java | WebView | 443 ms | 30 | 0.8 ms (JS) | 105 | 299 MiB |
| Sahel | GL | 135 ms | 30 | 1.9 ms | 47 | 139 MiB |
| Sahel | WebView | 435 ms | 30 | 0.7 ms (JS) | 105 | 299 MiB |
| Andalusia | GL | 292 ms | 30 | 2.3 ms | 49 | 140 MiB |
| Andalusia | WebView | 452 ms | 30 | 0.7 ms (JS) | 104 | 299 MiB |
| Dusk | GL | 83 ms | 30 | 2.0 ms | 48 | 139 MiB |
| Dusk | WebView | 405 ms | 30 | 0.7 ms (JS) | 104 | 295 MiB |
| Fjord | GL | 388 ms | 30 | 3.4 ms | 49 | 147 MiB |
| Fjord | WebView | 417 ms | 30 | 0.8 ms (JS) | 107 | 307 MiB |

- The WebView doubles CPU and memory, because a second process (the renderer) draws.
- The GL and AGSL CPU is mostly the frame loop, not the drawing: a GL frame costs 2 to 3.4 ms, which is under a tenth of a core at 30 frames a second. The prototype asks Compose for every screen refresh (120 Hz) and keeps only every fourth; pacing on the render thread would cut this. Not yet measured apart.
- The Fjord's and Andalusia's first frames are slower because their meshes (three curtains of 6,726 vertices; curved petals and ripples) and extra shaders compile and upload first.
- Al-Aqsa's frame is almost all cloth math on the main processor: about 16 ms of the 16.3 ms in this debug build, for 6,413 points and some 90,000 sines a frame; the drawing itself is 0.5 ms. The website needs 12 to 14 ms for the same JavaScript. Plain `sin` instead of `StrictMath` changed nothing. Its first frame waits for the check against the three reference frames.
- AGSL draws at the full screen size, where the web and GL draw the light smaller (650 × 1373 for Makkah). It could only take Makkah: the other scenes need a vertex stage AGSL does not have.

**Five minutes, about one adhan, Fjord.** The phone lay on the desk, charging.

| Way | Frames/s | Draw call | CPU (% of one core) | Memory (PSS) at the end | Skin temperature |
|---|---:|---:|---:|---:|---|
| GL | 30, steady | 3.2 ms | 41 | 157 MiB | 25.4 → 25.0 °C |
| WebView | 30, steady | 0.7 ms (JS) | 109 | 327 MiB | 25.1 → 25.3 °C |

Neither warmed the phone in five minutes. Battery drain was not measured, because the phone was charging.

**Release build, GL, 15 s.** Not debuggable, so Kotlin is compiled the way it is in the app:

| Scene | First frame | Frames/s | Draw call | CPU (% of one core) | Memory (PSS) |
|---|---:|---:|---:|---:|---:|
| Al-Aqsa | 209 ms | 30 | about 9 ms once warm | 55 | 129 MiB |
| Al-Aqsa blue hour | 206 ms | 30 | 9.2 ms | 54 | 120 MiB |
| Makkah | 73 ms | 30 | 1.8 ms | 29 | 117 MiB |
| Fjord | 102 ms | 30 | 2.4 ms | 33 | 130 MiB |

In the release build Al-Aqsa's cloth takes 7.6 to 8.8 ms a frame, about half its debug cost and less than the website's 12 to 14 ms. Only its first five seconds run at about 24 ms, before the runtime has compiled the loop. Each scene uses roughly a third less CPU and 20 MiB less memory than in the debug build, so the debug numbers above overstate the cost.

## What this does not show yet

- An older or weaker phone. The third of Android devices below Android 13 can run GL wherever the phone has OpenGL ES 3, which nearly every phone since 2014 has, but not AGSL.
- Battery drain over a real adhan at prayer time, and the lock screen start.
- Al-Aqsa's cloth math could move off the drawing thread to a second thread, if a weaker phone needs it. At about 9 ms of a 33 ms frame on this phone, it does not need it here.
- iOS: GL is Android only. The same GLSL could reach Metal through a translator later.
