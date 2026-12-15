package com.example.quran.feature.translation

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.motionSpec

/** Keep only the live list interactive. Opening the sheet and typing a query never replay the movement. */
@Composable
internal fun Modifier.levelArrival(level: String?): Modifier {
    val reduced = LocalSystemReducesMotion.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val direction = if ((level == null) == rtl) 1 else -1
    var previous by remember { mutableStateOf(level) }
    val amount = remember(level) { Animatable(if (previous == level || reduced) 0f else 1f) }
    val spec = motionSpec<Float>()
    LaunchedEffect(level, reduced) {
        previous = level
        if (amount.value != 0f) amount.animateTo(0f, spec)
    }
    return graphicsLayer {
        val remaining = if (reduced) 0f else amount.value
        translationX = direction * Spacing.l.toPx() * remaining
        alpha = 1f - .35f * remaining
    }
}
