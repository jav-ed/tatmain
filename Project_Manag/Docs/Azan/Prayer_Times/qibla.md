# Qibla

Open **Overview → Qibla**, the compass in the Prayer times header or the Qibla row below the month. The number is the clockwise bearing from true north. The large turn is relative to the **top edge of the screen**. A full dial keeps north and the target visible even when the target is behind you. **View north-up diagram** stops the sensors. Match its north to a map.

## Place and direction

The page starts from the saved prayer place, which can be a different city from the one you are in. **Change prayer place** opens the offline city list, saved places and coordinates. It changes prayer times too. **Use my place** on the finder requests one approximate reading for this page only. It never writes the result to the prayer settings. [Place and privacy](location_And_Privacy.md) covers the platform services.

Android checks the [Location switch and GPS provider](https://developer.android.com/reference/android/location/LocationManager#isProviderEnabled(java.lang.String)) when the screen resumes and when the system reports a change. Reading those switches requests neither a location fix nor permission. **GPS enabled** means Android has enabled the satellite provider. A device can have GPS enabled indoors without any satellite fix. **Use my place** asks for approximate location from the fused or network provider. The saved-place compass and north-up diagram work with Location off.

Android accepts a fix at most one minute old and waits up to twenty seconds. A check expires after five minutes on the page. A failed check gives the reason and lets the reader explicitly return to the saved place. Android reports an estimated [horizontal radius](https://developer.android.com/reference/android/location/Location#getAccuracy()), which describes the place. It cannot tell which way the screen points.

The shared finder uses the existing Adhan great-circle bearing. At the Kaaba, the opposite point on Earth and the poles, there is no useful single bearing for this instrument. The same applies close to either end when the source radius could shift the bearing by more than about five degrees. The finder uses a 100 m minimum exclusion, and assumes a kilometre of uncertainty for a city centre or a rounded device place. This is a precaution, not a measured radius. In particular, the offline Makkah entry represents the Kaaba itself. The small rounding difference must never yield a turn instruction.

## Android compass

Since 2026-12-20 the Android finder uses the [rotation vector](https://developer.android.com/reference/android/hardware/SensorEvent) and a magnetometer while the activity is resumed. It [remaps the display axes](https://developer.android.com/develop/sensors-and-location/sensors/sensors_overview), adds local [magnetic declination](https://developer.android.com/reference/android/hardware/GeomagneticField) and filters heading changes across north by the shortest arc. No camera, internet or precise location permission is required. Other platforms have the north-up diagram.

Tatmain hides the needle for a tilt above 35°, missing samples for two seconds, poor sensor status, an estimated heading error above 15° or a measured field more than 20% from the model. After interference it needs readings within 15% of the expected field, and after tilt it needs an angle under 30°. Recovery requires 1.2 seconds of consecutive acceptable samples. Separate thresholds keep small fluctuations from repeatedly replacing the dial with a warning. These are product thresholds. Local interference can still go undetected. A figure eight can help [calibrate the compass](https://support.google.com/maps/answer/2839911?co=GENIE.Platform%3DAndroid&hl=en-GB). When the phone gives no angular error estimate, the turn is approximate and the finder never claims alignment. A stable near-zero turn with reported error at most 10° is required for the alignment message.

On the Samsung Galaxy S24+ (2026-12-20), the rotation vector can report `-1` for the [heading error](https://developer.android.com/reference/android/hardware/SensorEvent) even with high magnetometer status. A sensor quality flag cannot be converted into a margin of error. In this case only approximate turns are shown, rounded to five degrees. Two calculations using the same distorted magnetic field can agree and still point the wrong way.

## Verification

Run the focused Gradle tests for `QiblaGuideTest`, `PrayerFlowTest`, `PrayerTimesTest`, `PrayerScheduleTest` and `PrivacyClaimTest`. The start route is `qibla`. On hardware check the Overview and prayer entry points, compare a level phone to an independent true-north reference, turn through north, tilt it, switch to the diagram and return. Use `adb shell dumpsys sensorservice` to check that the sensor subscriptions end in diagram mode and on exit. A working sensor feed alone cannot verify absolute heading.

For an independent check on the Samsung, open the live compass and leave the phone flat in portrait for four seconds. Run `uv run Code/Development/Device_Checks/Prayer/qibla.py --device SERIAL` and enter the selected place’s coordinates at the hidden prompt. It reads recent diagnostic samples, computes a spherical reference and a WGS84 comparison with GeographicLib, and applies the [World Magnetic Model](https://www.ncei.noaa.gov/products/world-magnetic-model) to two heading estimates. It uses Samsung sensor names and rounded values from the system dump. For physical verification, move away from magnetic cases, speakers and metal, then line the top edge up with an independently surveyed direction.

### Controlled Android checks

Use a disposable `Tatmain_A8` emulator started with `--read-only`. Open the live Qibla page, choose Berlin from the offline city list and run the [emulator check](../../../../Code/Development/Device_Checks/Prayer/emulator_qibla.py) from the repository root.

```bash
uv run Code/Development/Device_Checks/Prayer/emulator_qibla.py --device emulator-5554 Berlin DE --sweep
```

Substitute the emulator serial. The check changes only the virtual sensors. It looks up the chosen city in the bundled list, compares the displayed bearing and distance to GeographicLib, and feeds the [emulator sensors](https://developer.android.com/studio/run/emulator-console) a gravity vector and modeled magnetic field for known headings. Allow time for Android’s rotation vector to settle after each step. The sweep adds tilt, interference, recovery and a turn across north. For another city, select it first and pass its display name and two-letter country code.

On this Android 14 emulator (2026-12-20), the rotation vector supplies zero in the error field. Tatmain treats zero as unusable for confirming alignment. A rounded turn can differ by up to 2.5° from the unrounded angle before sensor and magnetic-model differences. The check allows 3° and expects an approximate result. This exercise cannot validate the absolute heading of a physical phone.

Turning Location off should leave the saved city and diagram usable. Turning it back on should restore **Use my place**. A GPS-only emulator fix may leave the approximate fused provider without a result. Test that timeout separately from a fused test location, and confirm returning to the saved city leaves prayer times unchanged.
