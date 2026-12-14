package com.example.quran.feature.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.settings.icon.AppIconImage

@Composable
internal fun SettingsLinkRow(item: SettingsItem, onOpen: () -> Unit, reciter: @Composable () -> Unit) {
    item.appIcon?.let { icon ->
        MenuRow(item.title, item.summary, onOpen, mark = { AppIconImage(icon, Modifier.size(IconSize.action)) })
        return
    }
    val preview = item.topic?.preview(reciter)
    if (item.topic == null || preview != null) {
        MenuRow(item.title, item.summary, onOpen, icon = item.icon, preview = preview)
        return
    }

    // Only the destination the reader opened can signal a change. Ordinary Back and system changes stay quiet.
    var before by rememberSaveable { mutableStateOf<String?>(null) }
    val emphasis = remember { Animatable(0f) }
    val motion = motionSpec<Float>(Motion.SLOW_MILLIS)
    val reduced = LocalSystemReducesMotion.current
    LaunchedEffect(item.summary, reduced) {
        val edited = before?.let { it != item.summary } == true
        before = null
        if (edited && !reduced) {
            emphasis.snapTo(1f)
            emphasis.animateTo(0f, motion)
        } else emphasis.snapTo(0f)
    }
    val colors = QuranTheme.colors
    MenuRow(
        item.title, item.summary, { before = item.summary; onOpen() }, icon = item.icon,
        subtitleColor = lerp(colors.textSecondary, colors.text, emphasis.value),
    )
}

private fun SettingsTopic.preview(reciter: @Composable () -> Unit): (@Composable () -> Unit)? = when (this) {
    SettingsTopic.Theme -> { { ThemeDisc() } }
    SettingsTopic.Reciter -> reciter
    else -> null
}

// The active roles already reflect automatic light and dark switching.
@Composable
private fun ThemeDisc() {
    val colors = QuranTheme.colors
    Canvas(Modifier.size(IconSize.regular)) {
        drawCircle(colors.background)
        drawArc(colors.accent, startAngle = 90f, sweepAngle = 180f, useCenter = true)
        drawCircle(colors.ornament, radius = size.minDimension / 2 - DISC_RING.toPx() / 2, style = Stroke(DISC_RING.toPx()))
    }
}

private val DISC_RING = 1.5.dp
