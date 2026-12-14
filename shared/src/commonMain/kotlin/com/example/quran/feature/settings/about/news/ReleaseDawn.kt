package com.example.quran.feature.settings.about.news

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.canvas.DawnLandscape
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

/** A single sunrise. No delay to the words, the link or the sheet controls. */
@Composable
internal fun ReleaseDawn() {
    val reduced = LocalSystemReducesMotion.current
    val rise = remember(reduced) { Animatable(if (reduced) 1f else 0f) }
    val motion = motionSpec<Float>(Motion.TRAVEL_MILLIS)
    LaunchedEffect(rise) {
        if (!reduced) rise.animateTo(1f, motion)
    }
    DawnLandscape(QuranTheme.colors.surface) { rise.value }
}
