package com.example.quran.feature.prayer.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.pickers.TabsSection
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.components.rows.ChoiceRows
import com.example.quran.core.design.components.text.ExplainedText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PrayerSettingsText
import com.example.quran.core.language.words.PrayerTimesText
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Shafaq
import com.example.quran.feature.prayer.PrayerControl

/**
 * The page of the methods (feature Z3): every method of the table by name with the numbers it holds, the chosen one marked and explained under its name, in a short text that is
 * always there and a longer one behind "Read more". The Moonsighting Committee asks for the twilight too. The active method comes first when the page opens.
 */
@Composable
fun PrayerMethodScreen(control: PrayerControl, onBack: () -> Unit) {
    val colors = QuranTheme.colors
    // Pin the initial choice, not each new tap. Moving a row under the reader would lose their place.
    val initial = rememberSaveable { control.settings.method.name }
    val methods = remember(initial) { PrayerSettings.methods.sortedByDescending { it.name == initial } }
    PageScaffold(title = PrayerTimesText.method, onBack = onBack) {
        QuranText(
            PrayerSettingsText.chooseMethod,
            QuranTheme.typography.caption,
            color = colors.textSecondary,
        )
        ChoiceRows(methods) { method ->
            val chosen = control.settings.method == method
            // The chosen method is told by its name in the accent and the ring at the end, not by a wash: a long list kept quiet (the styles of the Arabic on the Fonts page are the same row).
            ChoiceRow(method.displayName, chosen, { control.change { it.copy(method = method) } }) {
                QuranText(MethodWords.summary(method), QuranTheme.typography.caption, color = colors.textSecondary)
            }
            if (chosen) {
                Column(Modifier.padding(bottom = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    ExplainedText(MethodWords.short(method), MethodWords.long, textStyle = QuranTheme.typography.caption, shortColor = colors.textSecondary)
                    if (method == CalculationMethod.MoonsightingCommittee) ShafaqChoice(control)
                }
            }
        }
    }
}

// The twilight the Moonsighting Committee's Isha follows (Adhan's own words for the three): general is a mix of the two, red is the one of the Shafi'i, Maliki and Hanbali schools, white the Hanafi one.
@Composable
private fun ShafaqChoice(control: PrayerControl) {
    val twilights = listOf(Shafaq.GENERAL to PrayerSettingsText.general, Shafaq.AHMER to PrayerSettingsText.redGlow, Shafaq.ABYAD to PrayerSettingsText.whiteGlow)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        TabsSection(PrayerSettingsText.twilight, twilights.map { it.second }, selected = twilights.indexOfFirst { it.first == control.settings.shafaq }, onSelect = { control.change { s -> s.copy(shafaq = twilights[it].first) } })
        QuranText(PrayerSettingsText.twilightAbout, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
    }
}
