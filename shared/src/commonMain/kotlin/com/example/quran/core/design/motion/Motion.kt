package com.example.quran.core.design.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable

/**
 * How long the app's own small movements take, so every press, fade and slide has the same rhythm (feature Q13 asks
 * for a budget on motion). Short enough that nothing waits for them, long enough to be seen.
 */
object Motion {
    /** A press, a hover, a chip that changes colour. */
    const val QUICK_MILLIS = 120

    /** An icon that changes, a sheet that opens, a screen that arrives. */
    const val STANDARD_MILLIS = 220

    /** A line or a ring that follows a value as it grows. */
    const val FOLLOW_MILLIS = 300

    /** Something that settles into its place or draws itself: the outline of the download star. Slower than the rest, because the reader watches it. */
    const val SLOW_MILLIS = 420

    /** A thing that is finished fills in: the download star at its end. */
    const val DONE_MILLIS = 520

    /** The rings that go out from a finished thing, the longest movement of the app and only for a finished thing (the celebration of the reading goal takes it too). */
    const val CELEBRATION_MILLIS = 1100

    /** A page that travels to a place of its own accord, such as the reader following the recitation. Slow and eased, never a jump. */
    const val TRAVEL_MILLIS = 600

    /** The sky of the home that changes at a prayer time, while the reader looks at it: it should read as the light changing and not as a screen changing. */
    const val SKY_MILLIS = 2400

    /**
     * One pass of the hand that shows a slide on the home: it arrives at the edge, follows its curve, lifts and leaves, and the sentence that says the slide stays a little longer. The invitation
     * to slide, shown only while the reader has not slid yet, so it is slower than a press: it is meant to be followed by the eye.
     */
    const val HAND_PASS_MILLIS = 1650

    /** A light that crosses a waiting banner, over and over. */
    const val LIGHT_CROSSING_MILLIS = 2600

    /** One full turn of a thing that waits, over and over. Ambient, so it is the slowest. */
    const val SLOW_TURN_MILLIS = 9000
}

/**
 * The spec for a movement of [millis]: a short ease, or no movement at all when the device asks for less motion
 * ([LocalSystemReducesMotion]). Everything that moves because the reader did something should take its spec from here,
 * so the reduce-motion setting reaches it without each place having to ask.
 */
@Composable
fun <T> motionSpec(millis: Int = Motion.STANDARD_MILLIS): FiniteAnimationSpec<T> =
    if (LocalSystemReducesMotion.current) snap() else tween(millis, easing = FastOutSlowInEasing)

/**
 * The glide of a view that a finger let go of while moving it towards where it goes: [distance] pixels are left and the finger moved [speed] pixels a second that way. The glide starts at the
 * finger's own speed and settles like every other movement, so a quick flick carries on instead of stopping and starting again from rest (owner, 2026-12-21: a quick swipe on the home has to
 * work at once). Only for a movement the reader asked for, so the caller leaves it out when the device asks for less motion ([LocalSystemReducesMotion]).
 */
fun fingerGlide(distance: Float, speed: Float): FiniteAnimationSpec<Float> {
    require(distance > 0f && speed > 0f) { "A finger glide needs pixels left to go and a speed towards them, both above 0: got $distance px at $speed px a second" }
    val millis = Motion.STANDARD_MILLIS
    // The slope the glide has to start with to move with the finger, in parts of the way per part of the time. A Bezier easing starts with the slope of its first control point (y1 / x1);
    // the second point is FastOutSlowIn's, so the end settles as every other movement of the app does. y1 stops at 1, which still starts faster than any glide of this length needs.
    val slope = speed * millis / 1000f / distance
    val x1 = 0.3f
    return tween(millis, easing = CubicBezierEasing(x1, (slope * x1).coerceAtMost(1f), 0.2f, 1f))
}
