package com.example.quran.feature.home.settings.picture

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.scene.stillwater.LandscapePalette
import com.example.quran.core.design.scene.stillwater.LandscapeScreen
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.calendar.DateLines
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.SystemBarsFor
import com.example.quran.feature.home.HomeControl
import com.example.quran.feature.home.HomeFace
import com.example.quran.feature.home.PrayerLineText
import com.example.quran.feature.home.restingMarks
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.choice.HourTry
import com.example.quran.core.design.components.pages.ChoicesSheet
import com.example.quran.core.design.scene.choice.PictureTab
import com.example.quran.core.design.scene.choice.DrawingOffers
import com.example.quran.core.design.scene.choice.TabBody
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.scene.drawing.LocalDrawings
import com.example.quran.core.scene.picturesWith

/**
 * The starting picture, its light and its movement (Project_Manag/Docs/Design/Home/backdrop_Layers.md), chosen on the home itself: the page is the face of the home ([HomeFace], the code the
 * home is drawn with, so nothing here is a stand-in) at full size, with the sheet of the choices floating over its foot ([ChoicesSheet], shared with the adhan's settings page). A choice changes the home at once and is kept as it is made,
 * so the reader can go back to the home and see it. The finished looks come first as a way to start. The hour of the picture can be tried in the last tab; that is the page's own and is forgotten
 * with the page, the home keeps the hour it is. The face answers no touch: a tap on the picture puts the sheet down or brings it up, so the whole home can be looked at, with the lines at the foot
 * standing above the head of the sheet as they stand above the player bar. [day] and [prayerLine] are the lines of the home as they are now. The drawn places of ours are cards once they
 * are on the phone; until then a row under the pictures fetches each from [downloads].
 */
@Composable
fun HomePictureScreen(control: HomeControl, sky: SkyNow, day: DateLines, prayerLine: PrayerLineText, use24Hours: Boolean, downloads: DownloadCenter?, onBack: () -> Unit) {
    val settings = control.settings
    var exploring by rememberSaveable { mutableStateOf(false) }
    val drawn = LocalDrawings.current.keys
    // The minute of the wall clock of the place that is tried, or null for the hour it is now.
    var tried by rememberSaveable { mutableStateOf<Int?>(null) }
    val today = sky.day
    val minute = tried
    // What the picture and its cards are drawn in: the hour that is tried, or this moment.
    val shownSky = if (minute != null && today != null) SkyNow(today.skyAt(minute), sky.moon, today) else sky
    val tabs = PictureTab.offeredFor(settings)
    var tabName by rememberSaveable { mutableStateOf(PictureTab.Looks.name) }
    val tab = PictureTab.valueOf(tabName)
    check(tab in tabs) { "The sheet is on the tab $tab, but ${settings.picture} with the light ${settings.light} offers only $tabs" }
    // How far the lines of the home stand above the foot: the head of the sheet, once it is measured (until then the height of the head at the normal text size).
    var lift by remember { mutableStateOf(PEEK_BEFORE_MEASURED) }
    val holder = rememberSaveableStateHolder()
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = exploring,
        onBackCompleted = { exploring = false })
    if (exploring) {
        val colors = QuranTheme.colors
        SystemBarsFor(colors.isDark)
        LandscapeScreen(LandscapePalette(colors.background, colors.text, colors.accent, colors.onAccent), "Done") {
            exploring = false
        }
        return
    }
    // Preserve the sheet and its scroll positions without rendering another window under the lake.
    holder.SaveableStateProvider("pictureChoices") {
        BoxWithConstraints(Modifier.fillMaxSize().semantics { paneTitle = "Starting picture" }) {
            // A window too short to show the sheet and the picture together (a phone on its side) opens with the sheet put down. The face puts its lines where the date leaves them room, and the head
            // floats over the foot ([HomeFace]).
            val short = maxHeight < COMPACT_HEIGHT
            var expanded by rememberSaveable { mutableStateOf(!short) }
            HomeFace(settings, shownSky, day, prayerLine, restingMarks(), atOnce = true, barLift = lift) { look ->
                // The sky is behind the system bars here as on the home, so their icons follow the sky.
                look.barsDark?.let { SystemBarsFor(it) }
                // A tap on the picture puts the sheet down or brings it up. It sits under the button, and has no node for a screen reader, which has the grip of the sheet for the same thing.
                Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { expanded = !expanded } })
                IconSymbolButton(LucideIcons.ChevronLeft, "Back", onBack, Modifier.align(Alignment.TopStart).padding(Spacing.xs), tint = look.ink)
            }
            ChoicesSheet(tabs.map { it.label }, tabs.indexOf(tab), onSelect = { tabName = tabs[it].name }, expanded, { expanded = it }, onPeekHeight = { lift = it }, short = short) { index ->
                if (settings.picture == ScenePicture.Stillwater && (tabs[index] == PictureTab.Picture || tabs[index] == PictureTab.Looks)) {
                    TextButton("Explore Stillwater", onClick = { exploring = true })
                }
                TabBody(tabs[index], settings, shownSky, control.change, HourTry(today, tried, use24Hours) { tried = it }, pictures = picturesWith(drawn))
                // Under the cards, so the pictures stay the first thing of the tab.
                if (tabs[index] == PictureTab.Picture) DrawingOffers(downloads, drawn)
            }
        }
    }
}

// The height of the head of the sheet and the room around it at the normal text size, for the first frame, before the head is measured.
private val PEEK_BEFORE_MEASURED = 74.dp

// A window shorter than this is compact in height (the boundary of the window size classes): the height of a phone on its side.
private val COMPACT_HEIGHT = 480.dp
