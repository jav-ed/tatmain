package com.example.quran.feature.home.settings

import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.HomeText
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
    PageScaffold(title = SharedPagesText.home, onBack = onBack) {
        QuranText(HomeText.introduction, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
        HomeMap(settings, sky, day, prayerLine, onOpenPicture, onOpenSlide)
        RowGroup(HomeText.startingPicture) {
            row { MenuRow(settings.picture.label, settings.picture.line, onOpenPicture) }
        }
        RowGroup(HomeText.onTheHome) {
            row { SwitchRow(HomeText.nextPrayer, settings.showPrayerLine, { on -> control.change { it.copy(showPrayerLine = on) } }, description = HomeText.nextPrayerLine) }
            row { SwitchRow(HomeText.doubleTap, settings.doubleTapReads, { on -> control.change { it.copy(doubleTapReads = on) } }, description = HomeText.doubleTapLine) }
            row { SwitchRow(HomeText.arrows, settings.showArrows, { on -> control.change { it.copy(showArrows = on) } }, description = HomeText.arrowsLine) }
            // One flag with "the reader has slid once": on until a finger slides the home, off after it, and switching it on shows the teaching again.
            row { SwitchRow(HomeText.teach, !settings.hintSeen, { on -> control.change { it.copy(hintSeen = !on) } }, description = HomeText.teachLine) }
        }
    }
}
