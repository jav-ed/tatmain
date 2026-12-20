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
import com.example.quran.core.design.feedback.rememberTicks
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.qibla.CompassReading
import com.example.quran.core.prayer.qibla.CompassReading.Issue
import com.example.quran.core.prayer.qibla.QiblaBearing
import com.example.quran.core.prayer.qibla.QiblaCompass
import com.example.quran.core.prayer.qibla.turnTo
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun Finder(
    name: String, point: Coordinates, bearing: QiblaBearing, compass: QiblaCompass?,
    radius: Double?, manual: Boolean, viewport: Dp,
) {
    val reading = if (manual) null else {
        val flow = remember(compass, point) { checkNotNull(compass).readings(point) }
        flow.collectAsState(Issue.Starting).value
    }
    val live = reading as? CompassReading.Heading
    val issue = reading as? Issue
    val turn = turnTo(live?.northDegrees ?: 0.0, bearing.degrees)
    val degrees = abs(turn).roundToInt()
    val near = live != null && degrees <= 4
    val aligned = rememberAlignment(live, near, degrees)
    val direction = if (turn < 0) "left" else "right"
    val instruction = when {
        manual -> "North up"
        issue == Issue.Starting -> "Finding north…"
        issue == Issue.Tilted -> "Hold your phone flat"
        issue == Issue.Interference -> "Move away from metal"
        issue == Issue.Uncertain -> "Check the compass"
        issue == Issue.Stale -> "Compass paused"
        issue == Issue.Unavailable -> "No compass available"
        aligned -> "Facing the Qibla"
        near -> "Close to the Qibla"
        live?.errorDegrees == null -> "Turn $direction about ${((degrees + 2) / 5) * 5}°"
        else -> "Turn $direction $degrees°"
    }
    val detail = when (issue) {
        Issue.Starting -> "Keep your phone flat, screen facing up."
        Issue.Tilted -> "Keep the screen facing up."
        Issue.Interference -> "Keep clear of magnets. The needle returns when the signal settles."
        Issue.Uncertain -> "Step away from magnets. Slowly move your phone in a figure eight."
        Issue.Stale -> "Switch to North up and back to retry."
        Issue.Unavailable -> "Choose North up to use a map instead."
        null -> when {
            manual -> "Match the top of the diagram to true north on a map."
            aligned -> "The top of your phone points to the Kaaba."
            near -> "The top edge points roughly toward the Kaaba."
            else -> "Line up the gold needle with the top marker."
        }
    }

    val type = QuranTheme.typography
    val colors = QuranTheme.colors
    val source = when {
        radius == null -> name
        radius >= 1000 -> "$name · ~${(radius / 1000).roundToInt()} km radius"
        else -> "$name · ~${radius.roundToInt()} m radius"
    }
    val guidance = @Composable {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText(source, type.label, color = colors.textSecondary, textAlign = TextAlign.Center)
            Row(Modifier.semantics { if (aligned || issue != null) liveRegion = LiveRegionMode.Polite },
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
        val room = if (wide) Spacing.xxl else if (isLargeText()) 256.dp else 191.dp
        val diameter = (viewport - room).coerceIn(152.dp, 304.dp)
        val dial = @Composable {
            Box(Modifier.widthIn(max = diameter), contentAlignment = Alignment.Center) {
                QiblaDial(live?.northDegrees, turn.takeIf { issue == null }, aligned)
            }
        }
        if (wide) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Row(verticalAlignment = if (short) Alignment.Top else Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { dial() }
                    Column(Modifier.weight(1.2f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        guidance()
                        if (!short) BearingLine(bearing, live)
                    }
                }
                if (short) BearingLine(bearing, live)
            }
        } else {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                guidance()
                dial()
                BearingLine(bearing, live)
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
private fun BearingLine(bearing: QiblaBearing, live: CompassReading.Heading?) {
    val colors = QuranTheme.colors
    val type = QuranTheme.typography
    val km = bearing.kilometres.roundToInt()
    val distance = when {
        bearing.kilometres < 1 -> "Under 1 km"
        km < 1000 -> "$km km"
        else -> "${km / 1000},${(km % 1000).toString().padStart(3, '0')} km"
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            @Composable fun RowScope.Figure(value: String, label: String) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    QuranText(value, type.entry, textAlign = TextAlign.Center)
                    QuranText(label, type.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
                }
            }
            Figure(bearing.label, "From true north")
            Box(Modifier.align(Alignment.CenterVertically).width(1.dp).height(Spacing.xxl).background(colors.divider))
            Figure(distance, "To the Kaaba")
        }
        if (live != null) {
            val accuracy = live.errorDegrees?.let { "Compass accuracy about ±${it.roundToInt().coerceAtLeast(1)}°" } ?: "Approximate direction"
            QuranText(accuracy, type.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
        }
    }
}
