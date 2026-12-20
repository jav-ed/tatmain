# Qibla finder · website handoff

For the Tatmain_Web features page, give Qibla its own section beside Prayer times. Lead with the moment someone needs it, arriving in an unfamiliar room and wondering which way to face. Show the Android app in use. The page itself needs no access to the visitor’s location or sensors.

## What readers can download

As of 20 December 2026, [the public Android release](https://github.com/jav-ed/tatmain/releases/latest) is **0.9.0**. Its Prayer times page gives a bearing in degrees. The original finder is in app source at `dbe3d3ab`. The recovery illustrations, diagram preview and direct location choices described here are newer. Check for these controls on the build being promoted. The original 0.10.0 draft predates it.

- **For 0.9.0**, use “Open Prayer times to see the direction of the Kaaba in degrees clockwise from true north.”
- **For a preview**, label the section “Android development preview” and link to [Latest build](https://github.com/jav-ed/tatmain/releases/tag/latest-build) only after verifying that APK includes the finder.
- **For the public launch**, check the numbered APK itself. Open **Overview → Qibla** and verify the **View diagram** action and the location selector below the title. Only then use the full copy with the normal Android download link. Keep live compass claims specific to Android.

## Suggested page copy

### Find the Qibla

Away from home? Open **Overview → Qibla** in Tatmain. Hold your phone flat and turn until the gold needle meets the marker at the top. The top edge of your phone points toward the Kaaba.

**Travelling?** If the place under the title says **Saved**, tap it and choose **Use my location**. The label changes to **Current location · Checked once**. This approximate reading stays on your device for up to five minutes. Your prayer place and prayer times stay the same.

**Choose a place offline.** Tap **Choose a city** to search offline or enter coordinates without giving Tatmain location access. Choosing **Change prayer place** sets the place for prayer times too.

**Use a map when you need one.** Choose **View diagram** and match N to true north on your map. Follow the dashed line from the central dot toward the Kaaba. The diagram stays still as you turn the phone.

**If the compass pauses**, Tatmain shows how to hold the phone flat or move away from magnets. Tap **Show calibration** to see how to move the phone in a figure eight. The live compass resumes when readings settle.

## What to show

Use one large phone on a wide screen, alongside the copy. On a narrow screen, put the phone immediately after the opening paragraph. Keep the place, turn instruction and full dial together. Use a public example city throughout. Avoid private place names, personal coordinates and notification content.

| Frame | Direction for the designer |
| --- | --- |
| 1 · Find your direction | Use **Turn first**, the implemented layout. Show the location source, large turn instruction, gold needle, central Kaaba and fixed top marker. Keep the true-north bearing and distance beneath the dial. |
| 2 · Turn | Example from Berlin with the top edge pointing east. The bearing is **137°** and the instruction is **Turn right 47°**. As the phone turns right, the needle moves toward the top. The bearing stays at 137°. |
| 3 · Arrive | With a reliable, steady reading, show **Facing the Qibla** and the check mark. A brief vibration depends on touch feedback. Without a usable error estimate, show **Close to the Qibla** and **Approximate direction**. |
| 4 · Recover | Pair the magnet illustration with the figure-eight demonstration. The small diagram keeps the selected place’s bearing visible. The moving phone teaches a gesture. Its angle does not show the Qibla. |
| 5 · Need another way? | Show **Fixed diagram** beside the live example. Keep north at the top and the Kaaba at 137° for Berlin. Show the dashed line without a needle. |

If the page uses motion, let the reader replay a single turn. Provide a still version for reduced motion. Label simulated readings as examples. Suggested alt text for the first frame is “Tatmain’s Qibla compass in Berlin showing a 47-degree turn to the right.” Keep all instructions available as page text.

## Questions worth answering

**What if the compass won’t start?** If Android can’t start a sensor, choose **Retry compass**. On a device without the required sensors, use the fixed diagram with a map. The finder doesn’t need a camera.

**Does GPS have to be on?** A saved place works offline with Location off. GPS enabled means the phone’s provider is on. A fresh reading also depends on permission and a usable location signal.

**Why did the needle disappear?** Hold the phone flat, screen up, and move away from metal or magnetic accessories. Tatmain pauses guidance when it detects interference, excessive tilt or unreliable readings. For a usable place, the bearing remains visible beside the diagram preview. Opening the full diagram pauses the sensors until you tap **Live compass**.

**How accurate is it?** The bearing is calculated from the selected place. The live turn also depends on the phone’s compass. Some phones give no angular error estimate. Avoid promises of exact alignment, a fixed accuracy in degrees or a guaranteed result indoors.

## Review before publication

- Compare the live and north-up views with the APK linked from the page. A saved city and a temporary reading are distinct choices. Rotation preserves the chosen mode and the original expiry. If a temporary reading is lost, the app asks again before using another place.
- Check that permission refusal still leaves an offline route. Keep the GPS label separate from app permission. Avoid depicting a live needle during an interference warning.
- Use Berlin, New York City, Sydney or Tokyo for illustrations. The bundled Makkah point represents the Kaaba itself, so the finder withholds a misleading direction there.
- The [Qibla implementation guide](../../Azan/Prayer_Times/qibla.md) explains the accuracy limits and device checks. The [screen](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/prayer/qibla/Finder.kt) and [location controls](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/prayer/qibla/LocationControls.kt) own the exact labels. The [release guide](../../Release/build_A_Release.md) explains which APK readers receive.
