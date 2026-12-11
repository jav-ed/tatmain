package com.example.quran.feature.welcome

import com.example.quran.core.design.components.cards.PageCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.text.FitText
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * The one card of the first-run page, and the first thing a reader ever sees of the app: the Bismillah ([bismillah] is the text of 1:1, exactly as imported, or null while the text is on its way, when the
 * card says the word in our own letters as the loading banner does), then the greeting with its wish, a little closer together than the Bismillah stands to them. Everything on the card is said to the reader and asks nothing; what the reader can do stands on the paper under it.
 */
@Composable
fun WelcomeCard(bismillah: String?, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    PageCard(modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            // The Bismillah is about 245 dp wide at its 34 sp, which the card of a phone of 320 dp (240 dp of room) cannot hold, so it steps down to what fits on its one line; the text is not touched.
            if (bismillah != null) FitText(bismillah, typography.arabicTitle, Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            else QuranText("Bismillah", typography.title, Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                // The greeting is the title of the page, so a screen reader can find it as the heading.
                QuranText("Assalamu alaikum", typography.title, Modifier.semantics { heading() }, textAlign = TextAlign.Center)
                NoWidowText("May Allah put baraka in your reading.", typography.body, color = colors.textSecondary, textAlign = TextAlign.Center)
            }
        }
    }
}
