package com.example.quran.core.audio.spoken

import com.example.quran.core.language.words.PlayerQueueText
import com.example.quran.core.language.words.SharedPlacesText

/**
 * What the player says about ayat whose translation is not heard (Project_Manag/Docs/Spoken_Translations/voices.md, "Ayat a reading lacks"). [alone]: only the translation is heard, so the ayah is
 * passed over; otherwise it is recited as always and only its translation is left away.
 */
internal fun notReadNote(ayat: List<Int>, alone: Boolean): String? = if (ayat.isEmpty()) null else PlayerQueueText.notRead(named(ayat), instead(ayat, alone))

/** The same for files that are not at their source as the app knows them: taken away, or changed. Found only while listening. */
internal fun notFoundNote(ayat: List<Int>, alone: Boolean): String? =
    if (ayat.isEmpty()) null else PlayerQueueText.notFound(named(ayat), instead(ayat, alone))

/** The same for files the listener has not downloaded, where nothing is streamed ([SpokenLibrary.streams]). Nothing is wrong with the reading, so it says what helps. */
internal fun notHereNote(voice: TranslationVoice, ayat: List<Int>, alone: Boolean): String? =
    if (ayat.isEmpty()) null else PlayerQueueText.ayatNotHere(voice.languageName, named(ayat), instead(ayat, alone))

private fun named(ayat: List<Int>): String = when {
    ayat.size == 1 -> SharedPlacesText.ayahInSentence(ayat.single())
    ayat.last() - ayat.first() == ayat.size - 1 -> SharedPlacesText.ayatInSentence(ayat.first(), ayat.last())
    else -> SharedPlacesText.ayatListed(ayat.joinToString())
}

private fun instead(ayat: List<Int>, alone: Boolean): String = when {
    alone -> if (ayat.size == 1) PlayerQueueText.oneLeftOut else PlayerQueueText.manyLeftOut
    else -> if (ayat.size == 1) PlayerQueueText.oneRecited else PlayerQueueText.manyRecited
}
