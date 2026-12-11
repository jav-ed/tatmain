package com.example.quran.core.design.components.controls.seek.lens

import kotlin.math.exp
import kotlin.math.ln

/**
 * How a finger steers a seek bar that has many steps. The 286 ayat of Al-Baqarah on a bar 330 dp wide are about 1 dp each, less than a fingertip can aim at: to land on ayah 10 from the first the finger
 * would have to move 11 dp. So the bar has two ways, and the finger chooses between them by how high it is. On the bar it steers the whole surah (one step is the width of the bar divided by the steps, as
 * it always was). Moved up from the bar, over the ruler of the lens, the steering zooms in: the finest is one step for [FINEST_DP_PER_STEP] dp of finger travel, which is the spacing of the ticks of the ruler,
 * so there the ruler moves exactly as far as the finger does. In between it blends smoothly, so a finger on its way up never meets a gear that jumps.
 *
 * The rule is one pure function of the height of the finger and the width of the bar, so it is tested without a screen and tuned here alone. Nothing in it knows what a step is: the same rule serves
 * the ayat of a surah and anything else that is counted in whole steps.
 */
object ScrubGear {
    /** How far above the middle of the bar the finger may go before the steering starts to get finer: a little wobble of the thumb changes nothing. */
    const val DEAD_DP = 12f

    /** The height at which the steering is as fine as it gets: the finger is then on the ruler of the lens, which stands this high above the bar. */
    const val FULL_DP = 64f

    /** At the finest one step is this many dp of finger travel, the room between two ticks of the ruler: 10 ayat are a hand's width, and one ayah is easy to aim at. */
    const val FINEST_DP_PER_STEP = 14f

    /**
     * A bar zooms only when the finest steering is at least this many times finer than the bar: a surah of 20 ayat has 16 dp for each on a bar of 330, and a zoom that would barely change anything is
     * a bar that behaves oddly for no gain.
     */
    const val MIN_ZOOM_FACTOR = 2f

    /** How far the steering has zoomed in for a finger [liftDp] above the middle of the bar: 0 on the bar and under it, 1 from [FULL_DP] up, eased in between so the change has no corner. */
    fun zoom(liftDp: Float): Float {
        val share = ((liftDp - DEAD_DP) / (FULL_DP - DEAD_DP)).coerceIn(0f, 1f)
        return share * share * (3f - 2f * share)
    }

    /** True when a bar with [coarseDpPerStep] dp for each step can be zoomed ([MIN_ZOOM_FACTOR]); a short surah has no zoom and no hint about one. */
    fun canZoom(coarseDpPerStep: Float): Boolean = coarseDpPerStep * MIN_ZOOM_FACTOR <= FINEST_DP_PER_STEP

    /**
     * How many dp of finger travel one step takes at this [zoom]: [coarseDpPerStep] on the bar, [FINEST_DP_PER_STEP] at the most zoomed, and between them the blend of the logarithms, so a quarter
     * of the way up is a quarter of the way in the eye's own measure (twice as fine looks the same everywhere). A bar that cannot be zoomed keeps its own step.
     */
    fun dpPerStep(zoom: Float, coarseDpPerStep: Float): Float {
        require(coarseDpPerStep > 0f) { "A bar needs room for each step, got $coarseDpPerStep dp" }
        if (!canZoom(coarseDpPerStep)) return coarseDpPerStep
        return exp(ln(coarseDpPerStep) + (ln(FINEST_DP_PER_STEP) - ln(coarseDpPerStep)) * zoom.coerceIn(0f, 1f))
    }

    /**
     * Where a finger that moved [dxDp] to the side at a height of [liftDp] takes a bar that stood at [position] (a fraction of a step: the ruler moves smoothly and the step is the nearest whole one
     * when the finger lets go). It never leaves [min] to [max]. The moves add up one by one, so a finger that goes up in the middle of a drag, or comes down again, carries on from where it is.
     */
    fun move(position: Float, dxDp: Float, liftDp: Float, coarseDpPerStep: Float, min: Int, max: Int): Float =
        (position + dxDp / dpPerStep(zoom(liftDp), coarseDpPerStep)).coerceIn(min.toFloat(), max.toFloat())
}
