# Lottie and Compottie

**Decision.** The owner approved Compottie on 2026-10-10 for an illustration that genuinely benefits from it. Tatmain is Android-first. Apple testing can follow when we have a Mac. Keep the player out of production until a specific asset justifies it under the [UI helper rules](../../../Decisions/ui_Helpers.md).

## What the phone demonstrated

On 2026-12-14 our [generator](../../../../../Code/Development/Design/MotionLab/art/dawn_formats.py) packaged an original JSON animation in a [dotLottie 2 archive](https://dotlottie.io/spec/2.0/). The [Android adapter](../../../../../Code/Development/Design/MotionLab/src/main/kotlin/Dawn.kt) extracted `a/dawn.json` and drove Compottie 2.3.3's painter from the same clock as the other players. The movement and appearance agreed closely with Canvas in [Tatmain Motion](motion_Lab.md). Compottie spent more CPU on this scene in the [device sample](performance.md).

A dotLottie archive can also carry interaction rules. [Compottie 2.3.3](https://github.com/alexzhirkevich/compottie/blob/2.3.3/README.md#state-machines) documents state machines through the `Lottie` composable, `LottieAnimatable` and `rememberLottieStateMachine`. The prototype exercised timeline playback only. Embedded expressions, other assets, automatic archive loading and state transitions need their own checks.

## When a designer supplies a file

- Verify the licence of the individual asset and review its style beside the actual screen. The player's MIT licence covers the player.
- Keep layer and shape names stable for dynamic theme colors. Consider `compottie-lite` for files without expressions. Check luma mattes, stroke, tint, tritone, text paths and blend modes against the selected version.
- Inspect a reduced motion pose, first playback, scrolling and a shrunk release build. The original 2.3.3 Android core archive was about 1.76 MB before shrinking. The production size delta remains unknown.
- The October 2026 review identified [iOS scrolling hangs](https://github.com/alexzhirkevich/compottie/issues/15), [iPhone start-up jank](https://github.com/alexzhirkevich/compottie/issues/44) and [Android contour edges](https://github.com/alexzhirkevich/compottie/issues/87). Recheck the reports and the exact asset on each target before shipping.

## Why this player

[Compottie](https://github.com/alexzhirkevich/compottie) gives Android, Apple and desktop targets a common Kotlin API. The October review also covered [dotLottie Android](https://github.com/LottieFiles/dotlottie-android) 0.16.0 and [Airbnb Lottie Android](https://github.com/airbnb/lottie-android) 6.7.1. Both require separate Apple integration. The former wraps a Rust core through JNI and ships native libraries per ABI. Its issue tracker included native loading (#127), stack protection (#142 and #52) and packaged asset playback (#81). Reassess those players if a specific file requires features missing from Compottie.
