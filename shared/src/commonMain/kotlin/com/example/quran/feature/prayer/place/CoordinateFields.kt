package com.example.quran.feature.prayer.place

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.fields.ValueField
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.language.words.PrayerPlaceText

/** Keep the established pair at normal sizes; large text gets full-width numbers rather than broken decimal hints. */
@Composable
internal fun CoordinateFields(input: PlaceInput, onLatitude: (String) -> Unit, onLongitude: (String) -> Unit) {
    val fontScale = LocalDensity.current.fontScale
    val latitude: @Composable (Modifier) -> Unit = { modifier ->
        ValueField(PrayerPlaceText.latitude, input.latitude, onLatitude, modifier, hint = "21.4225", problem = input.latitude.takeIf { it.isNotEmpty() }?.let { input.latitudeProblem }, keyboardType = KeyboardType.Decimal)
    }
    val longitude: @Composable (Modifier) -> Unit = { modifier ->
        ValueField(PrayerPlaceText.longitude, input.longitude, onLongitude, modifier, hint = "39.8262", problem = input.longitude.takeIf { it.isNotEmpty() }?.let { input.longitudeProblem }, keyboardType = KeyboardType.Decimal)
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < 320.dp * fontScale) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) { latitude(Modifier); longitude(Modifier) }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) { latitude(Modifier.weight(1f)); longitude(Modifier.weight(1f)) }
        }
    }
}
