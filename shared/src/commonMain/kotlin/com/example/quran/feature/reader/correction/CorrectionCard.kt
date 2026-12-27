package com.example.quran.feature.reader.correction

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.example.quran.core.design.components.cards.paper
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.formatBytes
import com.example.quran.core.language.words.ReaderMistakesText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.updates.Update

/**
 * Over the foot of the reader: the translation that is read has a newer version. One card for the whole way, the offer, the arrival and the end. [visible] is false while something else needs that
 * place, or while the reader reads on and the capsules are away too.
 */
@Composable
internal fun CorrectionCard(correction: ReaderCorrection, visible: Boolean, modifier: Modifier = Modifier) {
    val now = correction.shown
    // The card keeps its last words while it slides away.
    val last = remember { arrayOfNulls<Pair<Update, CorrectionStep>>(1) }
    if (now != null) last[0] = now
    val still = LocalSystemReducesMotion.current
    AnimatedVisibility(
        visible = visible && now != null, modifier = modifier,
        enter = if (still) fadeIn(snap()) else slideInVertically(spring()) { it } + fadeIn(),
        exit = if (still) fadeOut(snap()) else slideOutVertically(spring()) { it } + fadeOut(),
    ) {
        val (update, step) = last[0] ?: return@AnimatedVisibility
        // Above the bar of the system; with the player bar under it that room is already taken and this adds none.
        Column(Modifier.navigationBarsPadding().widthIn(max = Spacing.readingColumn).fillMaxWidth().padding(Spacing.m).paper(ControlStyle.card).padding(Spacing.l)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                LucideIcon(if (step == CorrectionStep.Done) LucideIcons.Check else LucideIcons.RefreshCw, QuranTheme.colors.accent, size = IconSize.action)
                Column(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) {
                    QuranText(step.title(update), QuranTheme.typography.body.copy(fontWeight = FontWeight.SemiBold))
                    step.lines(update, correction.sizeOf(update)).forEach { QuranText(it, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary) }
                    if (step == CorrectionStep.Failed) TextButton(SharedActionsText.tryAgain, { correction.take(update) }, atStart = true)
                }
                // Its finger room reaches into the padding of the card, so the sign stands in the corner and leaves the line to the words.
                if (step == CorrectionStep.Offered || step == CorrectionStep.Failed) {
                    IconSymbolButton(LucideIcons.X, ReaderMistakesText.notNow, { correction.close(update) }, Modifier.offset(x = Spacing.m, y = -Spacing.m))
                }
            }
            if (step == CorrectionStep.Offered) {
                PrimaryButton(ReaderMistakesText.getLatest, { correction.take(update) }, Modifier.fillMaxWidth().padding(top = Spacing.m), icon = LucideIcons.Download)
            }
        }
    }
}

internal fun CorrectionStep.title(update: Update): String = when (this) {
    CorrectionStep.Offered -> if (update.change != null) ReaderMistakesText.wasCorrected else ReaderMistakesText.hasNewer
    CorrectionStep.Coming -> ReaderMistakesText.coming
    CorrectionStep.WaitsForWifi -> ReaderMistakesText.waitingWifi
    CorrectionStep.Failed -> ReaderMistakesText.notArrived
    CorrectionStep.Done -> ReaderMistakesText.haveLatest
}

internal fun CorrectionStep.lines(update: Update, bytes: Long): List<String> = when (this) {
    CorrectionStep.Offered -> listOf("${update.name} · ${formatBytes(bytes)}", update.change ?: ReaderMistakesText.publishedBy(update.publisher))
    CorrectionStep.Done -> listOfNotNull(update.name, update.change)
    CorrectionStep.Coming, CorrectionStep.WaitsForWifi -> listOf(ReaderMistakesText.keepReading)
    CorrectionStep.Failed -> listOf(ReaderMistakesText.unchanged)
}
