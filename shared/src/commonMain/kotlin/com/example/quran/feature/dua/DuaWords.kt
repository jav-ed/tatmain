package com.example.quran.feature.dua

import com.example.quran.core.dua.Dua
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SavedPassage

/**
 * Our own words of the duas section: counts and the lines that say where a dua comes from and what it holds. None of it is text of the Quran. The strings are plain, as a screen reader and a test
 * see them; [DuaLine] sets them so they break well when they are drawn.
 */
internal object DuaWords {
    const val TITLE = "Duas"
    const val TODAYS = "Today's dua"
    const val SEARCH_HINT = "Search the names of duas"
    const val BROWSE = "Browse"
    const val NOTHING_FOUND = "No dua has that word in its name"
    const val TRY_FEWER = "Try fewer letters."
    const val OPEN_IN_READER = "Open in the reader"
    const val PREVIOUS_DUA = "Previous dua"
    const val NEXT_DUA = "Next dua"

    /** The small line over the topic's name on the last card of a dua: that card leads back to the topic. */
    const val BACK_TO = "Back to"
    const val JUMP_TO_PASSAGE = "Jump to a passage"
    const val CLOSE_PASSAGES = "Close the list of passages"

    /** The words of the Listen of a passage (and of the whole dua) in its states, and the way to another voice. */
    const val LISTEN = "Listen"
    const val LISTEN_TO_DUA = "Listen to the whole dua"
    const val PAUSE = "Pause"
    const val GO_ON = "Go on"
    const val STARTING = "Starting…"
    const val TRY_AGAIN = "Try again"
    const val CHOOSE_RECITER = "Choose another reciter"

    /** The button that sends a passage out: the reader's own word for it, because it opens the reader's own sheets. */
    const val SHARE = "Share"

    /** The heart on the bar of a dua says what a tap will do (as the star of the reader does), and "Your duas" is the section of the first page that holds what was saved. */
    const val SAVE = "Save this dua"
    const val UNSAVE = "Remove from your duas"
    const val YOURS = "Your duas"
    const val SHOW_FEWER = "Show fewer"

    /** The way to open the rest of "Your duas" where more than three are saved. */
    fun showAll(total: Int): String = "Show all $total"

    /** What a screen reader says for a button of one passage in a dua of several ("Listen, passage 3"): each of them would otherwise be only "Listen". */
    fun forPassage(word: String, number: Int): String = "$word, passage $number"

    /** The ayah that a passage of several ayat is at while it is heard, and where it waits. */
    fun hearingAyah(ayah: Int): String = "Ayah $ayah"

    fun pausedAtAyah(ayah: Int): String = "Paused at ayah $ayah"

    /** The line on the card of a dua that has no translation to show, when the reader chose to see only the translation: the Arabic stays so the card is not empty. */
    const val NO_TRANSLATION = "This dua has no translation, so its Arabic is shown."

    /** The dot between two parts of a line ("Al-Baqara · ayah 5"), and the only place [DuaLine] cuts a line into its parts. */
    const val DOT_BETWEEN = " · "

    fun count(number: Int): String = if (number == 1) "1 dua" else "$number duas"

    private fun passageCount(number: Int): String = if (number == 1) "1 passage" else "$number passages"

    private fun ayatCount(number: Int): String = if (number == 1) "1 ayah" else "$number ayat"

    /** The line under the head of the slide of the home: how many duas there are, and that each one says where it comes from. */
    fun headLine(total: Int): String = "${count(total)}, each with the places it comes from"

    /** The line at the foot of the first page: the same, as a sentence. */
    fun caption(total: Int): String = "${headLine(total)}."

    /** What the field on the page of a topic says it searches. */
    fun searchIn(topic: String): String = "Search in $topic"

    /**
     * What a dua is, for the line under its name: its place when it is one passage of the Quran ("Al-Baqara · ayah 201"), how much it holds when it is several ("7 passages · 11 ayat"), and the collection
     * and the number of the Sunnah for a hadith.
     */
    fun sizeLine(dua: Dua, metadata: QuranMetadata): String = when (dua) {
        is Dua.FromQuran -> if (dua.passages.size == 1) passagePlace(dua.passages.single(), metadata) else sizeOf(dua.passages)
        is Dua.FromSunnah -> "${dua.source.collection}$DOT_BETWEEN${dua.source.number}"
    }

    /**
     * What the duas of a topic hold together, after their count ("34 passages · 52 ayat"), or null where there is no passage of the Quran to count (duas of the Sunnah alone). A passage that two duas share is
     * counted in both: the line says what the duas hold, as they hold it.
     */
    fun topicSize(duas: List<Dua>): String? {
        val held = duas.filterIsInstance<Dua.FromQuran>().flatMap { it.passages }
        return if (held.isEmpty()) null else sizeOf(held)
    }

    /** The line under the name of a topic: how many duas it holds and what they hold together ("4 duas · 36 passages · 52 ayat"). */
    fun topicLine(duas: List<Dua>): String = listOfNotNull(count(duas.size), topicSize(duas)).joinToString(DOT_BETWEEN)

    private fun sizeOf(passages: List<SavedPassage>): String = passageCount(passages.size) + DOT_BETWEEN + ayatCount(passages.sumOf { it.ayahCount })

    /** The place of one passage of the Quran: the surah's name and its ayat. */
    fun passagePlace(passage: SavedPassage, metadata: QuranMetadata): String {
        val name = metadata.surah(passage.surah).transliteratedName
        return if (passage.isSingleAyah) "$name${DOT_BETWEEN}ayah ${passage.first.ayah}" else "$name${DOT_BETWEEN}ayat ${passage.first.ayah} to ${passage.last.ayah}"
    }

    fun times(count: Int): String = if (count == 1) "Say it once" else "Say it $count times"

    /** Where a dua stands among the duas of its topic, between the way to the one before and the card of the one after ("2 of 11"). */
    fun position(number: Int, total: Int): String = "$number of $total"

    /** What a screen reader says for the passage the reader is at in a long dua ("Passage 3 of 15"); the pill draws the number and the total apart. */
    fun passageOf(number: Int, total: Int): String = "Passage $number of $total"
}
