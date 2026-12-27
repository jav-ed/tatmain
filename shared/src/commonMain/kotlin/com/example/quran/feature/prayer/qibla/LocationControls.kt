package com.example.quran.feature.prayer.qibla

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.key
import com.example.quran.core.language.words.PrayerQiblaText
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
        checking -> LocationAction(PrayerQiblaText.checking, PrayerQiblaText.checkingAbout)
        expired || source == Source.Expired ->
            LocationAction(PrayerQiblaText.checkAgain, PrayerQiblaText.old)
        source == Source.Interrupted ->
            LocationAction(PrayerQiblaText.chooseYours, PrayerQiblaText.gone)
        tooClose -> LocationAction(PrayerQiblaText.noDirection, PrayerQiblaText.tooUncertain)
        problem == LocateProblem.PermissionBlocked && switches?.permissionGranted != true ->
            LocationAction(PrayerQiblaText.blocked, PrayerQiblaText.blockedAbout)
        problem == LocateProblem.PermissionDenied && switches?.permissionGranted != true ->
            LocationAction(PrayerQiblaText.noAccess, PrayerQiblaText.noAccessAbout)
        switches?.locationEnabled == false || (problem == LocateProblem.LocationOff && switches?.locationEnabled != true) ->
            LocationAction(PrayerQiblaText.off, PrayerQiblaText.offAbout)
        problem == LocateProblem.PermissionBlocked || problem == LocateProblem.PermissionDenied || problem == LocateProblem.LocationOff ->
            LocationAction(PrayerQiblaText.available, PrayerQiblaText.availableAbout)
        problem == LocateProblem.TimedOut || problem == LocateProblem.NoSource ->
            LocationAction(PrayerQiblaText.notFound, PrayerQiblaText.notFoundAbout)
        locator == null -> LocationAction(PrayerQiblaText.find, PrayerQiblaText.findAbout)
        else -> LocationAction(PrayerQiblaText.find, PrayerQiblaText.findOrCheck)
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
    val city = if (saved == null) PrayerQiblaText.chooseCity else PrayerQiblaText.changePlace
    val check = if (source == Source.Saved) PrayerQiblaText.useMine else PrayerQiblaText.checkOnceMore
    val cityNote = PrayerQiblaText.cityAbout
    val deviceNote = if (saved != null && source == Source.Saved)
        PrayerQiblaText.travelling
    else PrayerQiblaText.oneCheck
    if (initial && !offline && locator != null) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            PrimaryButton(check, onCheck, Modifier.fillMaxWidth(), icon = LucideIcons.Target)
            QuranText(deviceNote, type.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(Spacing.xs))
            TextButton(city, onOpenPlace, Modifier.heightIn(min = Spacing.touchTarget))
            QuranText(PrayerQiblaText.worksOffline, type.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
        }
        return
    }
    Column(Modifier.fillMaxWidth()) {
        if (source != Source.Saved && saved != null) {
            MenuRow(PrayerQiblaText.useSaved, saved, onUseSaved, icon = LucideIcons.MapPin)
        }
        if (inline) MenuRow(city, cityNote, onOpenPlace, icon = LucideIcons.MapPin)
        if (locator != null) {
            when {
                blocked -> locator.openPermissionSettings?.let { open ->
                    MenuRow(PrayerQiblaText.openApp, PrayerQiblaText.openAppLine, open, icon = LucideIcons.Settings)
                }
                offline -> locator.openLocationSettings?.let { open ->
                    MenuRow(PrayerQiblaText.openLocation, PrayerQiblaText.openLocationLine, open, icon = LucideIcons.Settings)
                }
                else -> MenuRow(check, deviceNote, onCheck, icon = LucideIcons.Target)
            }
        }
        if (!inline) MenuRow(city, cityNote, onOpenPlace, icon = LucideIcons.MapPin)
        val denied = source is Source.Failure && source.problem == LocateProblem.PermissionDenied
        if (inline && switches != null && !blocked && !(denied && switches.permissionGranted != true)) {
            QuranText(PrayerQiblaText.phoneSettings, type.label, Modifier.padding(top = Spacing.s), color = colors.textSecondary)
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
    val location = if (locationEnabled) PrayerQiblaText.locationOn else PrayerQiblaText.locationOff
    val provider = when (gps) {
        LocationSwitches.Gps.Enabled -> PrayerQiblaText.gpsOn
        LocationSwitches.Gps.Disabled -> PrayerQiblaText.gpsOff
        LocationSwitches.Gps.Unavailable -> PrayerQiblaText.gpsNone
    }
    return "$location  ·  $provider"
}

// A nearby city is a label only. Never replace the saved point or send it to a geocoder.
@Composable
internal fun devicePlaceLabel(point: Coordinates): String = key(point) {
    produceState(PrayerQiblaText.savedDevice) {
        val near = withContext(Dispatchers.Default) {
            WorldPlaces.load().nearbyCity(point)
        }
        if (near != null) value = PrayerQiblaText.near(near.title)
    }.value
}
