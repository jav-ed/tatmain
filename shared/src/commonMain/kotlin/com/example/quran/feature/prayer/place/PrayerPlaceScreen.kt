package com.example.quran.feature.prayer.place

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.selection.ChoiceChip
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.fields.SearchField
import com.example.quran.core.design.components.fields.ValueField
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.place.DevicePlace
import com.example.quran.core.prayer.place.LocateResult
import com.example.quran.core.prayer.place.PlaceIndex
import com.example.quran.core.prayer.place.PlaceLocator
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.prayer.place.WorldPlaces
import com.example.quran.feature.prayer.PrayerControl
import kotlinx.coroutines.launch

/**
 * The page of the place (feature Z7): the place that is chosen now, a search over the city list of the app, and the way to type coordinates and a time zone for a place
 * that is not in the list. The list is inside the app and nothing is asked of the network or of the phone's location, so the place stays on the phone (the Privacy page says so).
 * The list is the file of GeoNames cities in the app (Project_Manag/Docs/Azan/Prayer_Times/place_Sources.md). Saved places have separate minute adjustments and can be renamed or removed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrayerPlaceScreen(control: PrayerControl, onBack: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    var query by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var latitude by rememberSaveable { mutableStateOf("") }
    var longitude by rememberSaveable { mutableStateOf("") }
    var zone by rememberSaveable { mutableStateOf(control.clock.deviceZoneId) }
    // The list is one file in the app, read once and kept: the first search waits a moment, the next ones do not.
    val index by produceState<PlaceIndex?>(null) { value = WorldPlaces.load() }
    val results = remember(query, index) { index?.search(query).orEmpty() }
    // Two places of one name in one country (the Springfields) are told apart by their point.
    val sameName = remember(results) { results.groupingBy { it.name to it.country }.eachCount() }
    val choose: (PrayerPlace) -> Unit = { place ->
        control.savedPlaces.add(place)
        onBack()
    }

    PageScaffold(title = "Place", onBack = onBack) {
        SavedPlacesSection(control.savedPlaces, control.settings.savedPlaceId, control.clock, onSelected = onBack)
        control.locator?.let { locator -> UseMyPlace(locator, control, choose) }
        SearchField(query, { query = it }, hint = "Search a city or a country", onGo = {
            results.firstOrNull { control.clock.isKnown(it.zoneId) }?.let(choose)
        })
        if (query.isNotBlank() && index != null && results.isEmpty()) {
            QuranText("No place of the list begins like that. The list holds every place of more than 15,000 people and every capital, so a smaller town can be typed in below by its coordinates.", typography.caption, color = colors.textSecondary)
        }
        Column(Modifier.fillMaxWidth()) {
            results.forEachIndexed { index, place ->
                if (index > 0) HairlineDivider()
                PlaceResult(place, PlaceWords.detail(place, control.clock, withPoint = (sameName[place.name to place.country] ?: 0) > 1)) { choose(place) }
            }
        }

        PageSection("Or type the coordinates") {
            QuranText("For a place that is not in the list. Your phone's map or a trusted atlas gives the degrees. Nothing you type here is sent anywhere.", typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = colors.textSecondary)
            val input = PlaceInput(name, latitude, longitude, zone)
            ValueField("Name of the place (optional)", name, { name = it }, hint = "Home")
            // The two degrees stay a pair when space allows and become full-width fields at large text sizes.
            CoordinateFields(input, { latitude = it }, { longitude = it })
            ValueField("Time zone", zone, { zone = it }, hint = "Asia/Riyadh", problem = zone.takeIf { it.isNotEmpty() }?.let { input.zoneProblem(control.clock) })
            ZoneSuggestions(zone, index?.zoneIds.orEmpty()) { zone = it }
            val problem = input.problem(control.clock)
            PrimaryButton("Save and use this place", { choose(input.place(control.clock)) }, enabled = problem == null)
            // Fields with input already explain their own errors. Only prompt for a missing value here.
            val missing = when {
                input.latitudeProblem != null -> latitude.isEmpty()
                input.longitudeProblem != null -> longitude.isEmpty()
                else -> zone.isEmpty()
            }
            if (missing && problem != null && (latitude.isNotEmpty() || longitude.isNotEmpty())) {
                QuranText(problem, typography.caption, color = colors.textSecondary)
            }
        }
    }
}

// One reading of the phone's place, only when the reader taps (feature Z7). The phone asks the reader first. What went wrong is said in words with the way on, and nothing is kept
// of a reading that failed. The button is not there on a device that has no locator.
@Composable
private fun UseMyPlace(locator: PlaceLocator, control: PrayerControl, choose: (PrayerPlace) -> Unit) {
    val scope = rememberCoroutineScope()
    var looking by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    PageSection("Where you are") {
        QuranText(
            "Reads where you are once, when you tap, and works the times out from it. Your phone asks you first, and the app asks for the approximate place only. Nothing is sent anywhere, and the app keeps only the place, to about a kilometre.",
            QuranTheme.typography.caption,
            color = QuranTheme.colors.textSecondary,
        )
        PrimaryButton(if (looking) "Looking for your place" else "Use my place", {
            scope.launch {
                looking = true
                problem = DevicePlace.zoneProblem(control.clock)
                if (problem == null) {
                    when (val reading = locator.locate()) {
                        is LocateResult.Found -> choose(DevicePlace.placeOf(reading.coordinates, control.clock))
                        is LocateResult.Failed -> problem = PlaceWords.locateProblem(reading.problem)
                    }
                }
                looking = false
            }
        }, enabled = !looking)
        problem?.let { QuranText(it, QuranTheme.typography.caption, color = QuranTheme.colors.text) }
    }
}

// A place whose time zone this phone does not know is shown with the reason and cannot be chosen: a choice that cannot work is never offered as one.
@Composable
private fun PlaceResult(place: PrayerPlace, detail: String?, onChoose: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().then(if (detail != null) Modifier.clickable(role = Role.Button, onClick = onChoose) else Modifier).padding(vertical = Spacing.m),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        QuranText(place.name, QuranTheme.typography.body.copy(fontWeight = FontWeight.SemiBold))
        QuranText(detail ?: PlaceWords.ZONE_NOT_KNOWN, QuranTheme.typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = if (detail != null) QuranTheme.colors.textSecondary else QuranTheme.colors.text)
    }
}

// The zones the list knows, as chips under the field when what was typed does not complete to one yet: a few that contain it, so the right name is a tap away.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ZoneSuggestions(typed: String, known: List<String>, onPick: (String) -> Unit) {
    val wanted = typed.trim().lowercase()
    val matches = remember(wanted, known) { if (wanted.length < 2) emptyList() else known.filter { wanted in it.lowercase() && it.lowercase() != wanted }.take(MAX_SUGGESTIONS) }
    if (matches.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        matches.forEach { ChoiceChip(it, selected = false, onClick = { onPick(it) }) }
    }
}

private const val MAX_SUGGESTIONS = 6
