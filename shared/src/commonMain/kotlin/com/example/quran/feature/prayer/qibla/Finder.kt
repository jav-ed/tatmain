package com.example.quran.feature.prayer.qibla

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.feedback.rememberTicks
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.motion.riseIn
import com.example.quran.core.language.words.PrayerQiblaText
import com.example.quran.core.prayer.qibla.CompassReading
import com.example.quran.core.prayer.qibla.CompassReading.Issue
import com.example.quran.core.prayer.qibla.QiblaBearing
import com.example.quran.core.prayer.qibla.turnTo
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun Finder(
    bearing: QiblaBearing, reading: CompassReading?, viewport: Dp, place: String,
    canSwitch: Boolean, onLocation: () -> Unit, onSwitch: () -> Unit, onRetry: () -> Unit,
) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        LocationPicker(place, onLocation)
        if (reading is Issue && reading != Issue.Unavailable) {
            Recovery(reading, bearing, viewport, onSwitch, onRetry)
        } else {
            Instrument(bearing, reading, viewport)
            if (canSwitch && reading != Issue.Unavailable) {
                TextButton(if (reading == null) RETURN else DIAGRAM, onSwitch, Modifier.heightIn(min = Spacing.touchTarget))
            }
        }
    }
}

@Composable
private fun Instrument(bearing: QiblaBearing, reading: CompassReading?, viewport: Dp) {
    val live = reading as? CompassReading.Heading
    val issue = reading as? Issue
    val turn = live?.let { turnTo(it.northDegrees, bearing.degrees) }
    val degrees = turn?.let { abs(it).roundToInt() } ?: 0
    val near = live != null && degrees <= 4
    val aligned = rememberAlignment(live, near, degrees)
    val instruction = when {
        live == null -> directionName(bearing.degrees)
        aligned -> PrayerQiblaText.facing
        near -> PrayerQiblaText.close
        else -> {
            val left = checkNotNull(turn) < 0
            val rounded = ((degrees + 2) / 5) * 5
            when {
                live.errorDegrees != null -> if (left) PrayerQiblaText.left(degrees) else PrayerQiblaText.right(degrees)
                left -> PrayerQiblaText.leftAbout(rounded)
                else -> PrayerQiblaText.rightAbout(rounded)
            }
        }
    }
    val detail = when {
        issue != null -> "${issue.advice()} $MAP_GUIDE"
        live == null -> MAP_GUIDE
        aligned -> PrayerQiblaText.topPoints
        near -> PrayerQiblaText.topNear
        else -> PrayerQiblaText.lineUp
    }
    val type = QuranTheme.typography
    val colors = QuranTheme.colors
    val mode = when {
        live == null -> FIXED_LABEL
        live.errorDegrees == null -> PrayerQiblaText.liveApproximate
        else -> PrayerQiblaText.live
    }
    val guidance = @Composable {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText(mode, type.label, color = colors.accent, textAlign = TextAlign.Center)
            Row(Modifier.semantics { if (aligned || live == null) liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                if (aligned) LucideIcon(LucideIcons.Check, colors.accent)
                QuranText(instruction, type.title, color = if (aligned) colors.accent else colors.text, textAlign = TextAlign.Center)
            }
            QuranText(detail, type.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxWidth >= 488.dp
        val short = wide && (viewport < 300.dp || isLargeText())
        val room = if (wide) 102.dp else if (isLargeText()) 398.dp else 326.dp
        val diameter = (viewport - room).coerceIn(152.dp, 322.dp)
        val dial = @Composable {
            Box(Modifier.widthIn(max = diameter), contentAlignment = Alignment.Center) {
                // Drop an unsafe needle immediately. Only the return of a reliable heading fades in.
                if (live == null) FixedDiagram(bearing.degrees)
                else Box(Modifier.riseIn(delayMillis = 0, rise = 0.dp)) { QiblaDial(live.northDegrees, checkNotNull(turn), aligned) }
            }
        }
        if (wide) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Row(verticalAlignment = if (short) Alignment.Top else Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { dial() }
                    Column(Modifier.weight(1.2f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        guidance()
                        if (!short) BearingLine(bearing)
                    }
                }
                if (short) BearingLine(bearing)
            }
        } else {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                guidance()
                dial()
                BearingLine(bearing)
            }
        }
    }
}

@Composable
private fun rememberAlignment(live: CompassReading.Heading?, near: Boolean, degrees: Int): Boolean {
    val eligible = near && live?.errorDegrees?.let { it <= 10 } == true
    val ticks = rememberTicks()
    var armed by remember { mutableStateOf(false) }
    var steady by remember { mutableStateOf(false) }
    val away = live != null && degrees >= 10
    LaunchedEffect(eligible, away, live != null) {
        if (live == null) armed = false
        if (away) armed = true
        steady = false
        if (eligible) {
            delay(600)
            steady = true
            // A deliberate turn earns one confirmation. Restoring a page or drifting a degree never buzzes.
            if (armed) ticks.done()
            armed = false
        }
    }
    return eligible && steady
}

@Composable
private fun BearingLine(bearing: QiblaBearing) {
    val colors = QuranTheme.colors
    val type = QuranTheme.typography
    val km = bearing.kilometres.roundToInt()
    val distance = when {
        bearing.kilometres < 1 -> PrayerQiblaText.underKilometre
        km < 1000 -> PrayerQiblaText.kilometres(km)
        else -> PrayerQiblaText.kilometresLong(km / 1000, (km % 1000).toString().padStart(3, '0'))
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            @Composable fun RowScope.Figure(value: String, label: String) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    QuranText(value, type.entry, textAlign = TextAlign.Center)
                    QuranText(label, type.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
                }
            }
            Figure(bearing.label, PrayerQiblaText.fromNorth)
            Box(Modifier.align(Alignment.CenterVertically).width(1.dp).height(Spacing.xxl).background(colors.divider))
            Figure(distance, PrayerQiblaText.toKaaba)
        }
    }
}
