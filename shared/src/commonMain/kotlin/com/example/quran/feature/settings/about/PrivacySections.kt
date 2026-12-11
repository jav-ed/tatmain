package com.example.quran.feature.settings.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.cards.DeepCardSurface
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * A part of the privacy page: the gold label and hairline of [PageSection] (the way every other page sets its parts) and the claims under it, one claim to a paragraph so that each can be
 * found and read on its own. The page was one grey block of small text per part. Every paragraph goes through [NoWidowText], so no claim ends on a word alone. [first] is for what stands
 * before the paragraphs (the list of what is kept).
 */
@Composable
fun PrivacySection(title: String, paragraphs: List<String>, modifier: Modifier = Modifier, first: @Composable ColumnScope.() -> Unit = {}) {
    // The page column leaves 16 dp between its children; 16 dp more makes a part stand apart (32 dp) from the paragraphs of the part above it, which are 12 dp apart.
    PageSection(title, modifier.padding(top = Spacing.l)) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            first()
            paragraphs.forEach { NoWidowText(it, QuranTheme.typography.body) }
        }
    }
}

/**
 * A list of what the app keeps, one row to a thing, each with a small gold dot. The dot is centred on the first line of its row, so it stays by the words when a row runs to two lines.
 */
@Composable
fun KeptList(items: List<String>) {
    val typography = QuranTheme.typography
    val firstLine = with(LocalDensity.current) { typography.body.lineHeight.toDp() }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        items.forEach { item ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Box(Modifier.height(firstLine), contentAlignment = Alignment.Center) { Box(Modifier.size(DOT).background(QuranTheme.colors.ornament, CircleShape)) }
                NoWidowText(item, typography.body, Modifier.weight(1f))
            }
        }
    }
}

/**
 * The answer a reader looks for first, on the one deep card of the page (as the goal card is the one thing of its page): a [title] in gold, the [headline] in the serif of the entries
 * and the rest of the answer in the card's quiet ink. The words are the ones of the part "What leaves your phone", only cut after its second sentence.
 */
@Composable
fun VerdictCard(title: String, headline: String, text: String, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    DeepCardSurface(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))) {
        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            QuranText(title, typography.label, color = colors.heroOrnament, modifier = Modifier.semantics { heading() })
            NoWidowText(headline, typography.entry, color = colors.onHero)
            NoWidowText(text, typography.body, color = colors.heroQuiet)
        }
    }
}

private val DOT = 5.dp
