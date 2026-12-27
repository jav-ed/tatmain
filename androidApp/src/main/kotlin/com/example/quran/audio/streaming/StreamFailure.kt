package com.example.quran.audio.streaming

import com.example.quran.core.language.words.PlayerQueueText
import java.io.IOException

/** Reader wording stays separate from the exact source/range/hash diagnostic retained in native error logs. */
internal class StreamFailure(val words: String, diagnostic: String) : IOException(diagnostic)

internal fun Throwable.streamWords(): String = generateSequence(this) { it.cause }.filterIsInstance<StreamFailure>().firstOrNull()?.words
    ?: PlayerQueueText.recordingFailed
