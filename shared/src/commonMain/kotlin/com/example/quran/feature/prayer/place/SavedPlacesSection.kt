package com.example.quran.feature.prayer.place

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.RemoveWithConfirm
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.fields.ValueField
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.place.saved.SavedPrayerPlace
import com.example.quran.core.time.ZonedClock

/** Reuses the current selection rows. Unusable time zones can still be renamed or removed. */
@Composable
internal fun SavedPlacesSection(control: SavedPlacesControl, selectedId: String?, clock: ZonedClock, onSelected: () -> Unit) {
    if (control.items.isEmpty()) return
    PageSection("Saved places") {
        control.items.forEach { record ->
            key(record.id) {
                SavedPlaceRow(record, record.id == selectedId, clock, control, onChoose = { control.select(record.id); onSelected() })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedPlaceRow(record: SavedPrayerPlace, selected: Boolean, clock: ZonedClock, control: SavedPlacesControl, onChoose: () -> Unit) {
    val typography = QuranTheme.typography
    val colors = QuranTheme.colors
    val detail = PlaceWords.detail(record.place, clock, withPoint = true, withCountry = false)
    var renaming by rememberSaveable(record.id, selected) { mutableStateOf(false) }
    var name by rememberSaveable(record.id, record.label) { mutableStateOf(record.label) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        ChoiceRow(record.label, selected, onClick = onChoose, enabled = detail != null) {
            if (record.label != record.place.title) QuranText(record.place.title, typography.caption, color = colors.textSecondary)
            QuranText(detail ?: PlaceWords.ZONE_NOT_KNOWN, typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = colors.textSecondary)
        }
        if (renaming) {
            ValueField("Name of saved place", name, { name = it })
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                PrimaryButton("Save name", { control.rename(record.id, name); renaming = false }, enabled = name.isNotBlank() && '\n' !in name)
                TextButton("Cancel", { name = record.label; renaming = false })
            }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                TextButton("Rename", { renaming = true }, atStart = true)
                RemoveWithConfirm("Delete saved place ${record.label}", "Delete this saved place?", { control.remove(record.id) })
            }
        }
    }
}
