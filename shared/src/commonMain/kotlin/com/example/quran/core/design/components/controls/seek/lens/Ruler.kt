package com.example.quran.core.design.components.controls.seek.lens

import kotlin.math.ceil

/**
 * One tick of the ruler of the lens: the [step] it stands for, how far it is from the middle of the ruler ([offsetDp], negative to the left), how long it is ([level] is the index in [Ruler.UNITS], a
 * longer tick for a larger unit) and how plainly it shows ([alpha] from 0 to 1: a level fades in as the ticks grow apart). [isEnd] marks the first and the last step, which are always shown.
 */
data class RulerTick(val step: Int, val offsetDp: Float, val level: Int, val alpha: Float, val isEnd: Boolean)

/** A number under the ruler: the [step] it names and how far it is from the middle ([offsetDp]). */
data class RulerLabel(val step: Int, val offsetDp: Float)

/** What the ruler draws for one position: the ticks (the smaller units first, so a longer tick lies over a shorter one at the same place) and the numbers. */
class RulerMarks(val ticks: List<RulerTick>, val labels: List<RulerLabel>)

/**
 * The ruler of the lens above a seek bar: the steps of the bar as ticks and numbers around the middle, where a pointer stands that does not move while the ruler does. It is the zoomed view of the bar: the
 * closer the finger steers (see [ScrubGear]) the further apart the ticks stand. It is made like the rulers of a drawing program: a tick stands for 1, 2, 5, 10, 20, 50 ... steps, a unit shows once its ticks
 * are far enough apart to tell (it fades in between [FAINT_DP] and [SOLID_DP]), and the numbers stand at the smallest unit that leaves [LABEL_GAP_DP] between two of them. So the same ruler says "every ayah,
 * a number at each fifth" under a finger that steers one ayah, and "every tenth, a number at each fiftieth" under one that steers the whole surah, with nothing in it that knows what a step is.
 * Pure arithmetic, tested without a screen.
 */
object Ruler {
    /** The sizes of a tick, from one step up: the usual 1, 2, 5 of a ruler, ten times over. */
    val UNITS = intArrayOf(1, 2, 5, 10, 20, 50, 100, 200)

    /** The ticks of a unit appear when they are this far apart (dp) ... */
    const val FAINT_DP = 5f

    /** ... and are fully there at this distance. */
    const val SOLID_DP = 10f

    /** Two numbers are at least this far apart (dp): the width of "286" and some air. */
    const val LABEL_GAP_DP = 46f

    // A unit counts as the finest one the eye reads when its ticks are this far apart; a finger passing one of them is what the phone ticks for.
    private const val READABLE_DP = 8f

    /**
     * The marks for a ruler whose middle stands at [position] (a fraction of a step), with [dpPerStep] between two steps, over the steps [min] to [max], as far to each side as [halfWidthDp]. Nothing is
     * drawn before [min] or after [max]: the ends of the surah are felt as ends.
     */
    fun marks(position: Float, dpPerStep: Float, min: Int, max: Int, halfWidthDp: Float): RulerMarks {
        require(dpPerStep > 0f) { "A ruler needs room between its steps, got $dpPerStep dp" }
        require(max >= min) { "A ruler needs a last step ($max) that is not before its first ($min)" }
        val low = maxOf(min.toFloat(), position - halfWidthDp / dpPerStep)
        val high = minOf(max.toFloat(), position + halfWidthDp / dpPerStep)
        val ticks = mutableListOf<RulerTick>()
        UNITS.forEachIndexed { level, unit ->
            val alpha = smooth(FAINT_DP, SOLID_DP, unit * dpPerStep)
            if (alpha > 0f) multiplesOf(unit, low, high) { step -> ticks += RulerTick(step, (step - position) * dpPerStep, level, alpha, isEnd = false) }
        }
        for (end in intArrayOf(min, max)) {
            if (end.toFloat() in low..high) ticks += RulerTick(end, (end - position) * dpPerStep, UNITS.lastIndex, 1f, isEnd = true)
        }
        val labelUnit = UNITS.firstOrNull { it * dpPerStep >= LABEL_GAP_DP } ?: UNITS.last()
        val labels = mutableListOf<RulerLabel>()
        multiplesOf(labelUnit, low, high) { step -> labels += RulerLabel(step, (step - position) * dpPerStep) }
        return RulerMarks(ticks, labels)
    }

    /** The smallest unit whose ticks are plainly apart at [dpPerStep]: the grain of the ruler, and so of the light ticks the phone gives while the finger passes them. */
    fun finestUnit(dpPerStep: Float): Int = UNITS.firstOrNull { it * dpPerStep >= READABLE_DP } ?: UNITS.last()

    // Every multiple of the unit from [low] to [high], the first one at or after [low].
    private inline fun multiplesOf(unit: Int, low: Float, high: Float, each: (Int) -> Unit) {
        var step = ceil(low / unit).toInt() * unit
        while (step <= high) {
            each(step)
            step += unit
        }
    }

    // 0 up to the first edge, 1 from the second, and an eased slope between, so a unit does not pop in.
    private fun smooth(from: Float, to: Float, value: Float): Float {
        val share = ((value - from) / (to - from)).coerceIn(0f, 1f)
        return share * share * (3f - 2f * share)
    }
}
