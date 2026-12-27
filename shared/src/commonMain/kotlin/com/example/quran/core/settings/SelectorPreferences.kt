package com.example.quran.core.settings

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.quran.core.design.components.controls.seek.selector.SelectorBackground
import com.example.quran.core.design.components.controls.seek.selector.SelectorChoice
import com.example.quran.core.design.components.controls.seek.selector.SelectorStyle
import com.example.quran.core.language.words.SettingsChoicesText

private val oldSelector = stringPreferencesKey("quick_ayah_selector")
private val preset = stringPreferencesKey("quick_ayah_preset")
private val pictures = SelectorStyle.entries.associateWith { stringPreferencesKey("quick_ayah_background_${it.name}") }

internal fun Preferences.selectorChoice(): SelectorChoice {
    // The two-style release called the mosque with the ribbon Bookmark. Keep that appearance on upgrade.
    val style = this[preset]?.let(SelectorStyle::valueOf) ?: when (val previous = this[oldSelector]) {
        null, SettingsChoicesText.horizon -> SelectorStyle.Horizon
        SettingsChoicesText.bookmark -> SelectorStyle.Dusk
        else -> error("Unknown saved quick ayah selector '$previous' from the two-style release")
    }
    val backgrounds = buildMap {
        for ((key, preference) in pictures) {
            this@selectorChoice[preference]?.let { put(key, SelectorBackground.valueOf(it)) }
        }
    }
    return SelectorChoice(style, backgrounds)
}

internal fun MutablePreferences.saveSelector(choice: SelectorChoice) {
    this[preset] = choice.style.name
    remove(oldSelector)
    for ((style, preference) in pictures) {
        val picture = choice.backgrounds[style]
        if (picture == null) remove(preference) else this[preference] = picture.name
    }
}
