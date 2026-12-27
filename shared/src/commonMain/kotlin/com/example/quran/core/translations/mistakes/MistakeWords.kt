package com.example.quran.core.translations.mistakes

import com.example.quran.core.language.words.ReaderMistakesText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import kotlin.math.abs

// Our own words about a known mistake, for every place that names one: the reader, a copied ayah, the page of all of them. Calm and exact, and never as if we had found every mistake (owner, 2026-12-24).

/**
 * Why a translation with a mistake is offered, in short; the page of the known mistakes says it in full. The owner's thought and largely their words (2026-12-24): nothing here says that something
 * has been reported, only that what we find is, inshallah.
 */
val WHY_IT_IS_STILL_HERE: String get() = ReaderMistakesText.why

/** The one line above the words at [ref]. */
fun KnownMistake.lineAt(ref: AyahRef): String = when (kind) {
    MistakeKind.Other -> ReaderMistakesText.belongTo("${checkNotNull(shownAt(ref))}")
    MistakeKind.Empty -> ReaderMistakesText.missingHere
    MistakeKind.Cut -> ReaderMistakesText.partMissingHere
    MistakeKind.Joined -> ReaderMistakesText.joinedHere
    MistakeKind.Divided -> ReaderMistakesText.dividedHere
    MistakeKind.Word -> ReaderMistakesText.wordsHere
}

/** What happened there, for somebody who asks. */
fun KnownMistake.explainedAt(ref: AyahRef): String = when (kind) {
    MistakeKind.Other -> if (first == last) ReaderMistakesText.areOf("${checkNotNull(shownAt(ref))}") else {
        // The words of this ayah stand as many places back as the run went on, if that is still inside it.
        val own = (ref.ayah - shift).takeIf { it in first.ayah..last.ayah }?.let { " " + ReaderMistakesText.standAt(ref, ref.surah, it) }.orEmpty()
        val places = abs(shift)
        val shown = when {
            shift < 0 -> if (places == 1) ReaderMistakesText.ayahBefore else ReaderMistakesText.placesBefore(places)
            else -> if (places == 1) ReaderMistakesText.ayahAfter else ReaderMistakesText.placesAfter(places)
        }
        ReaderMistakesText.run(first, last, shown, own)
    }
    MistakeKind.Empty -> ReaderMistakesText.noWords
    MistakeKind.Cut -> ReaderMistakesText.partMissing
    MistakeKind.Joined -> ReaderMistakesText.joined
    MistakeKind.Divided -> ReaderMistakesText.divided
    MistakeKind.Word -> ReaderMistakesText.wrongWords
}

/** What is wrong, over a list of the ayat that have it. */
val MistakeKind.heading: String
    get() = when (this) {
        MistakeKind.Other -> ReaderMistakesText.headOther
        MistakeKind.Empty -> ReaderMistakesText.headNone
        MistakeKind.Cut -> ReaderMistakesText.headPart
        MistakeKind.Joined -> ReaderMistakesText.headTogether
        MistakeKind.Divided -> ReaderMistakesText.headDivided
        MistakeKind.Word -> ReaderMistakesText.headWords
    }

/** The place as readers write it: `26:50` or `26:50 to 26:75`. */
val KnownMistake.place: String get() = if (first == last) "$first" else SharedPlacesText.range(first, last)

/** One line for each ayah of [passage] with a known mistake, for a text or a picture that leaves the app. */
fun TranslationMistakes.noticesFor(passage: SavedPassage): List<String> = (passage.first.ayah..passage.last.ayah).mapNotNull { ayah ->
    val ref = AyahRef(passage.surah, ayah)
    at(ref)?.let { ReaderMistakesText.noticeAt(ref, it.lineAt(ref)) }
}
