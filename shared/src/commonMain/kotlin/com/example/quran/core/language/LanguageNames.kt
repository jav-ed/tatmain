package com.example.quran.core.language

/**
 * How a language is called in the language of the app: "German" is "Deutsch" for a German reader. [english] is the name the sources of the translations use; it stays what lists are grouped and
 * remembered by. The names are in words/<language>/translations/languages.json. The list of translations can bring a new language from our server before the app knows it: then its name is said as the
 * source says it, as every sentence that is not translated yet.
 */
fun languageName(english: String): String = Words.say("translations.languages.${english.lowercase()}", english)
