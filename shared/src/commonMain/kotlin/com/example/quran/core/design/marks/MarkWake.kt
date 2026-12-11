package com.example.quran.core.design.marks

import com.example.quran.core.design.motion.Motion
import kotlin.math.PI
import kotlin.math.sin

/**
 * How a part of a mark moves when its emblem wakes (block Z-D15 of the duas redesign, Project_Manag/Docs/Dua/Redesign/emblems_And_Motion.md): the leaves sway, the flame flickers, the rings spread, the drop
 * falls, the cell in the middle pulses, the short rays shine, the ring of the moon breathes. A part with [None] stands still. Every movement begins and ends at rest, so a wake leaves the mark exactly as it found
 * it and nothing jumps when it starts or ends. The amounts are set for the smallest place an emblem stands in (the 44 dp medallion of the hero, where a unit of the 100 wide frame is a third of a dp): a part that
 * moves less than about a dp there is not seen, which is what the first amounts did to the flame and the rays.
 */
enum class Wake { None, Sway, Flicker, Spread, Fall, Pulse, Shine, Breathe }

/** How long one wake lasts: the celebration movement of the app, once and never in a loop. */
const val MARK_WAKE_MILLIS = Motion.CELEBRATION_MILLIS

/** One frame of a wake: the turn in degrees, the stretch along each axis (1 is none) and the shift down, in the frame of the mark ([MARK_FRAME] wide). */
class WakeFrame(val degrees: Float, val scaleX: Float, val scaleY: Float, val shiftY: Float)

private val AT_REST = WakeFrame(0f, 1f, 1f, 0f)

// 0 at both ends of the range and 1 in the middle, 0 outside it: the shape every movement is made of, so each one starts and ends at rest.
private fun bump(x: Float): Float = if (x <= 0f || x >= 1f) 0f else sin(PI.toFloat() * x)

private const val TWO_PI = 2f * PI.toFloat()

private const val SWAY_DEGREES = 9f
private const val SWAY_TURNS = 2f
private const val SWAY_LAG = 0.8f
private const val FLICKER_HEIGHT = 0.24f
private const val FLICKER_WIDTH = 0.1f
private const val FLICKER_LEAN = 5f
private const val FLICKER_LEAN_LAG = 1.2f
private const val FLICKER_TURNS = 3f
private const val FLICKER_LAG = 1.7f
private const val SPREAD_BY = 0.22f
private const val SPREAD_START = 0.3f
private const val SPREAD_LAG = 0.1f
private const val SPREAD_SPAN = 0.5f
private const val FALL_DISTANCE = 7f
private const val FALL_LIFT_END = 0.3f
private const val FALL_END = 0.55f
private const val PULSE_BY = 0.3f
// The rays are about five units long, so they swell much more, in relation to their size, to be seen at all.
private const val SHINE_BY = 0.8f
private const val SWELL_LAG = 0.04f
private const val SWELL_SPAN = 0.6f
private const val BREATHE_BY = 0.09f

/**
 * The frame of [wake] at [progress] (0 to 1 over the run of [MARK_WAKE_MILLIS]). [order] is the number of this part among the parts that move the same way, so the leaves of a branch, the rays of a sun and
 * the rings of the water do not move in step: each begins a little after the one before, and the last one still ends before the run does.
 */
fun wakeFrame(wake: Wake, progress: Float, order: Int): WakeFrame {
    val p = progress.coerceIn(0f, 1f)
    return when (wake) {
        Wake.None -> AT_REST
        // A leaf turns about its base, to one side and then the other, quieter as it goes.
        Wake.Sway -> WakeFrame(SWAY_DEGREES * bump(p) * sin(TWO_PI * SWAY_TURNS * p + order * SWAY_LAG), 1f, 1f, 0f)
        // A flame stretches and narrows a few times about its foot, each flame out of step with the other, and leans to one side and the other a little behind its stretch, so it wavers and does not only grow.
        Wake.Flicker -> {
            val phase = TWO_PI * FLICKER_TURNS * p + order * FLICKER_LAG
            val lick = bump(p) * (0.5f + 0.5f * sin(phase))
            WakeFrame(FLICKER_LEAN * bump(p) * sin(phase - FLICKER_LEAN_LAG), 1f - FLICKER_WIDTH * lick, 1f + FLICKER_HEIGHT * lick, 0f)
        }
        // A ring widens and settles, one after another from the inside out.
        Wake.Spread -> {
            val start = (SPREAD_START + order * SPREAD_LAG).coerceAtMost(1f - SPREAD_SPAN)
            val scale = 1f + SPREAD_BY * bump((p - start) / SPREAD_SPAN)
            WakeFrame(0f, scale, scale, 0f)
        }
        // The drop lifts a little, slowly, and then falls back faster than it rose.
        Wake.Fall -> {
            val lift = when {
                p < FALL_LIFT_END -> (p / FALL_LIFT_END).let { it * it * (3f - 2f * it) }
                p < FALL_END -> 1f - ((p - FALL_LIFT_END) / (FALL_END - FALL_LIFT_END)).let { it * it }
                else -> 0f
            }
            WakeFrame(0f, 1f, 1f, -FALL_DISTANCE * lift)
        }
        // A cell swells and settles.
        Wake.Pulse -> swell(PULSE_BY, p, order)
        // A ray swells and settles, one after another round the sun.
        Wake.Shine -> swell(SHINE_BY, p, order)
        // The ring of the moon swells once and eases back, like a breath.
        Wake.Breathe -> (1f + BREATHE_BY * bump(p)).let { WakeFrame(0f, it, it, 0f) }
    }
}

// A part that swells by [by] about its middle and settles, begun a little after the part before it ([order]) and over the share SWELL_SPAN of the run, so the last of ten still ends before the run does.
private fun swell(by: Float, p: Float, order: Int): WakeFrame {
    val start = (order * SWELL_LAG).coerceAtMost(1f - SWELL_SPAN)
    val scale = 1f + by * bump((p - start) / SWELL_SPAN)
    return WakeFrame(0f, scale, scale, 0f)
}
