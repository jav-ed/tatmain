package com.example.quran.core.translations.mistakes

import com.example.quran.core.model.AyahRef

/** What is wrong at an ayah. The names are the ones of our list (Quran_Resources, `Code/Translations/known_mistakes.py`). */
enum class MistakeKind(val listed: String) {
    /** The words of another ayah stand there. */
    Other("other"),
    Empty("empty"),
    Cut("cut"),

    /** Two ayat stand together at one of them. */
    Joined("joined"),

    /** A part stands at the ayah beside it, nothing is lost. */
    Divided("divided"),
    Word("word"),
}

/**
 * One mistake we know of in a published translation (owner, 2026-12-24): from ayah [first] to ayah [last] of one surah. The words themselves stay as they were published, and the reader is told
 * (Project_Manag/Docs/Decisions/quran_Text_Boundary.md). For [MistakeKind.Other] it is known whose words stand there: [shows], or for a run how many places on ([shift]).
 */
data class KnownMistake(val kind: MistakeKind, val first: AyahRef, val last: AyahRef = first, val shift: Int = 0, val shows: AyahRef? = null) {
    init {
        require(first.surah == last.surah && first <= last) { "A known mistake lies in one surah: $first to $last" }
        val named = listOf(shift != 0, shows != null).count { it }
        require(named == if (kind == MistakeKind.Other) 1 else 0) { "$first ($kind): the ayah whose words stand there is named once for 'other' and never else" }
    }

    /** The ayah whose words stand at [ref], or null when the mistake is of another kind. */
    fun shownAt(ref: AyahRef): AyahRef? = shows ?: if (shift == 0) null else AyahRef(ref.surah, ref.ayah + shift)
}

/** The mistakes we know of in one translation, in the version that is read. A newer version has none of the old ones. */
class TranslationMistakes(val all: List<KnownMistake>) {
    private val byAyah: Map<AyahRef, KnownMistake> = buildMap {
        for (mistake in all) for (ayah in mistake.first.ayah..mistake.last.ayah) {
            val ref = AyahRef(mistake.first.surah, ayah)
            check(put(ref, mistake) == null) { "$ref is listed twice among the known mistakes" }
        }
    }

    val ayahCount: Int get() = byAyah.size

    fun at(ref: AyahRef): KnownMistake? = byAyah[ref]

    companion object {
        val None = TranslationMistakes(emptyList())
    }
}

/** A known mistake where it is met: at ayah [ref] of the translation [translationId]. */
data class MistakeHere(val translationId: String, val ref: AyahRef, val mistake: KnownMistake)
