package com.example.quran.feature.reader.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.example.quran.core.design.components.cards.paper
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.ReaderMistakesText

/** A card over the foot of the reader that asks for something in passing. It slides in and out and never covers more than its own words. */
@Composable
internal fun FootCard(visible: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val still = LocalSystemReducesMotion.current
    AnimatedVisibility(
        visible = visible, modifier = modifier,
        enter = if (still) fadeIn(snap()) else slideInVertically(spring()) { it } + fadeIn(),
        exit = if (still) fadeOut(snap()) else slideOutVertically(spring()) { it } + fadeOut(),
    ) {
        // Above the bar of the system; with the player bar under it that room is already taken and this adds none.
        Column(Modifier.navigationBarsPadding().widthIn(max = Spacing.readingColumn).fillMaxWidth().padding(Spacing.m).paper(ControlStyle.card).padding(Spacing.l)) { content() }
    }
}

/** The words of a [FootCard] beside their sign. [onClose] is "Not now", or null while there is nothing to decline. */
@Composable
internal fun FootCardWords(icon: ImageVector, title: String, lines: List<String>, onClose: (() -> Unit)?, under: @Composable () -> Unit = {}) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        LucideIcon(icon, QuranTheme.colors.accent, size = IconSize.action)
        Column(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) {
            QuranText(title, QuranTheme.typography.body.copy(fontWeight = FontWeight.SemiBold))
            lines.forEach { QuranText(it, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary) }
            under()
        }
        // Its finger room reaches into the padding of the card, so the sign stands in the corner and leaves the line to the words.
        if (onClose != null) IconSymbolButton(LucideIcons.X, ReaderMistakesText.notNow, onClose, Modifier.offset(x = Spacing.m, y = -Spacing.m))
    }
}
