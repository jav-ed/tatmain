package com.example.quran.feature.textcheck

import com.example.quran.core.design.components.cards.PageCard
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.data.ArabicCheck
import com.example.quran.core.data.TextCheck
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SettingsAboutContactText
import com.example.quran.core.language.words.SettingsTextcheckText

private val RING_SIZE = 44.dp
private val RING_LINE = 1.5.dp
private val ALERT_FRAME = 1.5.dp

/**
 * The answer of the page, the first thing on it. When every file matches it is the one card of the page, with a ring that has a tick in it. When one differs it is a box with a heavy
 * frame, a filled ring with a cross and the words to follow: the palette has no colour for something wrong, and the accent is the colour of what is well, so the alarm is told by the cross, the ink and
 * the words and never by colour.
 */
@Composable
internal fun Verdict(checked: TextCheck, onContact: (found: String) -> Unit) {
    if (checked.passes) MatchCard(checked) else DifferCard(checked, onContact)
}

@Composable
private fun MatchCard(checked: TextCheck) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val quiet = colors.textSecondary
    PageCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                SealRing(LucideIcons.Check, color = colors.ornament, filled = false)
                QuranText(if (checked.arabic is ArabicCheck.Whole) SettingsTextcheckText.allPassed else SettingsTextcheckText.allMatch(checked.files.size), typography.entry, Modifier.weight(1f).semantics { heading() })
            }
            val arabic = if (checked.arabic is ArabicCheck.Whole) SettingsTextcheckText.wholeInShape else SettingsTextcheckText.notHere
            NoWidowText(SettingsTextcheckText.insideExact(arabic), typography.body, color = quiet)
            (checked.arabic as? ArabicCheck.Whole)?.version?.let { QuranText(SettingsTextcheckText.arabicProblem(it), typography.caption, color = quiet) }
        }
    }
}

@Composable
private fun DifferCard(checked: TextCheck, onContact: (found: String) -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Column(Modifier.fillMaxWidth().border(ALERT_FRAME, colors.text, ControlStyle.featureCard).padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            SealRing(LucideIcons.X, color = colors.text, filled = true, markColor = colors.background)
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                if (checked.arabic is ArabicCheck.Broken) QuranText(SettingsTextcheckText.arabicNotPassed, typography.entry)
                if (!checked.allMatch) QuranText(SettingsTextcheckText.someDiffer(checked.files.count { !it.matches }, checked.files.size), typography.entry)
            }
        }
        // A fault is never only "something is wrong": what was found is said in plain words, and the exact place goes with the letter.
        (checked.arabic as? ArabicCheck.Broken)?.let { NoWidowText(faultSentence(it.found.fault), typography.body) }
        NoWidowText(SettingsTextcheckText.doNotRely, typography.body.copy(fontWeight = FontWeight.SemiBold))
        TextButton(SettingsAboutContactText.title, { onContact(faultReport(checked)) }, atStart = true)
    }
}

/** A ring with a mark in it, outlined for good news and filled for bad, so the two differ in more than their colour. */
@Composable
private fun SealRing(mark: ImageVector, color: Color, filled: Boolean, markColor: Color = color) {
    val ring = if (filled) Modifier.background(color, CircleShape) else Modifier.border(RING_LINE, color, CircleShape)
    Box(Modifier.size(RING_SIZE).then(ring), contentAlignment = Alignment.Center) {
        LucideIcon(mark, markColor, size = IconSize.large)
    }
}
