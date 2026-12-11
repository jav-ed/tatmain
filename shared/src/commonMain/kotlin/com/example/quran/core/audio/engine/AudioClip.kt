package com.example.quran.core.audio.engine

/** Playback bounds inside the unchanged source file. A null end deliberately includes the recording's natural tail. */
data class AudioClip(val startMillis: Long, val endMillis: Long?) {
    init {
        require(startMillis >= 0L && (endMillis == null || endMillis > startMillis)) {
            "Invalid audio clip: start=$startMillis ms, end=$endMillis ms; need 0 <= start < end, or a natural end"
        }
    }

    fun requirePosition(millis: Long) {
        require(millis >= startMillis && (endMillis == null || millis < endMillis)) {
            "Audio seek $millis ms is outside clip [$startMillis, ${endMillis ?: "natural end"})"
        }
    }
}
