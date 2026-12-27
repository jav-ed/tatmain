package com.example.quran.core.prayer.adhan

import com.example.quran.core.language.words.PrayerCallPermissionsText

/** A requested exact alarm has a one-minute delivery window. Missed/early calls are explicit errors, never catch-up audio. */
fun requireTimelyAdhan(scheduledUtcSeconds: Long, nowUtcSeconds: Long) {
    check(nowUtcSeconds - scheduledUtcSeconds in -2..60) {
        PrayerCallPermissionsText.lateAdhan(scheduledUtcSeconds, nowUtcSeconds)
    }
}

/** A reviewed cue retains at least 750 ms of voice margin. A loose native seek must never skip past that protection. */
fun requireAdhanStartPosition(startMs: Int, actualMs: Int, durationMs: Int) {
    check(startMs in 0..60_000 && startMs < durationMs && actualMs >= 0 && actualMs < durationMs && kotlin.math.abs(actualMs.toLong() - startMs) <= 250) {
        PrayerCallPermissionsText.openingNotReached(startMs, actualMs, durationMs)
    }
}
