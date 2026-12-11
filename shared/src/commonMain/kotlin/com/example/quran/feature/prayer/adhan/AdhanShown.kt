package com.example.quran.feature.prayer.adhan

/**
 * One phrase of the adhan as the screen shows it: the Arabic as imported from the hadith (Project_Manag/Docs/Azan/Adhan/Words/linker_Words.md, never typed by an agent), our transliteration under it, and
 * our plain meaning, which shows only where the reader asked for it.
 */
class AdhanLine(val arabic: String, val transliteration: String, val meaning: String)

/** What the middle of the adhan screen shows. */
sealed interface AdhanShown {
    /**
     * The phrase being called now, with the one called before it and the one that comes after it, quieter around it (owner, 2026-12-03), as the player shows the ayah recited between its neighbours.
     * The voice has phrase times the owner has heard, so the screen knows them. [before] is null at the first phrase, [after] at the last.
     */
    class Calling(val before: AdhanLine?, val line: AdhanLine, val after: AdhanLine?) : AdhanShown

    /** The voice has no checked phrase times yet, so nothing claims to know which phrase is called: every phrase stands once, in the order of the adhan, as a quiet list. */
    class Whole(val lines: List<AdhanLine>) : AdhanShown {
        init {
            require(lines.isNotEmpty()) { "The whole adhan was asked for with no phrase in it" }
        }
    }
}

/** Our own words of the adhan screen (the names of the prayers come from PrayerNames). */
object AdhanWords {
    const val CALL = "The call to prayer"
    const val STOP = "Stop"
    const val CLOSE = "Close"
    const val ENDED = "The call has ended"
}
