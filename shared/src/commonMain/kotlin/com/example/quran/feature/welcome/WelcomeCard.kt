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
import com.example.quran.core.language.words.PlayerQueueText
import com.example.quran.core.language.words.WelcomeText

/** The greeting leads the preferences. The Bismillah comes from the verified import when available. */
@Composable
fun WelcomeCard(bismillah: String?, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    PageCard(modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = Spacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            // The Bismillah is about 245 dp wide at its 34 sp, which the card of a phone of 320 dp (240 dp of room) cannot hold, so it steps down to what fits on its one line; the text is not touched.
            if (bismillah != null) FitText(bismillah, typography.bismillah, Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            else QuranText(PlayerQueueText.bismillah, typography.title, Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                // The greeting is the title of the page, so a screen reader can find it as the heading.
                QuranText(WelcomeText.salam, typography.title, Modifier.semantics { heading() }, textAlign = TextAlign.Center)
                NoWidowText(WelcomeText.baraka, typography.body, color = colors.textSecondary, textAlign = TextAlign.Center)
            }
        }
    }
}
