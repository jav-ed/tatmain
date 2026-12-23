package com.example.quran.core.audio.spoken

/** What a listener chose to hear: the recitation, each ayah and then its translation, or the translation alone. The translation is never laid over the recitation. */
enum class ListenTo { Arabic, Both, Translation }

/** What sounds: the [recitation], a [translation] read aloud, or both in turns, each ayah first in Arabic. */
data class Heard(val recitation: Boolean = true, val translation: TranslationVoice? = null) {
    init { require(recitation || translation != null) { "Nothing would be heard: neither the recitation nor a translation" } }

    val inTurns: Boolean get() = recitation && translation != null

    /** The voice that is heard with no recitation beside it: then it is named and shown, and never a reciter, who is not heard. */
    val aloneVoice: TranslationVoice? get() = translation?.takeIf { !recitation }

    companion object {
        fun of(choice: ListenTo, voice: TranslationVoice): Heard = when (choice) {
            ListenTo.Arabic -> Heard()
            ListenTo.Both -> Heard(translation = voice)
            ListenTo.Translation -> Heard(recitation = false, translation = voice)
        }
    }
}
