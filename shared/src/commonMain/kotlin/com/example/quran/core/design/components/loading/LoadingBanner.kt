package com.example.quran.core.design.components.loading

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.quran.ReadingNameText
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

/**
 * The Bismillah as the Quran text of the app has it (ayah 1:1, exactly as imported), set by the app once the Quran is loaded. Until then it is null
 * and the banner says the word in our own letters, because the text and its font are not there yet and a Latin word is ours to write.
 */
val LocalBismillah = staticCompositionLocalOf<String?> { null }

/**
 * The one way the app shows that it waits (owner, 2026-10-10): the Bismillah, a soft light that crosses it, the words of what is happening
 * under it and, when the work has a size, a thin line that fills. Nothing else in the app is a spinner or a bare "Loading".
 *
 * A short wait inside a list has the same thing as one quiet line, [LoadingLine].
 *
 * [message] is our own words in the natural voice, a live region so a screen reader announces each change. [progress] is null when the
 * work has no size. With less motion asked for (`LocalSystemReducesMotion`) the light does not move and the line takes its length at once.
 */
@Composable
fun LoadingBanner(message: String, modifier: Modifier = Modifier, detail: String? = null, progress: Float? = null) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val bismillah = LocalBismillah.current
    Column(
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        // The Arabic of the Quran as imported where the app has it, our own letters where it has not yet.
        if (bismillah != null) {
            QuranText(bismillah, typography.arabicTitle, Modifier.loadingLight(), color = colors.ornament, textAlign = TextAlign.Center)
            QuranText("Bismillah", typography.caption, color = colors.textSecondary)
        } else {
            QuranText("Bismillah", typography.title, Modifier.loadingLight(), color = colors.ornament)
        }
        ReadingNameText(message, typography.body.copy(textDirection = TextDirection.ContentOrLtr), Modifier.padding(top = Spacing.xs), textAlign = TextAlign.Center)
        detail?.let { QuranText(it, typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = colors.textSecondary, textAlign = TextAlign.Center) }
        if (progress != null) {
            val filled by animateFloatAsState(progress.coerceIn(0f, 1f), motionSpec(Motion.FOLLOW_MILLIS))
            Box(Modifier.padding(top = Spacing.s).fillMaxWidth(LINE_WIDTH).height(3.dp).clip(RoundedCornerShape(2.dp)).background(colors.divider)) {
                Box(Modifier.fillMaxWidth(filled).height(3.dp).background(colors.accent))
            }
        }
    }
}

/**
 * [LoadingBanner] as one quiet line, for a short wait inside a list where the full banner would push everything else down (the search looking through the translations): "Bismillah" in the gold, crossed by
 * the same light, then what is happening. The line still opens with the Bismillah, as every wait does (owner, 2026-10-10), and wraps at large text.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoadingLine(message: String, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    FlowRow(modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        QuranText("Bismillah", typography.caption.copy(fontWeight = FontWeight.SemiBold), Modifier.loadingLight(), color = colors.ornamentText)
        QuranText(message, typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = colors.textSecondary)
    }
}

private const val LINE_WIDTH = 0.6f
