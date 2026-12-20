package com.example.quran.feature.prayer.qibla

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.components.pages.SheetHost
import com.example.quran.core.design.components.pages.SheetSurface
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.place.LocationSwitches
import com.example.quran.core.prayer.qibla.CompassReading
import com.example.quran.core.prayer.qibla.CompassReading.Issue
import kotlin.math.roundToInt

internal const val FIXED_LABEL = "Fixed diagram · North at the top"
internal const val MAP_GUIDE = "Match N to true north on a map."
internal const val STATUS = "Compass and location"
internal const val CHOOSE = "Choose location"

internal fun Issue.advice(): String = when (this) {
    Issue.Starting -> "Finding north… Keep your phone flat."
    Issue.Tilted -> "Hold your phone flat, screen facing up."
    Issue.Interference -> "Compass paused. Move away from magnets."
    Issue.Uncertain -> "Slowly move your phone in a figure eight."
    Issue.Stale -> "Compass paused. Check compass and location below."
    Issue.Unavailable -> "No compass available. $MAP_GUIDE"
}

internal fun compassSummary(reading: CompassReading?): String = when (reading) {
    is CompassReading.Heading -> reading.errorDegrees?.let { "Compass accuracy about ±${it.roundToInt().coerceAtLeast(1)}°" }
        ?: "Approximate direction"
    is Issue -> if (reading == Issue.Unavailable) "No compass available" else MAP_GUIDE
    null -> "The diagram stays still as you turn."
}

@Composable
internal fun CompassStatus(reading: CompassReading?, switches: LocationSwitches?, temporary: Boolean) {
    val type = QuranTheme.typography
    val colors = QuranTheme.colors
    val explanation = when (reading) {
        is CompassReading.Heading -> if (reading.errorDegrees == null)
            "Your phone hasn’t reported an accuracy estimate. Turns are rounded to the nearest 5°."
        else "Hold the phone flat with the screen facing up. Turn until the gold needle reaches the top marker."
        Issue.Interference -> "The magnetic field differs from what’s expected here. Move away from metal and magnetic cases."
        Issue.Tilted -> "The phone is tilted too far to tell which way the top edge points."
        Issue.Uncertain -> "The compass reading is uncertain. Move away from magnets and slowly trace a figure eight with the phone."
        Issue.Starting -> "Waiting for the first compass reading."
        Issue.Stale -> "The compass stopped sending readings. To retry, tap Keep fixed and then Live compass."
        Issue.Unavailable -> "Your phone can’t provide a live compass."
        null -> "The dashed line runs from your selected place to the Kaaba. $MAP_GUIDE"
    }
    val title = if (reading is Issue && reading != Issue.Unavailable) "Compass paused" else compassSummary(reading)
    QuranText(title, type.body)
    QuranText(explanation, type.caption, color = colors.textSecondary)
    if (reading is Issue && reading != Issue.Unavailable) {
        QuranText("The live compass returns when readings are steady. $MAP_GUIDE", type.caption, color = colors.textSecondary)
    }
    HairlineDivider()
    QuranText(if (temporary) "One-time location" else "Saved prayer place", type.body)
    val source = if (temporary) "This approximate reading expires after five minutes. Your prayer times stay the same."
        else "The direction uses your saved place, which may be different from where you are now."
    QuranText(source, type.caption, color = colors.textSecondary)
    if (switches != null) {
        QuranText(switches.description(), type.body)
        QuranText("These are phone settings. They don’t tell you whether GPS has found your location.", type.caption, color = colors.textSecondary)
    }
}

@Composable
internal fun BoxScope.FinderSheet(visible: Boolean, title: String, close: () -> Unit, content: @Composable () -> Unit) {
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = visible, onBackCompleted = close)
    SheetHost(visible, onDismiss = close) {
        BoxWithConstraints {
            val top = with(LocalDensity.current) { WindowInsets.safeDrawing.getTop(this).toDp() }
            SheetSurface(Modifier.heightIn(max = (maxHeight - top).coerceAtLeast(Spacing.touchTarget)).semantics { paneTitle = title }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    QuranText(title, QuranTheme.typography.entry, Modifier.weight(1f))
                    IconSymbolButton(LucideIcons.X, "Close", close)
                }
                content()
            }
        }
    }
}
