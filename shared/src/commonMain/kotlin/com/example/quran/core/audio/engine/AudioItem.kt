package com.example.quran.core.audio.engine

/**
 * One unchanged source file, optionally limited to [clip], with the words shown by a lock screen or notification.
 * [voice] is the id of the reciter or of the translation voice, which decides how loud it is played (`VoiceLoudness`).
 * [ayahStarts] retains source timing metadata for continuous recordings; ayah/span navigation belongs to the controller.
 */
data class AudioItem(
    val file: String,
    val title: String,
    val subtitle: String,
    val voice: String,
    val ayahStarts: List<Long> = emptyList(),
    val clip: AudioClip? = null,
    /** True only for one ayah, whether a file or an explicitly bounded slice. Never loop a whole recording as one ayah. */
    val repeatableAyah: Boolean = ayahStarts.isEmpty(),
    /** Present only for a pinned provider source handled by a platform's streaming/cache adapter. */
    val stream: com.example.quran.core.audio.streaming.StreamSource? = null,
) {
    init { require(stream == null || file == stream.url) { "Stream source differs from queued address: $file" } }

    val startMillis: Long get() = clip?.startMillis ?: 0L

    fun requirePosition(millis: Long) {
        require(millis >= 0) { "Negative audio position $millis ms in $file" }
        clip?.requirePosition(millis)
    }
}
