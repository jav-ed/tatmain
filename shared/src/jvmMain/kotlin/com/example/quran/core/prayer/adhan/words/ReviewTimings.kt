package com.example.quran.core.prayer.adhan.words

import com.example.quran.core.prayer.adhan.AdhanVoices
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Offscreen review reads the same checked exports without putting any draft starts in the app. */
class ReviewTimings(private val assets: File) : TimingSource() {
    internal override suspend fun current(id: String): ListeningTimeline = withContext(Dispatchers.IO) {
        val voice = AdhanVoices.byId(id)
        ListeningTimeline.decoder().decode(voice, File(assets, "Timings/Adhan/$id-v1.json").readText())
    }
}
