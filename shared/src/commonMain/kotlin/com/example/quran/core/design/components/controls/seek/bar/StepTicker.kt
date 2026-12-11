package com.example.quran.core.design.components.controls.seek.bar

import kotlin.math.floor
import kotlin.time.TimeSource

/**
 * Says when the finger on a ruler has passed a tick, so the phone can give a light tick of its own for it. A tick is felt each time the position crosses into another cell of [Ruler.finestUnit]
 * steps: every ayah under a finger that steers one ayah, every tenth under one that steers the whole surah, so what is felt is what is seen. A hand that moves fast would turn that into a buzz,
 * so two ticks are at least [minGapMillis] apart (a crossing that falls inside the gap is skipped, not saved up for later), and the unit changing while the finger goes up or down never ticks by itself.
 * [now] is the time in milliseconds and can be replaced by a check.
 */
internal class StepTicker(private val minGapMillis: Long = MIN_GAP_MILLIS, private val now: () -> Long = ::monotonicMillis) {
    private var unit = 0
    private var cell = 0
    private var lastAt = Long.MIN_VALUE

    /** Starts at [position]: where the finger came down is no tick. */
    fun reset(position: Float, unit: Int) {
        this.unit = unit
        cell = cellOf(position, unit)
    }

    /** True when [position] has crossed into another cell of [unit] steps and the last tick is long enough ago. */
    fun crossed(position: Float, unit: Int): Boolean {
        if (unit != this.unit) {
            reset(position, unit)
            return false
        }
        val current = cellOf(position, unit)
        if (current == cell) return false
        cell = current
        val at = now()
        if (lastAt != Long.MIN_VALUE && at - lastAt < minGapMillis) return false
        lastAt = at
        return true
    }

    private fun cellOf(position: Float, unit: Int): Int = floor(position / unit).toInt()

    private companion object {
        const val MIN_GAP_MILLIS = 28L
    }
}

private val origin = TimeSource.Monotonic.markNow()

private fun monotonicMillis(): Long = origin.elapsedNow().inWholeMilliseconds
