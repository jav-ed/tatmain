package com.example.quran.feature.prayer.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.text.ExplainedText
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.pickers.TabsSection
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Shafaq
import com.example.quran.feature.prayer.PrayerControl

/**
 * The page of the methods (feature Z3): every method of the table by name with the numbers it holds, the chosen one marked and explained under its name, in a short text that is
 * always there and a longer one behind "Read more". The Moonsighting Committee asks for the twilight too. The reader chooses, the page never picks a method for them.
 */
@Composable
fun PrayerMethodScreen(control: PrayerControl, onBack: () -> Unit) {
    val colors = QuranTheme.colors
    PageScaffold(title = "Calculation method", onBack = onBack) {
        QuranText(
            "Communities calculate the times a little differently. Choose the method of the authority closest to you, or the one your community follows.",
            QuranTheme.typography.caption,
            color = colors.textSecondary,
        )
        // One column for the whole list, so the page's own gap between blocks is not put between every two rows and the hairlines sit close to them.
        Column(Modifier.fillMaxWidth()) {
            PrayerSettings.methods.forEachIndexed { index, method ->
                val chosen = control.settings.method == method
                // A hairline between the rows, as in every list of the app, so a long list of methods keeps its rhythm.
                if (index > 0) HairlineDivider()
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
}

// The twilight the Moonsighting Committee's Isha follows (Adhan's own words for the three): general is a mix of the two, red is the one of the Shafi'i, Maliki and Hanbali schools, white the Hanafi one.
@Composable
private fun ShafaqChoice(control: PrayerControl) {
    val twilights = listOf(Shafaq.GENERAL to "General", Shafaq.AHMER to "Red glow", Shafaq.ABYAD to "White glow")
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        TabsSection("Twilight for Isha", twilights.map { it.second }, selected = twilights.indexOfFirst { it.first == control.settings.shafaq }, onSelect = { control.change { s -> s.copy(shafaq = twilights[it].first) } })
        QuranText("General mixes the two. The red glow is the twilight of the Shafi'i, Maliki and Hanbali schools, the white glow the Hanafi one.", QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
    }
}
