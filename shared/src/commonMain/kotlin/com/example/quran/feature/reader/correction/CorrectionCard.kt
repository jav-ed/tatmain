package com.example.quran.feature.reader.correction

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.download.formatBytes
import com.example.quran.core.language.words.ReaderMistakesText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.updates.Update
import com.example.quran.feature.reader.sheets.FootCard
import com.example.quran.feature.reader.sheets.FootCardWords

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
    FootCard(visible && now != null, modifier) {
        val (update, step) = last[0] ?: return@FootCard
        val declines = step == CorrectionStep.Offered || step == CorrectionStep.Failed
        FootCardWords(
            icon = if (step == CorrectionStep.Done) LucideIcons.Check else LucideIcons.RefreshCw,
            title = step.title(update), lines = step.lines(update, correction.sizeOf(update)),
            onClose = if (declines) ({ correction.close(update) }) else null,
        ) {
            if (step == CorrectionStep.Failed) TextButton(SharedActionsText.tryAgain, { correction.take(update) }, atStart = true)
        }
        if (step == CorrectionStep.Offered) {
            PrimaryButton(ReaderMistakesText.getLatest, { correction.take(update) }, Modifier.fillMaxWidth().padding(top = Spacing.m), icon = LucideIcons.Download)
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
