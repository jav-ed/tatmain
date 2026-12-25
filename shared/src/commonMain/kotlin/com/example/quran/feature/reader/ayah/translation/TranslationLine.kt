package com.example.quran.feature.reader.ayah.translation

import androidx.compose.ui.text.TextStyle

/**
 * One translation under an ayah (feature R7): what it says or why nothing is shown ([slot]), its name in our own words when more than
 * one translation is shown so the reader knows whose words they read ([name], null with one), and the type its language needs ([style]).
 * [explanationsOpen] is the reader's choice to have all explanations stand under the ayah instead of opening them one by one, [openAtFirst] the number of the one the reader was sent to.
 */
class TranslationLine(val slot: TranslationSlot, val name: String?, val style: TextStyle, val explanationsOpen: Boolean = false, val openAtFirst: Int? = null)
