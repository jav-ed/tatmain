package com.example.quran.core.design.components.cards

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.theme.QuranTheme

/**
 * The card of a page for everything that is not about time, drawn as the look draws a card ([com.example.quran.core.design.theme.contract.Parts.card]: in the plain parts a rule above and
 * below, owner's pick of 2026-12-11, Docs/Design/Themes). What is about time stands on a window on the hour instead (SceneBand). The caller gives the click and the words in the page's own colors.
 * With [footRule] false the card has no rule below, for one that draws its own there (a playback position).
 */
@Composable
fun PageCard(modifier: Modifier = Modifier, footRule: Boolean = true, content: @Composable BoxScope.() -> Unit) {
    QuranTheme.parts.card(modifier, footRule, content)
}
