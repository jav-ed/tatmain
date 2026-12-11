package com.example.quran.core.prayer.adhan

/** A requested exact alarm has a one-minute delivery window. Missed/early calls are explicit errors, never catch-up audio. */
fun requireTimelyAdhan(scheduledUtcSeconds: Long, nowUtcSeconds: Long) {
    check(nowUtcSeconds - scheduledUtcSeconds in -2..60) {
        "This prayer's adhan was missed or the clock changed (scheduled=$scheduledUtcSeconds, now=$nowUtcSeconds). It is not played late. Open Call to prayer to check the next call."
    }
}

/** A reviewed cue retains at least 750 ms of voice margin. A loose native seek must never skip past that protection. */
fun requireAdhanStartPosition(startMs: Int, actualMs: Int, durationMs: Int) {
    check(startMs in 0..60_000 && startMs < durationMs && actualMs >= 0 && actualMs < durationMs && kotlin.math.abs(actualMs.toLong() - startMs) <= 250) {
        "The phone could not reach the reviewed adhan opening (requested=$startMs ms, reached=$actualMs ms, duration=$durationMs ms). Playback did not start. Try another recording."
    }
}
