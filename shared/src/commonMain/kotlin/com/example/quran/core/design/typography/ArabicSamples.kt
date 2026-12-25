package com.example.quran.core.design.typography

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.text.ArabicScript
import com.example.quran.core.model.Quran

/**
 * The Bismillah in every script (the text of 1:1, exactly as imported), set by the app once the Quran text is here: what the choice of an Arabic style is shown in (feature R18),
 * so a reader sees each script in its own font before choosing it. It is null while the text is on its way, and the choice then shows no sample: there is none to invent, the Quran text is
 * never typed by us. A screen drawn outside the app stops with an error.
 */
val LocalArabicSamples = staticCompositionLocalOf<Map<ArabicScript, String>?> { error("The Arabic samples are set by the app, with a value or with null while the Quran text is on its way") }

/** The samples of [quran], read once for as long as it is the same Quran. */
@Composable
fun rememberArabicSamples(quran: Quran): Map<ArabicScript, String> = remember(quran) {
    ArabicScript.entries.associateWith { quran.arabicIn(it).ayah(AyahRef(1, 1)) }
}
