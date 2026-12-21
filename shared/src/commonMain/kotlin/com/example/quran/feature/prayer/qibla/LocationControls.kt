package com.example.quran.feature.prayer.qibla

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.key
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.place.WorldPlaces
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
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
    blocked: Boolean, inline: Boolean, onOpenPlace: () -> Unit, onUseSaved: () -> Unit, onCheck: () -> Unit,
) {
    val type = QuranTheme.typography
    val colors = QuranTheme.colors
    val initial = inline && saved == null && source == Source.Saved
    val offline = switches?.locationEnabled == false
    val city = if (saved == null) "Choose a city" else "Change prayer place"
    val check = if (source == Source.Saved) "Use my location" else "Check location again"
    val cityNote = "Choose a city or coordinates for Qibla and prayer times."
    val deviceNote = if (saved != null && source == Source.Saved)
        "Travelling? Check once for Qibla without changing your prayer times."
    else "One approximate check. Your prayer times stay the same."
    if (initial && !offline && locator != null) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            PrimaryButton(check, onCheck, Modifier.fillMaxWidth(), icon = LucideIcons.Target)
            QuranText(deviceNote, type.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(Spacing.xs))
            TextButton(city, onOpenPlace, Modifier.heightIn(min = Spacing.touchTarget))
            QuranText("Works offline and sets your prayer times.", type.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
        }
        return
    }
    Column(Modifier.fillMaxWidth()) {
        if (source != Source.Saved && saved != null) {
            MenuRow("Use saved place", saved, onUseSaved, icon = LucideIcons.MapPin)
        }
        if (inline) MenuRow(city, cityNote, onOpenPlace, icon = LucideIcons.MapPin)
        if (locator != null) {
            when {
                blocked -> locator.openPermissionSettings?.let { open ->
                    MenuRow("Open app settings", "Permissions · Location", open, icon = LucideIcons.Settings)
                }
                offline -> locator.openLocationSettings?.let { open ->
                    MenuRow("Open location settings", "Turn on Location to check this device", open, icon = LucideIcons.Settings)
                }
                else -> MenuRow(check, deviceNote, onCheck, icon = LucideIcons.Target)
            }
        }
        if (!inline) MenuRow(city, cityNote, onOpenPlace, icon = LucideIcons.MapPin)
        val denied = source is Source.Failure && source.problem == LocateProblem.PermissionDenied
        if (inline && switches != null && !blocked && !(denied && switches.permissionGranted != true)) {
            QuranText("Phone settings", type.label, Modifier.padding(top = Spacing.s), color = colors.textSecondary)
            QuranText(switches.description(), type.caption, color = colors.textSecondary)
        }
    }
}

@Composable
internal fun LocationPicker(place: String, onClick: () -> Unit) {
    val ink = QuranTheme.colors
    Row(Modifier.heightIn(min = Spacing.touchTarget).clickable(onClickLabel = CHOOSE, role = Role.Button, onClick = onClick)
        .padding(horizontal = Spacing.m, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalAlignment = Alignment.CenterVertically) {
        LucideIcon(LucideIcons.MapPin, ink.accent, size = IconSize.small)
        QuranText(place, QuranTheme.typography.caption, Modifier.weight(1f, fill = false), textAlign = TextAlign.Center)
        LucideIcon(LucideIcons.ChevronDown, ink.accent, size = IconSize.small)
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
