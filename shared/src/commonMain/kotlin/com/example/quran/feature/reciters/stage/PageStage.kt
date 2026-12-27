package com.example.quran.feature.reciters.stage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.Reciter
import com.example.quran.core.design.components.PlayPauseIcon
import com.example.quran.core.design.components.cards.stage.StagePill
import com.example.quran.core.design.components.cards.stage.stage
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.ReciterPortrait
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PlayerRecitersText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.feature.reciters.ReciterLine
import com.example.quran.feature.reciters.listLine
import com.example.quran.feature.reciters.sample.SampleState
import com.example.quran.feature.reciters.sample.sampleDescription

/** The voice of a page in the middle of its stage: the face, the name, what the recording is, and the two things a reader does here, side by side: hear the voice and take it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PageStage(reciter: Reciter, chosen: Boolean, sample: SampleState, onSample: () -> Unit, onChoose: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val radius = with(LocalDensity.current) { FACE.toPx() / 2 }
    val top = with(LocalDensity.current) { TOP.toPx() } + radius
    Column(
        modifier.fillMaxWidth().stage({ Offset(it.width / 2, top) }, radius, wordsAt = Offset(0f, 1f)).padding(start = Spacing.l, end = Spacing.l, top = TOP, bottom = Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ReciterPortrait(reciter, FACE, round = true)
        NameText(reciter.name, typography.entry, Modifier.padding(top = Spacing.xl, bottom = Spacing.xs), color = colors.onHero, textAlign = TextAlign.Center)
        ReciterLine(reciter.listLine(), colors.heroQuiet, centered = true)
        FlowRow(
            Modifier.padding(top = Spacing.xl),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            if (sample != SampleState.Unavailable) {
                val description = sampleDescription(sample, reciter.name)
                StagePill(onSample, Modifier.semantics { contentDescription = description }, enabled = sample !is SampleState.Getting) {
                    PlayPauseIcon(sample == SampleState.Playing, colors.onHero, size = IconSize.small)
                    QuranText(sample.word(), typography.label, color = colors.onHero)
                }
            }
            // The word turns into a fact with a tick in the same place, so nothing moves when the voice is taken.
            if (chosen) {
                Row(Modifier.heightIn(min = Spacing.touchTarget).padding(horizontal = Spacing.m), Arrangement.spacedBy(Spacing.s), Alignment.CenterVertically) {
                    LucideIcon(LucideIcons.Check, colors.heroOrnament, size = IconSize.small)
                    QuranText(PlayerRecitersText.isYours, typography.label, color = colors.heroOrnament)
                }
            } else {
                StagePill(onChoose, filled = true) { QuranText(PlayerRecitersText.useThis, typography.label, color = colors.heroDeep) }
            }
        }
        val more = when (sample) {
            is SampleState.Problem -> sample.words
            SampleState.Unavailable -> PlayerRecitersText.recordingNotHere
            else -> null
        }
        if (more != null) QuranText(more, typography.caption, Modifier.padding(top = Spacing.m), color = colors.heroQuiet, textAlign = TextAlign.Center)
    }
}

private fun SampleState.word(): String = when (this) {
    is SampleState.Getting -> PlayerRecitersText.gettingIt
    SampleState.Playing -> SharedActionsText.stop
    is SampleState.Problem -> SharedActionsText.tryAgain
    else -> PlayerRecitersText.hear
}

private val FACE = 116.dp
private val TOP = 36.dp
