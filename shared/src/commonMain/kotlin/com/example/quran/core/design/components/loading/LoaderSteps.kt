package com.example.quran.core.design.components.loading

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.LoaderStep
import com.example.quran.core.language.words.DownloadsSheetText
import com.example.quran.core.language.words.SharedActionsText

/**
 * The three steps of the first install as three short lines that fill in one after the other, and under each its name: a step that is finished carries a tick, the one that runs stands in the
 * color of the text, the ones to come are quiet. [running] is the step that runs, or null once all three are finished. [fraction] is how far the running step is when it has a size (the bytes
 * that arrive); a step without a size shows a soft light on its line instead of a number. When the three names do not fit side by side (a narrow screen or large text, see [stepsFitInARow])
 * [stacked] puts each name beside its own line, one step under the other, so no name is cut inside a word.
 */
@Composable
internal fun LoaderSteps(running: LoaderStep?, fraction: Float?, stacked: Boolean, modifier: Modifier = Modifier) {
    if (stacked) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            LoaderStep.entries.forEach { step ->
                val standing = step.standing(running)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                    StepLabel(step, standing, Modifier.weight(STACKED_LABEL_SHARE))
                    StepLine(standing, fraction, Modifier.weight(1f - STACKED_LABEL_SHARE))
                }
            }
        }
        return
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            LoaderStep.entries.forEach { step -> StepLine(step.standing(running), fraction, Modifier.weight(1f)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            LoaderStep.entries.forEach { step -> StepLabel(step, step.standing(running), Modifier.weight(1f)) }
        }
    }
}

/**
 * Whether the three names fit side by side in [width]: each gets a third, and the longest ("Downloaded" with its tick) needs about [STEP_SLOT] at the normal text size, more as the reader's
 * text size grows. Below that the steps are stacked, so a name is never cut inside a word.
 */
internal fun stepsFitInARow(width: Dp, fontScale: Float): Boolean = (width - Spacing.xs * 2) / 3 >= STEP_SLOT * fontScale

private enum class Standing(private val words: () -> String) {
    Finished({ SharedActionsText.done }), Running({ DownloadsSheetText.inProgress }), Coming({ DownloadsSheetText.waiting });

    val spoken: String get() = words()
}

private fun LoaderStep.standing(running: LoaderStep?): Standing = when {
    running == null || ordinal < running.ordinal -> Standing.Finished
    this == running -> Standing.Running
    else -> Standing.Coming
}

@Composable
private fun StepLine(standing: Standing, fraction: Float?, modifier: Modifier) {
    val colors = QuranTheme.colors
    val sized = standing == Standing.Running && fraction != null
    val filled by animateFloatAsState(
        when (standing) {
            Standing.Finished -> 1f
            Standing.Running -> fraction ?: 1f
            Standing.Coming -> 0f
        },
        motionSpec(Motion.FOLLOW_MILLIS),
    )
    // A running step without a size has nothing to count: its whole line breathes in the accent instead, and holds still when less motion is asked for.
    val breath = if (standing == Standing.Running && !sized && !LocalSystemReducesMotion.current) {
        val transition = rememberInfiniteTransition()
        val alpha by transition.animateFloat(BREATH_LOW, BREATH_HIGH, infiniteRepeatable(tween(Motion.LIGHT_CROSSING_MILLIS / 2), RepeatMode.Reverse))
        alpha
    } else if (standing == Standing.Running && !sized) BREATH_HIGH else 1f
    Box(modifier.height(LINE_HEIGHT).clip(RoundedCornerShape(LINE_HEIGHT / 2)).background(colors.divider)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(filled).background(colors.accent.copy(alpha = breath)))
    }
}

@Composable
private fun StepLabel(step: LoaderStep, standing: Standing, modifier: Modifier) {
    val colors = QuranTheme.colors
    Row(
        modifier.semantics { stateDescription = standing.spoken },
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (standing == Standing.Finished) LucideIcon(LucideIcons.Check, colors.accent, size = TICK_SIZE)
        QuranText(
            step.label,
            QuranTheme.typography.caption.copy(textDirection = TextDirection.ContentOrLtr, fontWeight = if (standing == Standing.Running) FontWeight.SemiBold else FontWeight.Normal),
            color = if (standing == Standing.Coming) colors.textSecondary else colors.text,
        )
    }
}

private val LINE_HEIGHT = 3.dp
// The longest name with its tick ('Downloaded' finished) measured about 88 dp at the normal text size; the rest is room to spare.
private val STEP_SLOT = 100.dp
// Stacked, a name takes this share of the row and its line the rest, so the three lines start at one place.
private const val STACKED_LABEL_SHARE = 0.46f
private val TICK_SIZE = 12.dp
private const val BREATH_LOW = 0.35f
private const val BREATH_HIGH = 0.9f
