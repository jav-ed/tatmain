# Qibla

Open **Overview → Qibla**, the compass in the Prayer times header or the Qibla row below the month. The number is the clockwise bearing from true north. The large turn is relative to the **top edge of the screen**. A full dial keeps north and the target visible even when the target is behind you. **View north-up diagram** stops the sensors. Match its north to a map.

## Place and direction

The page starts from the saved prayer place, which can be a different city from the one you are in. **Change prayer place** opens the offline city list, saved places and coordinates. It changes prayer times too. **Use my place** on the finder requests one approximate reading for this page only. It never writes the result to the prayer settings. [Place and privacy](location_And_Privacy.md) covers the platform services.

Android accepts a fix at most one minute old and waits up to twenty seconds. A check expires after five minutes on the page. A failed check gives the reason and lets the reader explicitly return to the saved place. Android reports an estimated [horizontal radius](https://developer.android.com/reference/android/location/Location#getAccuracy()), which describes the place. It cannot tell which way the screen points.

The shared finder uses the existing Adhan great-circle bearing. At the Kaaba, the opposite point on Earth and the poles, there is no useful single bearing for this instrument. The same applies close to either end when the source radius could shift the bearing by more than about five degrees. The finder uses a 100 m minimum exclusion, and assumes a kilometre of uncertainty for a city centre or a rounded device place. This is a precaution, not a measured radius. In particular, the offline Makkah entry represents the Kaaba itself. The small rounding difference must never yield a turn instruction.

## Android compass

Since 2026-12-20 the Android finder uses the [rotation vector](https://developer.android.com/reference/android/hardware/SensorEvent) and a magnetometer while the activity is resumed. It [remaps the display axes](https://developer.android.com/develop/sensors-and-location/sensors/sensors_overview), adds local [magnetic declination](https://developer.android.com/reference/android/hardware/GeomagneticField) and filters heading changes across north by the shortest arc. No camera, internet or precise location permission is required. Other platforms have the north-up diagram.

Tatmain hides the needle for a tilt above 35°, missing samples for two seconds, poor sensor status, an estimated heading error above 15° or a measured field more than 15 µT from the model. These are product thresholds. Local interference can still go undetected. A figure eight can help [calibrate the compass](https://support.google.com/maps/answer/2839911?co=GENIE.Platform%3DAndroid&hl=en-GB). When the phone gives no angular error estimate, the turn is approximate and the finder never claims alignment. A stable near-zero turn with reported error at most 10° is required for the alignment message.

## Verification

Run the focused Gradle tests for `QiblaGuideTest`, `PrayerFlowTest`, `PrayerTimesTest`, `PrayerScheduleTest` and `PrivacyClaimTest`. The start route is `qibla`. On hardware check the Overview and prayer entry points, compare a level phone to an independent true-north reference, turn through north, tilt it, switch to the diagram and return. Use `adb shell dumpsys sensorservice` to check that the sensor subscriptions end in diagram mode and on exit. A working sensor feed alone cannot verify absolute heading.
