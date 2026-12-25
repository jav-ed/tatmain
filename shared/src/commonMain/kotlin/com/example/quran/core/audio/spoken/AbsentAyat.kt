package com.example.quran.core.audio.spoken

/**
 * What the player says about ayat whose translation is not heard (Project_Manag/Docs/Spoken_Translations/voices.md, "Ayat a reading lacks"). [alone]: only the translation is heard, so the ayah is
 * passed over; otherwise it is recited as always and only its translation is left away.
 */
internal fun notReadNote(ayat: List<Int>, alone: Boolean): String? = if (ayat.isEmpty()) null else "This reading does not have ${named(ayat)}, so ${instead(ayat, alone)}."

/** The same for files that are not at their source as the app knows them: taken away, or changed. Found only while listening. */
internal fun notFoundNote(ayat: List<Int>, alone: Boolean): String? =
    if (ayat.isEmpty()) null else "The translation of ${named(ayat)} could not be found at its source, so ${instead(ayat, alone)}."

/** The same for files the listener has not downloaded, where nothing is streamed ([SpokenLibrary.streams]). Nothing is wrong with the reading, so it says what helps. */
internal fun notHereNote(voice: TranslationVoice, ayat: List<Int>, alone: Boolean): String? =
    if (ayat.isEmpty()) null else "The ${voice.language} of ${named(ayat)} is not on this phone yet, so ${instead(ayat, alone)}. Download it to hear it."

private fun named(ayat: List<Int>): String = when {
    ayat.size == 1 -> "ayah ${ayat.single()}"
    ayat.last() - ayat.first() == ayat.size - 1 -> "ayat ${ayat.first()} to ${ayat.last()}"
    else -> "ayat ${ayat.joinToString()}"
}

private fun instead(ayat: List<Int>, alone: Boolean) = (if (ayat.size == 1) "it is " else "they are ") + if (alone) "left out" else "only recited"
