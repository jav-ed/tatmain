package com.example.quran.feature.settings.about.credits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.cards.DeepCardSurface
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.BrandName

/**
 * The top of the credits page, on the one deep card of the page: the word of the Quran that Tatmain is written from, shown as it stands in the imported text ([arabicName] comes from
 * [BrandName.arabic], null while the text is on its way, when the card holds the app's own name only), the app's own name under it and [thanks] to everyone in the serif of the entries. The words around the Arabic are ours and say nothing about the ayah beyond where it is.
 */
@Composable
fun NameCard(arabicName: String?, thanks: String) {
    val typography = QuranTheme.typography
    val colors = QuranTheme.colors
    DeepCardSurface(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))) {
        Column(Modifier.fillMaxWidth().padding(Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            if (arabicName != null) QuranText(arabicName, typography.arabicTitle, modifier = Modifier.fillMaxWidth(), color = colors.onHero, textAlign = TextAlign.Center)
            QuranText(BrandName.LATIN, typography.label, color = colors.heroOrnament)
            NoWidowText(thanks, typography.entry, color = colors.onHero, textAlign = TextAlign.Center)
        }
    }
}

/**
 * What the name means and a way to read its ayah in the reader's own translation. It stands under the kinds of the hub, where the card used to be followed by it: the hub is a map and its
 * kinds come first.
 */
@Composable
fun NameMeaning(onOpenAyah: (AyahRef) -> Unit) {
    val typography = QuranTheme.typography
    val colors = QuranTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        NameText(
            "Tatmain is a word from the Quran, in Ar-Ra'd, ayah 28. It means to find peace and rest. The Arabic above is taken from the text of the app, letter for letter. May Allah put baraka in this app.",
            typography.body,
            color = colors.textSecondary,
            noWidow = true,
        )
        TextButton("Read the ayah", onClick = { onOpenAyah(BrandName.AYAH) }, atStart = true)
    }
}
