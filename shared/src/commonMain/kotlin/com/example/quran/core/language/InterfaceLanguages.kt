package com.example.quran.core.language

import com.example.quran.core.language.words.InterfaceLanguage

/** The form of a counted sentence this language takes for [count], by its plural rule in words/languages.json. */
internal fun InterfaceLanguage.formOf(count: Int): String = when (plural) {
    "one-other" -> if (count == 1) "one" else "other"
    else -> error("The plural rule \"$plural\" of $this is not written yet")
}

/** Which language the app speaks and which it offers. What the reader chose is in the settings; this knows the phone and the build. */
object InterfaceLanguages {
    /** The language of the phone ("de"). Each platform sets it at its start; English where nobody does, so a test reads the same words on every machine. */
    var phoneTag: String = InterfaceLanguage.English.tag

    /** Whether a language that is right to left and not complete is offered. Only a test build does: English sentences stand wrong in a mirrored page. */
    var offersUnfinished: Boolean = false

    /** What the reader can pick. A left to right language that is still being translated is offered and says so. */
    val offered: List<InterfaceLanguage> get() = InterfaceLanguage.entries.filter { it.complete || !it.rightToLeft || offersUnfinished }

    /** What the app speaks while the reader chose nothing. Only a complete language: nobody should meet half a translation after an update without having asked for it. */
    val forPhone: InterfaceLanguage get() = InterfaceLanguage.entries.firstOrNull { it.complete && it.tag == phoneTag } ?: InterfaceLanguage.English

    /** What the first question of the app has selected: the language of the phone, also when parts of it are still English, because the reader is being asked. Null where we do not have it. */
    val suggested: InterfaceLanguage? get() = offered.firstOrNull { it.tag == phoneTag }
}
