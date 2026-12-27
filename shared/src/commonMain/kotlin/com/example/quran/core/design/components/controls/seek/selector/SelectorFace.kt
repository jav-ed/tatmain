package com.example.quran.core.design.components.controls.seek.selector

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.controls.seek.bar.SlideSeek
import com.example.quran.core.design.components.controls.seek.lens.LENS_GAP
import com.example.quran.core.design.components.controls.seek.lens.SCRUB_LENS_TAG
import com.example.quran.core.design.components.controls.seek.lens.ScrubGear
import com.example.quran.core.design.components.text.FitText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.AtMostTextScale
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedControlsText

internal val CANCEL_HINT: String get() = SharedControlsText.releaseToCancel
internal val CANCEL_TAG: String get() = SharedControlsText.cancelSelection
internal val gold = Color(0xFFFFDA91)
internal val cream = Color(0xFFFFF3DB)
internal val sea = Color(0xFF0B2023)

/** The preview uses the same face and finger geometry as the bar. Only the player floats over a page. */
@Composable
internal fun SelectorFace(seek: SlideSeek, background: SelectorBackground, preview: Boolean = false) {
    val horizon = seek.style == SelectorStyle.Horizon
    val bookmark = seek.style == SelectorStyle.Bookmark
    val glass = horizon && background == SelectorBackground.Glass
    val ink = if (background == SelectorBackground.Olive) pine else cream
    val accent = if (background == SelectorBackground.Olive) bronze else gold
    val fine by remember(seek) { derivedStateOf { seek.scrub.holding && seek.scrub.liftDp >= ScrubGear.FULL_DP } }
    val cancel = seek.cancelling && (!preview || seek.scrub.holding)
    val zoom = ScrubGear.canZoom(seek.coarseDpPerStep)
    val hint = when {
        cancel && bookmark -> CANCEL_HINT
        cancel -> SharedControlsText.slideBack
        bookmark && zoom && !fine -> SharedControlsText.fineOrCancel
        bookmark -> SharedControlsText.slideToX
        seek.style == SelectorStyle.Dusk && (fine || !zoom) -> SharedControlsText.slideToKeep(seek.value)
        !zoom -> SharedControlsText.slideSideways
        fine -> SharedControlsText.oneAtATime
        else -> seek.words.hint
    }
    AtMostTextScale(1.15f) {
        Box(
            Modifier.fillMaxWidth().height(seek.style.heightDp.dp)
                .testTag(SCRUB_LENS_TAG).clearAndSetSemantics {}
                .then(if (glass) Modifier.horizonShade(preview) else Modifier.clip(ControlStyle.featureCard)),
        ) {
            if (!glass) SelectorArtwork(background, seek.style, Modifier.matchParentSize())
            when (seek.style) {
                SelectorStyle.Horizon -> HorizonCue(cancel, fine, ink, accent)
                SelectorStyle.Bookmark -> Ribbon(cancel)
                SelectorStyle.Dusk -> KeepPlace(seek.value, cancel, accent)
            }
            SelectorDial(seek, preview, ink, accent, Modifier.matchParentSize())
            val type = QuranTheme.typography
            FitText(hint, if (cancel && bookmark) type.body else type.caption,
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.m),
                color = ink, textAlign = TextAlign.Center, smallest = 11.dp)
        }
    }
}

private fun Modifier.horizonShade(preview: Boolean) = drawBehind {
    val bleed = if (preview) 0f else Spacing.m.toPx()
    val air = if (preview) 0f else 68.dp.toPx()
    val bottom = size.height + LENS_GAP.toPx()
    drawRect(
        Brush.verticalGradient(0f to sea.copy(alpha = 0f), .36f to sea.copy(alpha = .87f), .73f to sea,
            .95f to sea, 1f to sea.copy(alpha = if (preview) 1f else 0f), startY = -air, endY = bottom),
        topLeft = Offset(-bleed, -air), size = Size(size.width + 2 * bleed, bottom + air),
    )
}

@Composable
private fun BoxScope.HorizonCue(cancel: Boolean, fine: Boolean, ink: Color, accent: Color) {
    Column(Modifier.align(Alignment.TopCenter).padding(top = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.width(128.dp).height(18.dp)) {
            val stroke = Path().apply {
                moveTo(0f, center.y)
                lineTo(center.x - 16.dp.toPx(), center.y)
                quadraticTo(center.x - 10.dp.toPx(), center.y, center.x, 0f)
                quadraticTo(center.x + 10.dp.toPx(), center.y, center.x + 16.dp.toPx(), center.y)
                lineTo(size.width, center.y)
            }
            val fade = accent.copy(alpha = 0f)
            drawPath(stroke, Brush.horizontalGradient(listOf(fade, accent, accent, fade)), style = Stroke(1.2.dp.toPx()))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            if (cancel) LucideIcon(LucideIcons.Undo2, accent, Modifier.testTag(CANCEL_TAG), size = IconSize.inline)
            val label = when {
                cancel -> CANCEL_HINT
                fine -> SharedControlsText.slideHigher
                else -> SharedControlsText.slideAbove
            }
            QuranText(label, QuranTheme.typography.body.copy(fontSize = if (cancel) 16.sp else 14.sp), color = if (cancel) ink else accent)
        }
    }
}


// Keep follows the live recitation. Cancelling never seeks back to a position that has already passed.
@Composable
private fun BoxScope.KeepPlace(current: Int, cancel: Boolean, accent: Color) {
    Row(
        Modifier.align(Alignment.TopStart).padding(start = Spacing.l, end = Spacing.l)
            .height(Spacing.touchTarget).then(if (cancel) Modifier.testTag(CANCEL_TAG) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        LucideIcon(LucideIcons.Undo2, accent, size = IconSize.inline)
        QuranText(if (cancel) CANCEL_HINT else SharedControlsText.keepNumber(current), QuranTheme.typography.body, color = accent)
    }
}
