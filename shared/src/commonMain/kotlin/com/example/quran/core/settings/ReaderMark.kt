package com.example.quran.core.settings

import com.example.quran.core.language.words.SettingsChoicesText
import com.example.quran.core.language.words.SharedPlacesText

/**
 * The marks the reader can show between and under the ayat (feature R10), each one a place the metadata knows:
 * where a prostration is made and where a juz, a hizb quarter, a manzil, a ruku or a Mushaf page begins. They are our own
 * labels beside the text, so showing or hiding them never touches the Quran text.
 */
enum class ReaderMark(private val displayNameWords: () -> String, private val descriptionWords: () -> String) {
    Sajdah({ SharedPlacesText.prostration }, { SettingsChoicesText.prostrationLine }),
    Juz({ SharedPlacesText.juz }, { SettingsChoicesText.juzLine }),
    Hizb({ SettingsChoicesText.quarters }, { SettingsChoicesText.quartersLine }),
    Manzil({ SharedPlacesText.manzil }, { SettingsChoicesText.manzilLine }),
    Ruku({ SharedPlacesText.ruku }, { SettingsChoicesText.rukuLine }),
    Page({ SharedPlacesText.page }, { SettingsChoicesText.pageLine });

    val displayName: String get() = displayNameWords()
    val description: String get() = descriptionWords()
}
