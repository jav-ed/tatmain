package com.example.quran.feature.prayer.qibla

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.qibla.*
import com.example.quran.core.prayer.qibla.CompassReading.Issue
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun Finder(name: String, point: Coordinates, bearing: QiblaBearing, compass: QiblaCompass?, radius: Double?) {
    var manual by remember { mutableStateOf(compass == null) }
    val reading = if (manual) null else {
        val flow = remember(compass, point) { checkNotNull(compass).readings(point) }
        flow.collectAsState(Issue.Starting).value
    }
    val live = reading as? CompassReading.Heading
    val turn = turnTo(live?.northDegrees ?: 0.0, bearing.degrees)
    val colors = QuranTheme.colors
    val type = QuranTheme.typography
    val issue = reading as? Issue
    val degrees = abs(turn).roundToInt()
    val near = live != null && degrees <= 4
    var steady by remember { mutableStateOf(false) }
    LaunchedEffect(near) {
        steady = false
        if (near) {
            delay(600)
            steady = true
        }
    }
    val aligned = near && steady && live.errorDegrees?.let { it <= 10 } == true
    val direction = if (turn < 0) "left" else "right"
    val instruction = when {
        manual -> "North up"
        issue == Issue.Starting -> "Finding north…"
        issue == Issue.Tilted -> "Hold your phone flat"
        issue == Issue.Interference -> "Check your surroundings"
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
        Issue.Tilted -> "Keep the screen facing up so the compass can read your direction."
        Issue.Interference -> "Move away from metal and magnets. The needle returns when the signal settles."
        Issue.Uncertain -> "Step away from magnets. Slowly move your phone in a figure eight."
        Issue.Stale -> "No recent sensor reading. Switch to the diagram and back to retry."
        Issue.Unavailable -> "Use the diagram with a map instead."
        null -> if (manual) "Match the top of the diagram to true north on a map." else
            live?.errorDegrees?.let { "Compass accuracy about ±${it.roundToInt().coerceAtLeast(1)}°" } ?: "Your phone gives no error range. Keep it flat."
    }
    val dial = @Composable { QiblaDial(live?.northDegrees, turn.takeIf { issue == null }, aligned) }
    val guidance = @Composable {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText(instruction, type.title, color = if (aligned) colors.accent else colors.text, textAlign = TextAlign.Center)
            QuranText(detail, type.body, color = colors.textSecondary, textAlign = TextAlign.Center)
            if (compass != null) {
                TextButton(if (manual) "Use live compass" else "View north-up diagram", { manual = !manual })
            }
        }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            QuranText(name, type.entry, textAlign = TextAlign.Center)
            val distance = if (bearing.kilometres < 1) "Under 1 km" else "${bearing.kilometres.roundToInt()} km"
            QuranText("${bearing.label} from true north  ·  $distance to the Kaaba", type.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
            if (radius != null) QuranText("Location radius about ${radius.roundToInt()} m", type.caption, color = colors.textSecondary)
        }
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (maxWidth >= 500.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { dial() }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { guidance() }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    dial()
                    guidance()
                }
            }
        }
    }
}
