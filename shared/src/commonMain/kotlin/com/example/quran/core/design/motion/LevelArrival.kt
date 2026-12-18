package com.example.quran.core.design.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.quran.core.design.layout.Spacing

/** Keep only the live list interactive. A new filter, font or tab at the same depth stays still. */
@Composable
internal fun Modifier.levelArrival(inDetail: Boolean): Modifier {
    val reduced = LocalSystemReducesMotion.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val direction = if (inDetail != rtl) 1 else -1
    var previous by remember { mutableStateOf(inDetail) }
    val amount = remember(inDetail) { Animatable(if (previous == inDetail || reduced) 0f else 1f) }
    val spec = motionSpec<Float>()
    LaunchedEffect(inDetail, reduced) {
        previous = inDetail
        if (amount.value != 0f) amount.animateTo(0f, spec)
    }
    return graphicsLayer {
        val remaining = if (reduced) 0f else amount.value
        translationX = direction * Spacing.l.toPx() * remaining
        alpha = 1f - .35f * remaining
    }
}
