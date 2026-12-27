package com.example.quran.feature.surahsheet.rail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.controls.seek.lens.ScrubState
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.text.rememberNumberTexts
import com.example.quran.core.design.layout.AtMostTextScale
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.language.words.SurahsListText
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.RevelationPlace
import kotlin.math.abs
import kotlin.math.roundToInt

/** The test tag of the lens that stands over the rail of the surahs while a finger is on it. */
const val SURAH_LENS_TAG = "Surah lens"

/**
 * The lens of [SurahRail]: while a finger is on the rail a card of the same dark glass as the lens of the reader's edge slider stands above the thumb with the number, the name, the place of revelation
 * and the count of ayat of the surah under the finger, and a ruler of the surahs around it, those revealed in Madinah taller and in gold. It takes no room, no touch and no words for a screen reader
 * (the rail says the surah itself). [trackInset] is the room beside the track on each side, so the lens can follow the thumb. A move only places it; it is composed again when the surah changes.
 */
@Composable
internal fun BoxScope.SurahLens(scrub: ScrubState, metadata: QuranMetadata, trackInset: Dp) {
    val fade = motionSpec<Float>(Motion.QUICK_MILLIS)
    val count = metadata.surahs.size
    AnimatedVisibility(
        visible = scrub.holding,
        modifier = Modifier.align(Alignment.TopStart).overTheThumb(scrub, count, trackInset),
        enter = fadeIn(fade) + slideInVertically(motionSpec(Motion.QUICK_MILLIS)) { it / 8 },
        exit = fadeOut(fade),
    ) {
        val number by remember { derivedStateOf { scrub.position.roundToInt().coerceIn(1, count) } }
        LensCard(metadata, number)
    }
}

// The lens takes no height (nothing on the sheet moves when it comes), stands above the thumb and stays inside the sheet's own margins and a little more.
private fun Modifier.overTheThumb(scrub: ScrubState, count: Int, trackInset: Dp): Modifier = layout { measurable, constraints ->
    val reach = REACH.roundToPx()
    val width = minOf(WIDTH.roundToPx(), constraints.maxWidth + 2 * reach)
    val lens = measurable.measure(Constraints.fixedWidth(width))
    layout(constraints.maxWidth, 0) {
        val inset = trackInset.toPx()
        val thumb = inset + (scrub.position - 0.5f) * (constraints.maxWidth - 2 * inset) / count
        lens.place((thumb - width / 2).roundToInt().coerceIn(-reach, constraints.maxWidth + reach - width), -(lens.height + GAP.roundToPx()))
    }
}

@Composable
private fun LensCard(metadata: QuranMetadata, number: Int) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val surah = metadata.surah(number)
    val shape = RoundedCornerShape(CORNER)
    // A drawing of a fixed size: its words follow the text size of the phone up to a point.
    AtMostTextScale(MAX_TEXT_SCALE) {
        Column(
            Modifier.fillMaxWidth()
                .shadow(LIFT, shape, ambientColor = SHADOW, spotColor = SHADOW)
                .background(colors.lens, shape)
                .border(HAIRLINE, colors.onLens.copy(alpha = if (colors.isDark) NIGHT_RIM else RIM), shape)
                .padding(top = Spacing.s, bottom = 6.dp)
                .testTag(SURAH_LENS_TAG)
                .clearAndSetSemantics {},
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row {
                QuranText(SharedPlacesText.surah, typography.caption, color = colors.lensQuiet, modifier = Modifier.alignByBaseline())
                QuranText("$number", typography.figure.copy(fontSize = 40.sp, lineHeight = 46.sp), color = colors.onLens, modifier = Modifier.alignByBaseline().padding(horizontal = 8.dp))
                QuranText(SurahsListText.of(metadata.surahs.size), typography.caption, color = colors.lensQuiet, modifier = Modifier.alignByBaseline())
            }
            QuranText(surah.transliteratedName, typography.title.copy(fontSize = 24.sp, lineHeight = 30.sp), color = colors.lensGold)
            QuranText(SurahsListText.revealedIn(surah.revelationPlace.placeName) + " · " + SharedPlacesText.ayatCount(surah.ayahCount), typography.caption, color = colors.onLens)
            Neighbours(metadata, number, Modifier.fillMaxWidth().padding(top = Spacing.s).height(STRIP))
        }
    }
}

// The surahs around the one under the finger, a mark each: those of Madinah taller and gold, the one under the finger wider, with a number under it and under every third mark.
@Composable
private fun Neighbours(metadata: QuranMetadata, number: Int, modifier: Modifier) {
    val colors = QuranTheme.colors
    val style = QuranTheme.typography.smallCaption.copy(fontFeatureSettings = "lnum, tnum")
    val labels = rememberNumberTexts(style, 1, metadata.surahs.size)
    Canvas(modifier) {
        val side = STRIP_SIDE.toPx()
        val step = (size.width - 2 * side) / (2 * AROUND)
        val base = TALL.toPx()
        for (offset in -AROUND..AROUND) {
            val other = number + offset
            if (other !in 1..metadata.surahs.size) continue
            val medinan = metadata.surah(other).revelationPlace == RevelationPlace.Medinan
            val here = offset == 0
            val color: Color = (if (medinan) colors.lensGold else colors.onLens).copy(alpha = if (here) 1f else if (medinan) MEDINAN_ALPHA else MAKKAN_ALPHA)
            val x = side + (offset + AROUND) * step
            val height = if (medinan) base else SHORT.toPx()
            drawLine(color, Offset(x, base - height), Offset(x, base), strokeWidth = (if (here) HERE_STROKE else STROKE).toPx(), cap = StrokeCap.Round)
            if (here || ((offset + AROUND) % 3 == 0 && abs(offset) > 1)) {
                val label = labels[other]
                drawText(label, color = if (here) colors.onLens else colors.lensQuiet, topLeft = Offset(x - label.size.width / 2f, base + 6.dp.toPx()))
            }
        }
    }
}

private const val AROUND = 6
private val WIDTH = 292.dp
private val REACH = 4.dp
private val GAP = 6.dp
private val CORNER = 18.dp
private val LIFT = 12.dp
private val SHADOW = Color.Black.copy(alpha = 0.4f)
private const val RIM = 0.08f
private const val NIGHT_RIM = 0.22f
private const val MAX_TEXT_SCALE = 1.15f
private val STRIP = 42.dp
private val STRIP_SIDE = 20.dp
private val TALL = 22.dp
private val SHORT = 13.dp
private val STROKE = 1.6.dp
private val HERE_STROKE = 3.dp
private const val MEDINAN_ALPHA = 0.85f
private const val MAKKAN_ALPHA = 0.5f
