package com.example.quran.feature.prayer.qibla

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.key
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.place.WorldPlaces
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.PrimaryButton
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.place.LocateProblem
import com.example.quran.core.prayer.place.LocationSwitches
import com.example.quran.core.prayer.place.PlaceLocator
import com.example.quran.feature.prayer.qibla.QiblaSession.Source

internal data class LocationAction(val title: String, val detail: String)

internal fun locationAction(
    source: Source, switches: LocationSwitches?, locator: PlaceLocator?,
    checking: Boolean, expired: Boolean, tooClose: Boolean,
): LocationAction {
    val problem = (source as? Source.Failure)?.problem
    return when {
        checking -> LocationAction("Checking your location", "One approximate reading. Your prayer times stay the same.")
        expired || source == Source.Expired ->
            LocationAction("Check your location again", "This reading is over five minutes old.")
        source == Source.Interrupted ->
            LocationAction("Choose your location", "Your last check is no longer available. Check again or choose a saved place.")
        tooClose -> LocationAction("Direction unavailable", "This location is too uncertain for a reliable direction. Use more precise coordinates or follow local prayer markings.")
        problem == LocateProblem.PermissionBlocked && switches?.permissionGranted != true ->
            LocationAction("Location access is blocked", "Choose a place or allow location access in app settings.")
        problem == LocateProblem.PermissionDenied && switches?.permissionGranted != true ->
            LocationAction("No location access", "Choose a place offline or allow Tatmain to check your approximate location.")
        switches?.locationEnabled == false || (problem == LocateProblem.LocationOff && switches?.locationEnabled != true) ->
            LocationAction("Location is off", "Choose a place offline or turn on Location in Settings.")
        problem == LocateProblem.PermissionBlocked || problem == LocateProblem.PermissionDenied || problem == LocateProblem.LocationOff ->
            LocationAction("Location available", "Check your current location or choose a saved place.")
        problem == LocateProblem.TimedOut || problem == LocateProblem.NoSource ->
            LocationAction("No location found", "Try again or choose a place offline.")
        locator == null -> LocationAction("Find the Qibla", "Choose a city or enter coordinates to see the direction of the Kaaba.")
        else -> LocationAction("Find the Qibla", "Choose a city offline or check your location once to see the direction of the Kaaba.")
    }
}

@Composable
internal fun LocationControls(
    saved: String?, source: Source, switches: LocationSwitches?, locator: PlaceLocator?,
    blocked: Boolean, showSettings: Boolean, onOpenPlace: () -> Unit, onUseSaved: () -> Unit, onCheck: () -> Unit,
) {
    val type = QuranTheme.typography
    val colors = QuranTheme.colors
    val needsPlace = saved == null && source !is Source.Reading
    val offlineFirst = needsPlace || source is Source.Failure || source == Source.Interrupted || source == Source.Expired
    Column(Modifier.fillMaxWidth()) {
        if (source != Source.Saved && saved != null) {
            if (source is Source.Reading) {
                MenuRow("Use saved place", saved, onUseSaved, icon = LucideIcons.MapPin)
            } else {
                PrimaryButton("Use $saved", onUseSaved, modifier = Modifier.fillMaxWidth(), icon = LucideIcons.MapPin)
            }
        }
        if (offlineFirst) PlaceRow(saved, onOpenPlace)
        if (locator != null) {
            when {
                blocked -> locator.openPermissionSettings?.let { open ->
                    MenuRow("Open app settings", "Permissions · Location", open, icon = LucideIcons.Settings)
                }
                switches?.locationEnabled == false -> {
                    locator.openLocationSettings?.let { open ->
                        MenuRow("Open location settings", "Turn on Location to check this device", open, icon = LucideIcons.Settings)
                    }
                }
                else -> MenuRow(
                    if (source == Source.Saved) "Check current location" else "Check location again",
                    "One approximate check for Qibla. Prayer times stay the same.", onCheck, icon = LucideIcons.Target,
                )
            }
        }
        if (!offlineFirst) PlaceRow(saved, onOpenPlace)
        val denied = source is Source.Failure && source.problem == LocateProblem.PermissionDenied
        if (showSettings && switches != null && !blocked && !(denied && switches.permissionGranted != true)) {
            QuranText("Phone settings", type.label, Modifier.padding(top = Spacing.s), color = colors.textSecondary)
            QuranText(switches.description(), type.caption, color = colors.textSecondary)
        }
    }
}

@Composable
private fun PlaceRow(saved: String?, onOpenPlace: () -> Unit) {
    MenuRow(if (saved == null) "Choose a prayer place" else "Change prayer place",
        "Choose a city or coordinates for Qibla and prayer times.", onOpenPlace, icon = LucideIcons.MapPin)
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

// A nearby city is a label only. Never replace the saved point or send it to a geocoder.
@Composable
internal fun devicePlaceLabel(point: Coordinates): String = key(point) {
    produceState("Saved device location") {
        val near = withContext(Dispatchers.Default) {
            WorldPlaces.load().nearbyCity(point)
        }
        if (near != null) value = "Near ${near.title}"
    }.value
}
