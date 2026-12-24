package com.example.quran.core.translations.mistakes

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import kotlin.math.abs

// Our own words about a known mistake, for every place that names one: the reader, a copied ayah, the page of all of them. Calm and exact, and never as if we had found every mistake (owner, 2026-12-24).

const val KNOWN_MISTAKES_TITLE = "Known mistakes"

/**
 * Why a translation with a mistake is offered, in short; the page of the known mistakes says it in full. The owner's thought and largely their words (2026-12-24): nothing here says that something
 * has been reported, only that what we find is, inshallah.
 */
const val WHY_IT_IS_STILL_HERE = "A wrong translation is a serious matter. We still offer this text, because far more in it is sound and beneficial. We do not correct the words ourselves, because " +
    "they belong to those who translated them. Mistakes we find are inshallah reported to the publishers."

/** The one line above the words at [ref]. */
fun KnownMistake.lineAt(ref: AyahRef): String = when (kind) {
    MistakeKind.Other -> "These words belong to ${checkNotNull(shownAt(ref))}."
    MistakeKind.Empty -> "The translation is missing here."
    MistakeKind.Cut -> "A part is missing here."
    MistakeKind.Joined -> "This ayah and the one beside it stand together."
    MistakeKind.Divided -> "A part stands at the ayah beside it."
    MistakeKind.Word -> "Some words are not right here."
}

/** What happened there, for somebody who asks. */
fun KnownMistake.explainedAt(ref: AyahRef): String = when (kind) {
    MistakeKind.Other -> if (first == last) "The words that stand here are the translation of ${checkNotNull(shownAt(ref))}." else {
        // The words of this ayah stand as many places back as the run went on, if that is still inside it.
        val own = (ref.ayah - shift).takeIf { it in first.ayah..last.ayah }?.let { " The words for $ref stand at ${ref.surah}:$it." }.orEmpty()
        val side = if (shift < 0) "before" else "after"
        val shown = if (abs(shift) == 1) "the ayah $side it" else "the ayah ${abs(shift)} places $side it"
        "From $first to $last, the words stand at the wrong ayah: each one shows the translation of $shown.$own"
    }
    MistakeKind.Empty -> "This translation has no words for this ayah."
    MistakeKind.Cut -> "A part of the translation of this ayah is missing."
    MistakeKind.Joined -> "The words for this ayah and for the one beside it stand together at one of them."
    MistakeKind.Divided -> "A part of the translation of this ayah stands at the ayah beside it."
    MistakeKind.Word -> "In this translation, some words of this ayah do not say what the Arabic says, or they are missing."
}

/** What is wrong, over a list of the ayat that have it. */
val MistakeKind.heading: String
    get() = when (this) {
        MistakeKind.Other -> "The words of another ayah"
        MistakeKind.Empty -> "No translation"
        MistakeKind.Cut -> "A part is missing"
        MistakeKind.Joined -> "Two ayat stand together"
        MistakeKind.Divided -> "A part stands at the ayah beside it"
        MistakeKind.Word -> "Some words are not right"
    }

/** The place as readers write it: `26:50` or `26:50 to 26:75`. */
val KnownMistake.place: String get() = if (first == last) "$first" else "$first to $last"

/** One line for each ayah of [passage] with a known mistake, for a text or a picture that leaves the app. */
fun TranslationMistakes.noticesFor(passage: SavedPassage): List<String> = (passage.first.ayah..passage.last.ayah).mapNotNull { ayah ->
    val ref = AyahRef(passage.surah, ayah)
    at(ref)?.let { "A known mistake at $ref: ${it.lineAt(ref)}" }
}
