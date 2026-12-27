package com.example.quran.feature.dua

import com.example.quran.core.dua.Dua
import com.example.quran.core.language.words.DuasText
import com.example.quran.core.language.words.PlayerControlsText
import com.example.quran.core.language.words.PlayerQueueText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SavedPassage

/**
 * Our own words of the duas section: counts and the lines that say where a dua comes from and what it holds. None of it is text of the Quran. The strings are plain, as a screen reader and a test
 * see them; [DuaLine] sets them so they break well when they are drawn.
 */
internal object DuaWords {
    val TITLE: String get() = SharedPagesText.duas
    val TODAYS: String get() = DuasText.todays
    val SEARCH_HINT: String get() = DuasText.searchHint
    val BROWSE: String get() = SharedActionsText.browse
    val NOTHING_FOUND: String get() = DuasText.nothingFound
    val TRY_FEWER: String get() = DuasText.tryFewer
    val OPEN_IN_READER: String get() = SharedActionsText.openInReader
    val PREVIOUS_DUA: String get() = DuasText.previous
    val NEXT_DUA: String get() = DuasText.next

    /** The small line over the topic's name on the last card of a dua: that card leads back to the topic. */
    val BACK_TO: String get() = DuasText.backTo
    val JUMP_TO_PASSAGE: String get() = DuasText.jumpToPassage
    val CLOSE_PASSAGES: String get() = DuasText.closePassages

    /** The words of the Listen of a passage (and of the whole dua) in its states, and the way to another voice. */
    val LISTEN: String get() = SharedActionsText.listen
    val LISTEN_TO_DUA: String get() = DuasText.listenToAll
    val PAUSE: String get() = SharedActionsText.pause
    val GO_ON: String get() = PlayerQueueText.goOn
    val STARTING: String get() = DuasText.starting
    val TRY_AGAIN: String get() = SharedActionsText.tryAgain
    val CHOOSE_RECITER: String get() = PlayerControlsText.otherReciter

    /** The button that sends a passage out: the reader's own word for it, because it opens the reader's own sheets. */
    val SHARE: String get() = SharedActionsText.share

    /** The heart on the bar of a dua says what a tap will do (as the star of the reader does), and "Your duas" is the section of the first page that holds what was saved. */
    val SAVE: String get() = DuasText.saveThis
    val UNSAVE: String get() = DuasText.removeFromYours
    val YOURS: String get() = DuasText.yours
    val SHOW_FEWER: String get() = DuasText.showFewer

    /** The way to open the rest of "Your duas" where more than three are saved. */
    fun showAll(total: Int): String = DuasText.showAll(total)

    /** What a screen reader says for a button of one passage in a dua of several ("Listen, passage 3"): each of them would otherwise be only "Listen". */
    fun forPassage(word: String, number: Int): String = DuasText.forPassage(word, number)

    /** The ayah that a passage of several ayat is at while it is heard, and where it waits. */
    fun hearingAyah(ayah: Int): String = SharedPlacesText.ayah(ayah)

    fun pausedAtAyah(ayah: Int): String = DuasText.pausedAt(ayah)

    /** The line on the card of a dua that has no translation to show, when the reader chose to see only the translation: the Arabic stays so the card is not empty. */
    val NO_TRANSLATION: String get() = DuasText.noTranslation

    /** The dot between two parts of a line ("Al-Baqara · ayah 5"), and the only place [DuaLine] cuts a line into its parts. */
    const val DOT_BETWEEN = " · "

    fun count(number: Int): String = DuasText.duas(number)

    private fun passageCount(number: Int): String = DuasText.passages(number)

    private fun ayatCount(number: Int): String = SharedPlacesText.ayatCount(number)

    /** The line under the head of the slide of the home: how many duas there are, and that each one says where it comes from. */
    fun headLine(total: Int): String = DuasText.headLine(count(total))

    /** The line at the foot of the first page: the same, as a sentence. */
    fun caption(total: Int): String = DuasText.caption(count(total))

    /** What the field on the page of a topic says it searches. */
    fun searchIn(topic: String): String = DuasText.searchIn(topic)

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
        return if (passage.isSingleAyah) name + DOT_BETWEEN + SharedPlacesText.ayahInSentence(passage.first.ayah) else name + DOT_BETWEEN + SharedPlacesText.ayatInSentence(passage.first.ayah, passage.last.ayah)
    }

    fun times(count: Int): String = if (count == 1) DuasText.sayOnce else DuasText.sayTimes(count)

    /** Where a dua stands among the duas of its topic, between the way to the one before and the card of the one after ("2 of 11"). */
    fun position(number: Int, total: Int): String = SharedPlacesText.of(number, total)

    /** What a screen reader says for the passage the reader is at in a long dua ("Passage 3 of 15"); the pill draws the number and the total apart. */
    fun passageOf(number: Int, total: Int): String = DuasText.passageOf(number, total)
}
