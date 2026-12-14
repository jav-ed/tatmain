package com.example.quran.feature.prayer.times

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.PrimaryButton
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.motion.canvas.DawnLandscape
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.feature.prayer.PrayerControl
import com.example.quran.feature.prayer.PrayerWords
import com.example.quran.feature.prayer.place.PlacePicker

/** Choosing a place replaces this form with today's times in the same page. There is no settings page to back out of. */
@Composable
internal fun PrayerSetup(control: PrayerControl, onOpenMethod: () -> Unit) {
    // No place means no local sunrise yet. This illustration never uses a guessed clock or location.
    Column(
        Modifier.fillMaxWidth().padding(vertical = Spacing.m),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        DawnLandscape(QuranTheme.colors.background)
        QuranText(PrayerWords.CHOOSE_PLACE, QuranTheme.typography.title, Modifier.semantics { heading() }, textAlign = TextAlign.Center)
    }
    PlacePicker(control)
    MethodRow(control.settings.method, onOpenMethod)
}

/** The month and the sliding overview open the same picker in its own page, leaving room for the keyboard. */
@Composable
internal fun CompactPrayerSetup(settings: PrayerSettings, onOpenPlace: () -> Unit, onOpenMethod: () -> Unit) {
    val colors = QuranTheme.colors
    DayArc(SunArcMarks.typicalDay(), line = colors.ornament, hole = colors.background, accent = colors.accent)
    PrimaryButton(PrayerWords.CHOOSE_PLACE, onOpenPlace, Modifier.fillMaxWidth(), icon = LucideIcons.MapPin)
    MethodRow(settings.method, onOpenMethod)
}

/** Default describes the app's starting method, never a recommendation inferred from a city. */
@Composable
internal fun MethodRow(method: CalculationMethod, onOpenMethod: () -> Unit) {
    val name = if (method == CalculationMethod.Karachi) "Karachi" else method.displayName
    val current = if (method == PrayerSettings.DEFAULT_METHOD) "$name (default)" else name
    Column(Modifier.fillMaxWidth()) {
        HairlineDivider()
        MenuRow("Calculation method", current, onOpenMethod, icon = LucideIcons.SlidersHorizontal, preview = {
            if (!isLargeText()) QuranText("Change", QuranTheme.typography.label, color = QuranTheme.colors.accent)
        })
    }
}
