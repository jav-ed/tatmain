package com.example.quran.feature.dua.page

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.feedback.rememberTicks
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.dua.DuaWords
import kotlinx.coroutines.launch

/**
 * The heart on the bar of a dua: a tap saves the dua and a second tap takes it out of the reader's duas. The saved heart is full and gold ("gold is for the saved heart", Project_Manag/Docs/Dua/Redesign/pages.md),
 * the other is an outline in the ink of the bar, as the arrow and the "Aa" beside it. The description says what a tap will do, as the reader's star does, and one light tick answers the tap (the same two the star gives).
 *
 * Saving also makes the heart pop, the answer of the tap in the time of the app: it comes in at 0.6 of its size, swells to 1.3 and settles at 1 while a ring spreads from it and fades (block Z-D15, Project_Manag/Docs/Dua/Redesign/emblems_And_Motion.md).
 * The pop belongs to the tap, so a dua that was saved before the page opened, or the next dua the foot brings, shows its heart still, and taking a dua out is a quiet change of the glyph. With less motion asked for there is
 * no pop and no ring: the full gold heart is the state, and it stays.
 */
@Composable
internal fun SaveHeart(saved: Boolean, onToggle: (nowSaved: Boolean) -> Unit) {
    val ticks = rememberTicks()
    val colors = QuranTheme.colors
    val reduced = LocalSystemReducesMotion.current
    // One number for each tap that saved: the pop and the ring play when it goes up, and only then.
    var pops by remember { mutableIntStateOf(0) }
    val pop = remember { Animatable(1f) }
    // 0 when the ring begins to spread and 1 when it is gone, which is also where it rests.
    val ring = remember { Animatable(1f) }
    LaunchedEffect(pops) {
        if (pops == 0 || reduced) return@LaunchedEffect
        launch {
            pop.snapTo(POP_FROM)
            pop.animateTo(1f, keyframes {
                durationMillis = Motion.FOLLOW_MILLIS
                POP_TO at (Motion.FOLLOW_MILLIS * POP_PEAK_AT).toInt() using FastOutSlowInEasing
            })
        }
        ring.snapTo(0f)
        ring.animateTo(1f, tween(Motion.DONE_MILLIS, easing = FastOutSlowInEasing))
    }
    Box(contentAlignment = Alignment.Center) {
        // The ring is drawn behind the heart, as large as the button, and read while drawing so a frame of it composes nothing again.
        Canvas(Modifier.matchParentSize()) {
            val spread = ring.value
            if (spread < 1f) drawCircle(colors.ornament, radius = (RING_FROM + (RING_TO - RING_FROM) * spread).toPx(), style = Stroke(RING_WIDTH.toPx()), alpha = 1f - spread)
        }
        IconSymbolButton(
            icon = if (saved) LucideIcons.HeartFilled else LucideIcons.Heart,
            description = if (saved) DuaWords.UNSAVE else DuaWords.SAVE,
            onClick = {
                if (saved) {
                    ticks.unsaved()
                } else {
                    ticks.saved()
                    pops++
                }
                onToggle(!saved)
            },
            modifier = Modifier.graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            },
            tint = if (saved) colors.ornament else colors.text,
        )
    }
}

// The heart comes in smaller, swells past its size at this share of the pop and settles; the ring spreads from the edge of the glyph to the edge of the button.
private const val POP_FROM = 0.6f
private const val POP_TO = 1.3f
private const val POP_PEAK_AT = 0.6f
private val RING_FROM = 10.dp
private val RING_TO = 22.dp
private val RING_WIDTH = 1.5.dp
