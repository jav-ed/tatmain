package com.example.quran.feature.prayer.adhan

import com.example.quran.core.language.words.PrayerAdhanPlayerText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.prayer.adhan.words.ours.AdhanPhrase
import com.example.quran.core.prayer.adhan.words.ours.AdhanText
import com.example.quran.core.prayer.adhan.words.ListeningTimeline
import com.example.quran.core.prayer.model.Prayer

/** Never estimate a word or repeat a Fajr-only phrase on a regular recording. */
internal sealed interface AdhanShown {
    class Timed(val timeline: ListeningTimeline) : AdhanShown
    class Whole(val lines: List<AdhanPhrase>) : AdhanShown

    companion object {
        fun untimed(text: AdhanText, prayer: Prayer?, includesFajr: Boolean): Whole? {
            val lines = text.words.phrases.filter { it.id != "salatu-khayr" || (prayer == Prayer.FAJR && includesFajr) }
            return if (lines.isEmpty()) null else Whole(lines)
        }
    }
}

object AdhanWords {
    val CALL: String get() = PrayerAdhanPlayerText.theCall
    val STOP: String get() = PrayerAdhanPlayerText.stopAndClose
    val CLOSE: String get() = SharedActionsText.done
    val ENDED: String get() = PrayerAdhanPlayerText.ended
}
