package com.example.quran.feature.prayer.qibla

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PrayerQiblaText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.prayer.place.LocationSwitches
import com.example.quran.core.prayer.qibla.CompassReading
import com.example.quran.core.prayer.qibla.CompassReading.Issue
import kotlin.math.roundToInt

internal val FIXED_LABEL: String get() = PrayerQiblaText.fixedNorthUp
internal val MAP_GUIDE: String get() = PrayerQiblaText.mapGuide
internal val STATUS: String get() = PrayerQiblaText.status
internal val CHOOSE: String get() = PrayerQiblaText.chooseLocation

internal fun compassSummary(reading: CompassReading?): String = when (reading) {
    is CompassReading.Heading -> reading.errorDegrees?.let { PrayerQiblaText.accuracy(it.roundToInt().coerceAtLeast(1)) }
        ?: PrayerQiblaText.approximate
    Issue.Unavailable -> PrayerQiblaText.noCompass
    Issue.StartFailed -> PrayerQiblaText.notStarted
    Issue.Starting -> PrayerQiblaText.findingNorth
    is Issue -> PrayerQiblaText.paused
    null -> PrayerQiblaText.fixed
}

@Composable
internal fun CompassStatus(reading: CompassReading?, switches: LocationSwitches?, temporary: Boolean) {
    val type = QuranTheme.typography
    val colors = QuranTheme.colors
    val explanation = when (reading) {
        is CompassReading.Heading -> if (reading.errorDegrees == null)
            PrayerQiblaText.noAccuracy
        else PrayerQiblaText.holdFlat
        Issue.Interference -> PrayerQiblaText.interference
        Issue.Tilted -> PrayerQiblaText.tilted
        Issue.Uncertain -> PrayerQiblaText.uncertain
        Issue.Starting -> PrayerQiblaText.waiting
        Issue.StartFailed -> PrayerQiblaText.startFailed
        Issue.Stale -> PrayerQiblaText.stale
        Issue.Unavailable -> PrayerQiblaText.lacksSensor(MAP_GUIDE)
        null -> PrayerQiblaText.staysStill(MAP_GUIDE)
    }
    QuranText(compassSummary(reading), type.body)
    QuranText(explanation, type.caption, color = colors.textSecondary)
    if (reading == Issue.Interference || reading == Issue.Tilted || reading == Issue.Uncertain) {
        QuranText(PrayerQiblaText.liveReturns, type.caption, color = colors.textSecondary)
    }
    HairlineDivider()
    QuranText(if (temporary) PrayerQiblaText.oneTime else PrayerQiblaText.savedPlace, type.body)
    val source = if (temporary) PrayerQiblaText.expires
        else PrayerQiblaText.usesSaved
    QuranText(source, type.caption, color = colors.textSecondary)
    if (switches != null) {
        QuranText(switches.description(), type.body)
        QuranText(PrayerQiblaText.phoneSettingsAbout, type.caption, color = colors.textSecondary)
    }
}

@Composable
internal fun BoxScope.FinderSheet(visible: Boolean, title: String, close: () -> Unit, content: @Composable () -> Unit) {
    SheetHost(visible, onDismiss = close) {
        BoxWithConstraints {
            val top = with(LocalDensity.current) { WindowInsets.safeDrawing.getTop(this).toDp() }
            SheetSurface(Modifier.heightIn(max = (maxHeight - top).coerceAtLeast(Spacing.touchTarget)).semantics { paneTitle = title }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    QuranText(title, QuranTheme.typography.entry, Modifier.weight(1f))
                    IconSymbolButton(LucideIcons.X, SharedPagesText.close, close)
                }
                content()
            }
        }
    }
}
