# Qibla

Open **Overview → Qibla**, the compass in the Prayer times header or the Qibla row below the month. The bearing is clockwise from true north. The large turn is relative to the **top edge of the screen**.

- **Find the Qibla** offers **Use my location** and **Choose a city** directly. A failed, expired or unusable location gives a reason and the available actions inline. A permission refusal still leaves the city list available.
- **Live compass** shows the gold needle and the turn. Match the needle to the top marker. **Details** explains the heading estimate, which place is in use and what Location and GPS mean.
- **Compass paused** keeps the bearing and a small diagram in view while the main illustration shows how to recover. A tilted phone needs to lie flat. For an unusual magnetic field, move away from magnetic accessories and metal. **Show calibration** demonstrates a figure eight. A stale stream offers **Retry compass**. None of these actions changes the selected place. The live view returns automatically when readings settle.
- **View diagram** stops the sensors until **Live compass** is selected. Line up N with true north on a map. The dot is the selected place and the dashed line points to the Kaaba. The diagram never gives a turn or confirms alignment. It is the full view on devices without a compass.

The location selector sits under the page title. Bearing and distance sit below the live or fixed dial, or beside it in landscape. A change of mode or source brings the instrument back into view without scrolling on every sensor event. The recovery illustration plays a short demonstration, then stops. Reduced motion uses a still illustration with the same written instructions. Sensor confidence alone determines recovery.

## Place and direction

The page starts from the saved prayer place, which can be a different city from the one you are in. The selector under the title says **Saved ·** followed by the place name, or **Current location · Checked once** after a temporary check. Tap it to open **Choose location**. Travelling is a reason to check, never inferred from the compass. Both the bearing and the expected magnetic field use the selected point. A one-time reading changes both together. **Change prayer place** opens the offline city list, saved places and coordinates. It changes prayer times too. **Use my location** on the finder requests one approximate reading for this page only. It never writes the result to the prayer settings. [Place and privacy](location_And_Privacy.md) covers the platform services.

For an unnamed saved device reading, **Near** identifies the closest city in the offline list within 25 km. This label is a reference only. The saved coordinates still determine the bearing. Outside that radius the label is **Saved device location**.

