package com.example.quran.core.prayer.qibla

import com.example.quran.core.prayer.qibla.CompassReading.Issue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

/** Stop immediately, then require a continuous run of good samples before showing the needle again. */
class CompassGuard {
    private var blocked: Issue? = null
    private var clearSince: Long? = null
    private var previousSample: Long? = null

    fun stale(): Issue = block(Issue.Stale)

    fun check(nowNanos: Long, upright: Double, fieldRatio: Double, reliable: Boolean, errorDegrees: Double?): Issue? {
        val previous = previousSample
        previousSample = nowNanos
        if (previous != null && nowNanos - previous !in 0L..500_000_000L) clearSince = null

        // Wider margins on recovery keep jitter around a boundary from alternating between screens.
        val fieldLimit = if (blocked == Issue.Interference) 0.15 else 0.20
        val tiltLimit = if (blocked == Issue.Tilted) 30 else 35
        val issue = when {
            !upright.isFinite() || !fieldRatio.isFinite() -> Issue.Uncertain
            abs(fieldRatio - 1) > fieldLimit -> Issue.Interference
            upright < cos(tiltLimit * PI / 180) -> Issue.Tilted
            !reliable || (errorDegrees != null && errorDegrees > 15) -> Issue.Uncertain
            else -> null
        }
        if (issue != null) return block(issue)
        val reason = blocked ?: return null
        val since = clearSince ?: nowNanos.also { clearSince = it }
        if (nowNanos - since < 1_200_000_000L) return reason
        blocked = null
        clearSince = null
        return null
    }

    private fun block(reason: Issue): Issue {
        clearSince = null
        blocked = reason
        return reason
    }
}
