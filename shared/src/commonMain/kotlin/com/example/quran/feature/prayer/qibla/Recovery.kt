package com.example.quran.feature.prayer.qibla

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PrayerAdhanPlayerText
import com.example.quran.core.language.words.PrayerQiblaText
import com.example.quran.core.prayer.qibla.CompassReading.Issue
import com.example.quran.core.prayer.qibla.QiblaBearing

internal val DIAGRAM: String get() = PrayerQiblaText.viewDiagram
internal val RETURN: String get() = PrayerQiblaText.live

internal fun Issue.advice(): String = when (this) {
    Issue.Starting -> PrayerQiblaText.keepFlat
    Issue.Tilted -> PrayerQiblaText.layFlat
    Issue.Interference -> PrayerQiblaText.moveAway
    Issue.Uncertain -> PrayerQiblaText.figureEight
    Issue.StartFailed -> PrayerQiblaText.tryOrDiagram
    Issue.Stale -> PrayerQiblaText.stoppedSending
    Issue.Unavailable -> PrayerQiblaText.lacksLive
}

@Composable
internal fun Recovery(issue: Issue, bearing: QiblaBearing, viewport: Dp, onDiagram: () -> Unit, onRetry: () -> Unit) {
    val type = QuranTheme.typography
    val colors = QuranTheme.colors
    val reduced = LocalSystemReducesMotion.current
    // Calibration itself changes the tilt. Do not lose an explicit request to see the motion midway.
    var calibrating by remember { mutableStateOf(false) }
    var replay by remember { mutableIntStateOf(0) }
    val retryable = issue == Issue.StartFailed || issue == Issue.Stale
    val lesson = when {
        retryable || issue == Issue.Starting -> null
        calibrating || issue == Issue.Uncertain -> Lesson.Eight
        issue == Issue.Interference -> Lesson.Away
        else -> Lesson.Flat
    }
    val instruction = if (lesson == Lesson.Eight) Issue.Uncertain.advice() else issue.advice()
    val title = when {
        issue == Issue.Starting -> PrayerQiblaText.findingNorth
        issue == Issue.StartFailed -> PrayerQiblaText.notStarted
        lesson == Lesson.Eight -> PrayerQiblaText.calibrate
        lesson == Lesson.Flat -> PrayerQiblaText.phoneTilted
        else -> PrayerQiblaText.paused
    }
    val help = @Composable {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            QuranText(title, type.title, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, textAlign = TextAlign.Center)
            QuranText(instruction, type.body, textAlign = TextAlign.Center)
            if (lesson != null) {
                QuranText(PrayerQiblaText.resumes, type.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
            }
            when {
                retryable -> TextButton(PrayerQiblaText.retry, onRetry, Modifier.heightIn(min = Spacing.touchTarget))
                lesson == Lesson.Away -> TextButton(PrayerQiblaText.showCalibration, { calibrating = true }, Modifier.heightIn(min = Spacing.touchTarget))
                lesson != null && !reduced -> TextButton(PrayerAdhanPlayerText.replay, { replay++ }, Modifier.heightIn(min = Spacing.touchTarget))
            }
        }
    }
    val art = @Composable {
        if (lesson != null) {
            Box(Modifier.widthIn(max = (viewport * .31f).coerceIn(144.dp, 212.dp))) { PhoneGuide(lesson, replay) }
        } else KaabaSeal()
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxWidth >= 488.dp
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
            if (wide) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { art() }
                    Box(Modifier.weight(1.5f)) { help() }
                }
            } else {
                art()
                help()
            }
            HairlineDivider()
            Row(Modifier.clickable(role = Role.Button, onClickLabel = DIAGRAM, onClick = onDiagram)
                .padding(vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                Box(Modifier.width(100.dp)) { FixedDiagram(bearing.degrees) }
                Column(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    QuranText(PrayerQiblaText.fixed, type.caption, color = colors.textSecondary)
                    QuranText("${directionName(bearing.degrees)} · ${bearing.label}", type.entry)
                    QuranText(DIAGRAM, type.label, color = colors.accent)
                }
            }
        }
    }
}
