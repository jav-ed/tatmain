package com.example.quran.feature.reciters.stage

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.Reciter
import com.example.quran.core.design.components.cards.stage.stage
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.ReciterPortrait
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PlayerRecitersText
import com.example.quran.feature.reciters.sample.SampleButton
import com.example.quran.feature.reciters.sample.SampleState

/**
 * The reader's voice above the faces: who it is, where its recitation stands and the ring that lets it be heard. It stays while the faces scroll, so a tap on any of them is answered in sight.
 * A tap anywhere but the ring opens the page of the voice, with its surahs and its downloads.
 */
@Composable
internal fun ListStage(reciter: Reciter, standing: String?, sample: SampleState, onSample: () -> Unit, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val radius = with(LocalDensity.current) { FACE.toPx() / 2 }
    val start = with(LocalDensity.current) { Spacing.l.toPx() } + radius
    Row(
        modifier.fillMaxWidth().stage({ Offset(start, it.height / 2) }, radius, wordsAt = Offset(1f, 0f))
            .clickable(onClickLabel = PlayerRecitersText.openPage(reciter.name), role = Role.Button, onClick = onOpen)
            // Two lines of a name fit, so another voice does not move the faces under the finger.
            .heightIn(min = HEIGHT).padding(start = Spacing.l, end = Spacing.s, top = Spacing.m, bottom = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val fade = motionSpec<Float>()
        AnimatedContent(reciter, Modifier.weight(1f), { fadeIn(fade) togetherWith fadeOut(fade) }, label = "voice") { shown ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xl)) {
                ReciterPortrait(shown, FACE, round = true)
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    // The arrow stands on the short line, where it never wraps away from its word.
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        QuranText(PlayerRecitersText.yours, typography.label, color = colors.heroOrnament)
                        LucideIcon(LucideIcons.ChevronRight, colors.heroOrnament, size = IconSize.small)
                    }
                    NameText(shown.name, typography.barTitle, color = colors.onHero)
                    // The standing belongs to the voice of now: the one that fades out shows only its name.
                    if (standing != null && shown == reciter) NoWidowText(standing, typography.caption, color = colors.heroQuiet)
                }
            }
        }
        SampleButton(sample, reciter.name, onSample, onStage = true)
    }
}

private val FACE = 76.dp
private val HEIGHT = 116.dp
