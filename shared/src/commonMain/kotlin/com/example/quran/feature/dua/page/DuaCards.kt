package com.example.quran.feature.dua.page

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.RingNumeral
import com.example.quran.core.design.components.cards.paper
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.dua.Dua
import com.example.quran.core.settings.ReaderLayout
import com.example.quran.feature.dua.DuaLine
import com.example.quran.feature.dua.DuaWords

/**
 * The paper of one card of the page of a dua: a surface with a hairline edge that stands out from the page. When the reader has just jumped to the card ([jumped]) its edge turns gold for a moment, so the
 * eye finds where the list stopped, and while the card's passage is [heard] its edge is the accent, so the eye finds what sounds. Both are states and not movements: with less motion they change at once
 * and are still there.
 */
@Composable
internal fun DuaCard(jumped: Boolean, modifier: Modifier = Modifier, heard: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val colors = QuranTheme.colors
    val edge by animateColorAsState(if (jumped) colors.ornament else if (heard) colors.accent else colors.divider, motionSpec(Motion.QUICK_MILLIS))
    Column(
        modifier.fillMaxWidth().paper(CARD_SHAPE, edge, if (jumped) JUMPED_EDGE else if (heard) HEARD_EDGE else HAIRLINE).padding(Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
        content = content,
    )
}

/** The card shape of the page of a dua, the one of its passages and of the card of the next dua. */
internal val CARD_SHAPE = RoundedCornerShape(16.dp)

private val JUMPED_EDGE = 2.dp
private val HEARD_EDGE = 1.5.dp

/**
 * A passage of the Quran in a card: its head (the number of the passage and its place, in a dua of several), the text that [text] draws (the reader's own, exactly as imported: this feature holds none)
 * and the actions under it: [listening] (null where the build cannot listen), [onShare] (null where it cannot send anything out) and the way into the reader. [number] is null for a dua of one passage, which needs no number and no head: the line under its name already
 * says the place, and a head would say it twice. The card is [heard] while its passage sounds.
 */
@Composable
internal fun PassageCard(
    number: Int?,
    place: String,
    jumped: Boolean,
    heard: Boolean,
    listening: PassageListening?,
    onShare: (() -> Unit)?,
    onOpenInReader: () -> Unit,
    modifier: Modifier = Modifier,
    text: @Composable () -> Unit,
) = DuaCard(jumped, modifier, heard) {
    if (number != null) PassageHead(number, place)
    text()
    PassageActions(listening, number, onShare, onOpenInReader)
}

@Composable
private fun PassageHead(number: Int, place: String) {
    // The numeral and the place are one thing to a screen reader: "3, Al-Baqara · ayah 285".
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        RingNumeral(number.toString())
        DuaLine(place, QuranTheme.typography.caption)
    }
}

/**
 * The wording of a dua of the Sunnah in a card: exactly as its source gives it, then the translation where the source may be shown, how often it is said and the grading. The reader's [layout] applies as it
 * does to a passage of the Quran: only the Arabic, only the translation, or both. A dua with no translation to show has nothing to show under "only the translation", so its Arabic stays and a line says why:
 * a card is never left empty.
 */
@Composable
internal fun SunnahCard(dua: Dua.FromSunnah, layout: ReaderLayout, modifier: Modifier = Modifier) {
    val typography = QuranTheme.typography
    val colors = QuranTheme.colors
    val translation = dua.translation
    val noTranslationToShow = layout == ReaderLayout.TranslationOnly && translation == null
    DuaCard(jumped = false, modifier) {
        if (layout.showsArabic || noTranslationToShow) QuranText(dua.arabic, typography.arabicWords, modifier = Modifier.fillMaxWidth())
        if (noTranslationToShow) DuaLine(DuaWords.NO_TRANSLATION, typography.caption)
        // A translation runs the way its own words run (English left to right, Urdu right to left), whatever the layout direction is, as the reader's translations do.
        if (layout.showsTranslation && translation != null) QuranText(translation, typography.translation.copy(textDirection = TextDirection.Content), modifier = Modifier.fillMaxWidth())
        HairlineDivider()
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            // A hadith that names no number gets no line about one: the app invents none.
            dua.count?.let { QuranText(DuaWords.times(it), typography.caption, color = colors.textSecondary) }
            dua.source.grading?.let { QuranText(it, typography.caption, color = colors.textSecondary) }
        }
    }
}