Android checks the [Location switch and GPS provider](https://developer.android.com/reference/android/location/LocationManager#isProviderEnabled(java.lang.String)) when the screen resumes and when the system reports a change. Reading those switches requests neither a location fix nor permission. **GPS enabled** means Android has enabled the satellite provider. A device can have GPS enabled indoors without any satellite fix. **Use my location** asks for approximate location from the fused or network provider. The saved-place compass and north-up diagram work with Location off.

The finder holds a fix in the navigation entry’s [ViewModel](https://developer.android.com/guide/navigation/navigation-3/save-state). Rotation preserves the reading and the original deadline. Returning to the screen checks that deadline again, including after device sleep. Only the choice of mode, the saved place ID and flags describing the interaction can enter saved state. If Android restores the screen after process loss, an interrupted check requires another choice. It must never silently point from the saved city. Back out of the finder to discard the reading.

A refused permission still allows a city search. If Android stops showing the permission prompt, **Open app settings** leads to Tatmain’s permissions. Returning from Settings does not request another fix automatically. If device Location is off, **Open location settings** leads to the system switch.

Android accepts a fix at most one minute old and waits up to twenty seconds. A check expires after five minutes on the page. A failed check gives the reason and lets the reader explicitly return to the saved place. Android reports an estimated [horizontal radius](https://developer.android.com/reference/android/location/Location#getAccuracy()), which describes the place. It cannot tell which way the screen points.

The shared finder uses the existing Adhan great-circle bearing. At the Kaaba, the opposite point on Earth and the poles, there is no useful single bearing for this instrument. The same applies close to either end when the source radius could shift the bearing by more than about five degrees. The finder uses a 100 m minimum exclusion, and assumes a kilometre of uncertainty for a city centre or a rounded device place. This is a precaution, not a measured radius. In particular, the offline Makkah entry represents the Kaaba itself. The small rounding difference must never yield a turn instruction.

## Android compass

[AndroidQiblaCompass](../../../../androidApp/src/main/kotlin/com/example/quran/qibla/AndroidQiblaCompass.kt) owns sensor discovery, registration and cleanup. [HeadingListener](../../../../androidApp/src/main/kotlin/com/example/quran/qibla/HeadingListener.kt) turns Android events into screen-relative readings. The shared [CompassGuard](../../../../shared/src/commonMain/kotlin/com/example/quran/core/prayer/qibla/CompassGuard.kt) decides when to pause and resume guidance. Keep device-specific measurements out of the shared guard.

Since 2026-12-20 the Android finder uses the [rotation vector](https://developer.android.com/reference/android/hardware/SensorEvent) and a magnetometer while the activity is resumed. It [remaps the display axes](https://developer.android.com/develop/sensors-and-location/sensors/sensors_overview), adds local [magnetic declination](https://developer.android.com/reference/android/hardware/GeomagneticField) and filters heading changes across north by the shortest arc. No camera, internet or precise location permission is required. Other platforms have the north-up diagram.

If either required sensor is missing, the finder shows the fixed diagram. If a sensor exists but Android refuses registration, **Retry compass** starts a fresh attempt. A failed second registration releases the first sensor. No calibration gesture can resolve a startup failure.

Pausing the activity releases both sensors and the display listener. Resuming requires new samples. A display rotation, including a half-turn without activity recreation, clears the previous turn and smoothing history. Only a fresh magnetic reading and a rotation event from the current screen orientation can give a new turn.

Tatmain hides the needle for a tilt above 35°, missing samples for two seconds, poor sensor status, an estimated heading error above 15° or a measured field more than 20% from the model. After interference it needs readings within 15% of the expected field, and after tilt it needs an angle under 30°. Recovery requires 1.2 seconds of consecutive acceptable samples. Separate thresholds keep small fluctuations from repeatedly replacing the dial with a warning. These are product thresholds. Local interference can still go undetected. A figure eight can help [calibrate the compass](https://support.google.com/maps/answer/2839911?co=GENIE.Platform%3DAndroid&hl=en-GB). When the phone gives no angular error estimate, the turn is approximate and the finder never claims alignment. A turn within four rounded degrees for 600 ms with reported error at most 10° is required for the alignment message and check mark. A turn in from at least 10° gives one confirmation through Touch and feedback. A page that opens already aligned, a small wobble or a heading with no error estimate cannot trigger the vibration.

On the Samsung Galaxy S24+ (2026-12-20), the rotation vector can report `-1` for the [heading error](https://developer.android.com/reference/android/hardware/SensorEvent) even with high magnetometer status. A sensor quality flag cannot be converted into a margin of error. In this case only approximate turns are shown, rounded to five degrees. Two calculations using the same distorted magnetic field can agree and still point the wrong way.

## Verification

Choose devices by [sensor capabilities](https://developer.android.com/develop/sensors-and-location/sensors/sensors_overview), including a working compass with and without a heading error estimate, and a device missing a required sensor. Check display rotation on a naturally landscape device. With no estimate, expect approximate turns without alignment confirmation. With missing hardware, expect the fixed diagram. The Samsung diagnostic below depends on specific sensor names. Use an independent physical direction for each phone.

Run `./gradlew :androidApp:testDebugUnitTest --tests '*AndroidQiblaCompassTest'` to exercise absent sensors, partial and rejected startup, stale data, pause and resume and the four screen rotations under Robolectric. These use controlled readings and cannot establish the accuracy of a physical sensor.

Run the focused Gradle tests for `QiblaGuideTest`, `QiblaFlowTest`, `PrayerFlowTest`, `PrayerTimesTest`, `PrayerScheduleTest` and `PrivacyClaimTest`. The start route is `qibla`. On hardware check the Overview and prayer entry points, compare a level phone to an independent true-north reference, turn through north, tilt it, switch to the diagram and return. Use `adb shell dumpsys sensorservice` to check that the sensor subscriptions end in diagram mode and on exit. A working sensor feed alone cannot verify absolute heading.

For an independent check on the Samsung, open the live compass and leave the phone flat in portrait for four seconds. Run `uv run Code/Development/Device_Checks/Prayer/qibla.py --device SERIAL` and enter the selected place’s coordinates at the hidden prompt. It reads recent diagnostic samples, computes a spherical reference and a WGS84 comparison with GeographicLib, and applies the [World Magnetic Model](https://www.ncei.noaa.gov/products/world-magnetic-model) to two heading estimates. It uses Samsung sensor names and rounded values from the system dump. For physical verification, move away from magnetic cases, speakers and metal, then line the top edge up with an independently surveyed direction.

### Controlled Android checks

Use a disposable `Tatmain_A8` emulator started with `--read-only`. Open the live Qibla page, choose Berlin from the offline city list and run the [emulator check](../../../../Code/Development/Device_Checks/Prayer/emulator_qibla.py) from the repository root.

```bash
uv run Code/Development/Device_Checks/Prayer/emulator_qibla.py --device emulator-5554 Berlin DE --sweep
```

Substitute the emulator serial. The check changes only the virtual sensors. It looks up the chosen city in the bundled list, compares the displayed bearing and distance to GeographicLib, and feeds the [emulator sensors](https://developer.android.com/studio/run/emulator-console) a gravity vector and modeled magnetic field for known headings. Allow time for Android’s rotation vector to settle after each step. The sweep adds tilt, interference, recovery and a turn across north. For another city, select it first and pass its display name and two-letter country code.

On this Android 14 emulator (2026-12-20), the rotation vector supplies zero in the error field. Tatmain treats zero as unusable for confirming alignment. A rounded turn can differ by up to 2.5° from the unrounded angle before sensor and magnetic-model differences. The check allows 3° and expects an approximate result. This exercise cannot validate the absolute heading of a physical phone.

Turning Location off should leave the saved city and diagram usable. Turning it back on should restore **Use my location**. A GPS-only emulator fix may leave the approximate fused provider without a result. Test that timeout separately from a fused test location, and confirm returning to the saved city leaves prayer times unchanged.

To check the first-use screen without disturbing a saved place, use an isolated debug application ID and its own data. Select a test city there, open and dismiss both sheets with Back and check that the place stays selected. A disturbed compass should keep the same bearing in the diagram preview until the sensors recover. Check **Show calibration**, **Replay**, **View diagram** and return to **Live compass**. A change from interference to tilt while demonstrating calibration should leave the requested demonstration in view.

To check travel, save Berlin and use a temporary emulator fix for New York City. The selector should change from **Saved · Berlin, Germany** to **Current location · Checked once**. The bearing must remain 58° through portrait, landscape, switching modes and a brief trip to the home screen. Stay away past the five-minute deadline. Only a deliberate return to the saved city should show 137°. Repeat with a large system font, after a permission refusal and after reopening the screen.
