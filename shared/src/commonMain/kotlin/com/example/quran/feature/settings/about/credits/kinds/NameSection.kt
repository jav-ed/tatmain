package com.example.quran.feature.settings.about.credits.kinds

import com.example.quran.core.design.components.cards.PageCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SettingsAboutThanksText
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.words.BrandName

/**
 * The name of the app at the foot of the sources, on the one card of the page: the word of the Quran that Tatmain is written from, shown as it stands in the imported text ([arabicName] comes from
 * [BrandName.arabic], null while the text is on its way, when the card holds the app's own name only) and the app's own name under it. The words around the Arabic are ours and say nothing about the ayah beyond where it is.
 */
@Composable
fun NameCard(arabicName: String?) {
    val typography = QuranTheme.typography
    val colors = QuranTheme.colors
    PageCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.l), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            if (arabicName != null) QuranText(arabicName, typography.arabicTitle, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            QuranText(BrandName.LATIN, typography.label, color = colors.ornamentText)
        }
    }
}

/**
 * What the name means and a way to read its ayah in the reader's own translation. It stands under the card with the name.
 */
@Composable
fun NameMeaning(onOpenAyah: (AyahRef) -> Unit) {
    val typography = QuranTheme.typography
    val colors = QuranTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        NameText(
            SettingsAboutThanksText.name,
            typography.body,
            color = colors.textSecondary,
            noWidow = true,
        )
        NameText(SettingsAboutThanksText.nameBaraka, typography.body, color = colors.textSecondary, noWidow = true)
        TextButton(SettingsAboutThanksText.readAyah, onClick = { onOpenAyah(BrandName.AYAH) }, atStart = true)
    }
}
