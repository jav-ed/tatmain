package com.example.quran.feature.prayer.adhan.player.controls

import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.controls.SymbolButton
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.TatmainDrop
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.feature.prayer.adhan.player.Dusk
import kotlin.math.sin

/** Tatmain Web's phone layout. Anchor the drop, unfold toward the start edge and keep each target full size. */
@Composable
internal fun PlayerOptions(
    open: Boolean, quiet: Boolean, toggle: () -> Unit, backgrounds: (() -> Unit)?, phrases: (() -> Unit)?,
    saved: Boolean, saveLabel: String, onSave: () -> Unit, modifier: Modifier,
) {
    PlayerDock(open, quiet, toggle, modifier) {
        val ink = Dusk.ink
        SymbolButton(saveLabel, onSave, Modifier.size(Spacing.touchTarget)) {
            LucideIcon(if (saved) LucideIcons.HeartFilled else LucideIcons.Heart, Dusk.gold, size = IconSize.action)
        }
        if (phrases != null) SymbolButton("Phrases", phrases, Modifier.size(Spacing.touchTarget)) {
            LucideIcon(LucideIcons.ListChecks, ink, size = IconSize.action)
        }
        if (backgrounds != null) SymbolButton("Player backgrounds", backgrounds, Modifier.size(Spacing.touchTarget)) {
            LucideIcon(LucideIcons.Image, ink, size = IconSize.action)
        }
    }
}

@Composable
internal fun PlayerDock(open: Boolean, quiet: Boolean, toggle: () -> Unit, modifier: Modifier, tools: @Composable RowScope.() -> Unit) {
    val ink = Dusk.ink
    val reduced = LocalSystemReducesMotion.current
    val scale by animateFloatAsState(if (open || quiet) .84f else 1f, motionSpec(Motion.FOLLOW_MILLIS))
    val landing = remember { Animatable(1f) }
    val spec = motionSpec<Float>(Motion.CELEBRATION_MILLIS)
    LaunchedEffect(open, reduced) {
        if (reduced) landing.snapTo(1f)
        else if (open || landing.value == 1f) {
            landing.snapTo(0f)
            landing.animateTo(1f, spec)
        }
    }
    val outline = if (quiet) Modifier else Modifier.background(Dusk.lake.copy(alpha = .73f), CircleShape)
        .border(HAIRLINE, ink.copy(alpha = .20f), CircleShape)
    Row(modifier.then(outline), verticalAlignment = Alignment.CenterVertically) {
        AnimatedVisibility(open,
            enter = expandHorizontally(motionSpec(Motion.SLOW_MILLIS), expandFrom = Alignment.End) + fadeIn(motionSpec()),
            exit = shrinkHorizontally(motionSpec(), shrinkTowards = Alignment.End) + fadeOut(motionSpec(Motion.QUICK_MILLIS))) {
            Row(content = tools)
        }
        SymbolButton("Player options", toggle, Modifier.size(Spacing.touchTarget)
            .semantics { stateDescription = if (open) "Expanded" else "Collapsed" }
            .drawBehind {
                val u = ((landing.value - .48f) / .52f).coerceIn(0f, 1f)
                if (u > 0f && u < 1f) {
                    val r = size.width * (.12f + .29f*u)
                    drawOval(Dusk.gold, Offset(center.x-r, size.height*.75f - r*.18f), Size(2*r, .36f*r),
                        alpha = .72f*(1-u), style = Stroke(1.dp.toPx()))
                }
            }) {
            TatmainDrop(Dusk.gold, Modifier.size(28.dp).graphicsLayer {
                translationY = -4.dp.toPx()*sin(6.283f*landing.value.coerceAtMost(.5f))
                scaleX = scale
                scaleY = scale
            })
        }
    }
}
