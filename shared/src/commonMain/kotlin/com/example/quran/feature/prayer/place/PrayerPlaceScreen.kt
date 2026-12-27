package com.example.quran.feature.prayer.place

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.controls.selection.ActionChip
import com.example.quran.core.design.components.controls.selection.ActionChips
import com.example.quran.core.design.components.fields.SearchField
import com.example.quran.core.design.components.fields.ValueField
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PrayerPlaceText
import com.example.quran.core.language.words.PrayerSettingsText
import com.example.quran.core.prayer.place.DevicePlace
import com.example.quran.core.prayer.place.LocateResult
import com.example.quran.core.prayer.place.PlaceIndex
import com.example.quran.core.prayer.place.PlaceLocator
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.prayer.place.WorldPlaces
import com.example.quran.feature.prayer.PrayerControl
import kotlinx.coroutines.launch

/** Settings opens the same picker as first setup, then returns to the page that asked for a place. */
@Composable
fun PrayerPlaceScreen(control: PrayerControl, onBack: () -> Unit) {
    PageScaffold(title = PrayerSettingsText.place, onBack = onBack) {
        PlacePicker(control, onChosen = onBack)
    }
}

/** A search never needs permission. Only a tap on Use my place may request a single approximate reading. */
@Composable
internal fun PlacePicker(control: PrayerControl, onChosen: () -> Unit = {}) {
    // The form can disappear during search or collapse. Keep the reader's unfinished coordinates in either case.
    val draft = rememberSaveableStateHolder()
    var query by rememberSaveable { mutableStateOf("") }
    var coordinates by rememberSaveable { mutableStateOf(false) }
    val choose: (PrayerPlace) -> Unit = { place ->
        control.savedPlaces.add(place)
        onChosen()
    }
    // Clearing the active place can leave other saved cities. Offer them on first setup as well as in settings.
    SavedPlacesSection(control.savedPlaces, control.settings.savedPlaceId, control.clock, onSelected = onChosen)

    // The local GeoNames index is loaded on demand, including for time zone suggestions.
    val index by produceState<PlaceIndex?>(null, query.isNotBlank() || coordinates) {
        if (query.isNotBlank() || coordinates) value = WorldPlaces.load()
    }
    val results = remember(query, index) { if (query.isBlank()) emptyList() else index?.search(query).orEmpty() }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        // Done dismisses the keyboard. An ambiguous search must never save the first matching city.
        SearchField(query, { query = it }, hint = PrayerPlaceText.search, shortHint = PrayerPlaceText.searchShort)
        if (query.isNotBlank()) {
            CityMatches(results, index == null, control, choose)
        } else if (!coordinates) {
            control.locator?.let { UseMyPlace(it, control, choose) }
        }
        if (query.isBlank() || (index != null && results.isEmpty())) {
            TextButton(
                if (coordinates) PrayerPlaceText.hideCoordinates else PrayerPlaceText.enterCoordinates,
                { coordinates = !coordinates },
                modifier = Modifier.heightIn(min = Spacing.touchTarget), atStart = true,
            )
            if (coordinates) draft.SaveableStateProvider("coordinates") {
                CoordinateForm(control, index?.zoneIds.orEmpty(), choose)
            }
        }
    }
}

@Composable
private fun CityMatches(results: List<PrayerPlace>, loading: Boolean, control: PrayerControl, choose: (PrayerPlace) -> Unit) {
    // Distinguish two places of the same name in one country by their coordinates.
    val sameName = remember(results) { results.groupingBy { it.name to it.country }.eachCount() }
    val colors = QuranTheme.colors
    when {
        loading -> QuranText(PrayerPlaceText.searching, QuranTheme.typography.caption, color = colors.textSecondary)
        results.isEmpty() -> QuranText(PrayerPlaceText.noMatch, QuranTheme.typography.body)
        else -> Column(Modifier.fillMaxWidth()) {
            results.forEachIndexed { i, place ->
                if (i > 0) HairlineDivider()
                val detail = PlaceWords.detail(place, control.clock, withPoint = sameName.getValue(place.name to place.country) > 1)
                if (detail == null) {
                    QuranText(place.name, QuranTheme.typography.body)
                    QuranText(PlaceWords.ZONE_NOT_KNOWN, QuranTheme.typography.caption, color = colors.textSecondary)
                } else {
                    MenuRow(place.name, detail, { choose(place) }, icon = LucideIcons.MapPin)
                }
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
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        PrimaryButton(if (looking) PrayerPlaceText.looking else PrayerPlaceText.useMine, {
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
        }, modifier = Modifier.fillMaxWidth(), enabled = !looking, icon = LucideIcons.MapPin)
        QuranText(
            PrayerPlaceText.checkedOnce,
            QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary,
        )
        problem?.let { QuranText(it, QuranTheme.typography.caption, color = QuranTheme.colors.text) }
    }
}

@Composable
private fun CoordinateForm(control: PrayerControl, zones: List<String>, choose: (PrayerPlace) -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    var name by rememberSaveable { mutableStateOf("") }
    var latitude by rememberSaveable { mutableStateOf("") }
    var longitude by rememberSaveable { mutableStateOf("") }
    var zone by rememberSaveable { mutableStateOf(control.clock.deviceZoneId) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        QuranText(PrayerPlaceText.enterAll, typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = colors.textSecondary)
        val input = PlaceInput(name, latitude, longitude, zone)
        ValueField(PrayerPlaceText.nameOptional, name, { name = it }, hint = PrayerPlaceText.homeHint)
        // The two degrees stay a pair when space allows and become full-width fields at large text sizes.
        CoordinateFields(input, { latitude = it }, { longitude = it })
        ValueField(PrayerPlaceText.zone, zone, { zone = it }, hint = "Asia/Riyadh", problem = zone.takeIf { it.isNotEmpty() }?.let { input.zoneProblem(control.clock) })
        ZoneSuggestions(zone, zones) { zone = it }
        val problem = input.problem(control.clock)
        PrimaryButton(PrayerPlaceText.saveAndUse, { choose(input.place(control.clock)) }, enabled = problem == null)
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

// The zones the list knows, as chips under the field when what was typed does not complete to one yet: a few that contain it, so the right name is a tap away.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ZoneSuggestions(typed: String, known: List<String>, onPick: (String) -> Unit) {
    val wanted = typed.trim().lowercase()
    val matches = remember(wanted, known) { if (wanted.length < 2) emptyList() else known.filter { wanted in it.lowercase() && it.lowercase() != wanted }.take(MAX_SUGGESTIONS) }
    if (matches.isEmpty()) return
    ActionChips {
        matches.forEach { ActionChip(it, onClick = { onPick(it) }) }
    }
}

private const val MAX_SUGGESTIONS = 6
