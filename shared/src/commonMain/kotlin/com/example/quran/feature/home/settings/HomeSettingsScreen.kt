package com.example.quran.feature.home.settings

import androidx.compose.runtime.Composable
import com.example.quran.core.calendar.DateLines
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.rows.RowGroup
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.home.HomeControl
import com.example.quran.feature.home.PrayerLineText
import com.example.quran.core.design.scene.SkyNow

/**
 * The choices behind the home (Project_Manag/Docs/Design/Home/home_Settings_Page.md): the page is the home itself in small, with what each of the four slides brings standing at the side it
 * comes from ([HomeMap]), then the starting picture and the quiet extras. The small home is drawn by the code of the home with the sky, the day and the pill of this moment ([sky], [day],
 * [prayerLine]), so a switch of the page shows in it at once.
 */
@Composable
fun HomeSettingsScreen(control: HomeControl, sky: SkyNow, day: DateLines, prayerLine: PrayerLineText, onOpenPicture: () -> Unit, onOpenSlide: (FingerDirection) -> Unit, onBack: () -> Unit) {
    val settings = control.settings
    PageScaffold(title = "Home", onBack = onBack) {
        QuranText("Choose your home picture and what opens when you swipe.", QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
        HomeMap(settings, sky, day, prayerLine, onOpenPicture, onOpenSlide)
        RowGroup("Starting picture") {
            row { MenuRow(settings.picture.label, settings.picture.line, onOpenPicture) }
        }
        RowGroup("On the home") {
            row { SwitchRow("The next prayer", settings.showPrayerLine, { on -> control.change { it.copy(showPrayerLine = on) } }, description = "The prayer to come and the time left, at the bottom") }
            row { SwitchRow("Double tap to read", settings.doubleTapReads, { on -> control.change { it.copy(doubleTapReads = on) } }, description = "Two quick taps on the home open the Quran where you stopped") }
            row { SwitchRow("Always show the arrows", settings.showArrows, { on -> control.change { it.copy(showArrows = on) } }, description = "Keep the arrows at the edges after you have learned to slide") }
            // One flag with "the reader has slid once": on until a finger slides the home, off after it, and switching it on shows the teaching again.
            row { SwitchRow("Show how to slide", !settings.hintSeen, { on -> control.change { it.copy(hintSeen = !on) } }, description = "When the home opens, a hand shows each slide in turn. It stops once you have slid") }
        }
    }
}
