package com.example.quran.feature.prayer.qibla

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.place.LocateProblem
import com.example.quran.core.prayer.place.LocateResult
import com.example.quran.core.prayer.place.LocationSwitches
import com.example.quran.core.prayer.qibla.QiblaCompass
import com.example.quran.core.prayer.qibla.bearingFrom
import com.example.quran.core.prayer.qibla.qiblaBearing
import com.example.quran.feature.prayer.PrayerControl
import com.example.quran.feature.prayer.place.PlaceWords
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A one-time reading is local to this page. The saved prayer place changes only in the place picker. */
@Composable
fun QiblaScreen(control: PrayerControl, compass: QiblaCompass?, onOpenPlace: () -> Unit, onBack: () -> Unit) {
    val saved = control.settings.place
    val locator = control.locator
    val switches = locator?.switches?.collectAsState(null)?.value
    val scope = rememberCoroutineScope()
    var reading by remember(saved) { mutableStateOf<LocateResult?>(null) }
    var checking by remember(saved) { mutableStateOf(false) }
    var expired by remember(saved) { mutableStateOf(false) }
    val fix = reading as? LocateResult.Found
    LaunchedEffect(fix) {
        if (fix != null) {
            delay(300_000)
            expired = true
        }
    }
    val point = if (reading == null) saved?.coordinates else fix?.coordinates
    val bearing = remember(saved, fix) {
        if (fix == null) saved?.qiblaBearing() else bearingFrom(fix.coordinates, fix.radiusMetres ?: 1000.0)
    }
    val type = QuranTheme.typography
    PageScaffold("Qibla", onBack) {
        val problem = (reading as? LocateResult.Failed)?.problem
        val message = when {
            checking -> "Checking your approximate location…"
            expired -> "This reading is over five minutes old. Check again or use a saved place."
            problem == LocateProblem.LocationOff && switches?.locationEnabled == true ->
                "Location is back on. Check your place again."
            problem != null -> PlaceWords.locateProblem(problem)
            point == null && locator == null -> "Choose a prayer place to see the direction of the Kaaba."
            point == null -> "Choose a prayer place or check your location once to find the direction of the Kaaba."
            bearing == null -> "We can’t give a reliable direction from this location. Enter more precise coordinates or follow local prayer markings."
            else -> null
        }
        if (message != null) {
            Column(Modifier.fillMaxWidth().padding(vertical = Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
                KaabaSeal()
                QuranText(message, type.entry, textAlign = TextAlign.Center)
            }
        } else {
            val name = if (fix != null) "Approximate location" else {
                val label = control.savedPlaces.items.firstOrNull { it.id == control.settings.savedPlaceId }?.label
                "Saved · ${label ?: checkNotNull(saved).title}"
            }
            key(point, compass) { Finder(name, checkNotNull(point), checkNotNull(bearing), compass, fix?.radiusMetres) }
        }
        HairlineDivider()
        Column {
            if (switches != null) {
                QuranText(switches.description(), type.label, color = QuranTheme.colors.textSecondary)
            }
            if (switches?.locationEnabled == false) {
                QuranText("Turn on Location in Settings for a fresh reading, or choose a place below.",
                    type.caption, color = QuranTheme.colors.textSecondary, modifier = Modifier.padding(vertical = Spacing.s))
            } else if (locator != null && !checking) {
                MenuRow(
                    if (reading == null) "Use my place" else "Check location again",
                    "One approximate check for Qibla only", {
                        checking = true
                        reading = null
                        expired = false
                        scope.launch {
                            try { reading = locator.locate() } finally { checking = false }
                        }
                    }, icon = LucideIcons.Target,
                )
            }
            if (!checking) {
                if (reading != null && saved != null) {
                    TextButton("Use ${saved.name}", { reading = null; expired = false }, atStart = true)
                }
                MenuRow(if (saved == null) "Choose a prayer place" else "Change prayer place",
                    "City or coordinates · also sets prayer times", onOpenPlace, icon = LucideIcons.MapPin)
            }
        }
    }
}

internal fun LocationSwitches.description(): String {
    val location = if (locationEnabled) "Location on" else "Location off"
    val provider = when (gps) {
        LocationSwitches.Gps.Enabled -> "GPS enabled"
        LocationSwitches.Gps.Disabled -> "GPS off"
        LocationSwitches.Gps.Unavailable -> "No GPS provider"
    }
    return "$location  ·  $provider"
}
