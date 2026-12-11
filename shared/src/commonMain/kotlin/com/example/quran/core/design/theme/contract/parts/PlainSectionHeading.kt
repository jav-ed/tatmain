package com.example.quran.core.design.theme.contract.parts

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme

/** A section word in the voice face. */
@Composable
internal fun PlainSectionHeading(title: String, modifier: Modifier) {
    QuranText(title, QuranTheme.typography.entry, modifier)
}
