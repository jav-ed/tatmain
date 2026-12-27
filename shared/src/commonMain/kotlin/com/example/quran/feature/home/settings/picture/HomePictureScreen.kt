package com.example.quran.feature.home.settings.picture

import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.HomeText
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.calendar.DateLines
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.sheets.ChoicesSheet
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.AtmosphereEditor
import com.example.quran.core.design.scene.choice.gallery.BackgroundGallery
import com.example.quran.core.design.scene.choice.gallery.BackgroundStrip
import com.example.quran.core.design.scene.choice.gallery.rememberBackgroundSelection
import com.example.quran.core.design.scene.choice.HourPanel
import com.example.quran.core.design.scene.choice.HourTry
import com.example.quran.core.design.scene.choice.PictureTab
import com.example.quran.core.design.scene.choice.TabBody
import com.example.quran.core.design.scene.time.previewAt
import com.example.quran.core.design.theme.SystemBarsFor
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.feature.home.HomeControl
import com.example.quran.feature.home.HomeFace
import com.example.quran.feature.home.PrayerLineText
import com.example.quran.feature.home.restingMarks

/**
 * The starting picture, its light and its movement (Project_Manag/Docs/Design/Home/backdrop_Layers.md), chosen on the home itself: the page is the face of the home ([HomeFace], the code the
 * home is drawn with, so nothing here is a stand-in) at full size, with the sheet of the choices floating over its foot ([ChoicesSheet], shared with the adhan's settings page). A choice changes the home at once and is kept as it is made,
 * so the reader can go back to the home and see it. The finished looks come first as a way to start. The hour of the picture can be tried in Light; that is the page's own and is forgotten
 * with the page, the home keeps the hour it is. The face answers no touch: a tap on the picture puts the sheet down or brings it up, so the whole home can be looked at, with the lines at the foot
 * standing above the head of the sheet as they stand above the player bar. [day] and [prayerLine] are the lines of the home as they are now. The gallery fetches each missing picture through [downloads] when its card is chosen.
 */
@Composable
fun HomePictureScreen(control: HomeControl, sky: SkyNow, day: DateLines, prayerLine: PrayerLineText, use24Hours: Boolean, downloads: DownloadCenter?,
    startOnScene: Boolean, onBack: () -> Unit) = AtmosphereEditor {
    val settings = control.settings
    var previewing by rememberSaveable { mutableStateOf(false) }
    val gallery = rememberBackgroundSelection(downloads, settings.picture) { picture ->
        control.change { it.withPicture(picture) }
    }
    // The minute of the wall clock of the place that is tried, or null for the hour it is now.
    var tried by rememberSaveable { mutableStateOf<Int?>(null) }
    val tabs = PictureTab.offeredFor(settings)
    val hour = HourTry(sky.day, tried, use24Hours) { tried = it }
    val shownSky = remember(sky, tried) { sky.previewAt(tried) }
    // Every way in opens on the backgrounds: the finished looks that Settings opened on are the backgrounds themselves since 2026-12-18.
    var tabName by rememberSaveable { mutableStateOf(PictureTab.Picture.name) }
    val tab = if (tabName == HomeText.hour) PictureTab.Light else PictureTab.valueOf(tabName)
    check(tab in tabs) { "The sheet is on the tab $tab, but ${settings.picture} with the light ${settings.light} offers only $tabs" }
    // How far the lines of the home stand above the foot: the head of the sheet, once it is measured (until then the height of the head at the normal text size).
    var lift by remember { mutableStateOf(PEEK_BEFORE_MEASURED) }
    val holder = rememberSaveableStateHolder()
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = previewing,
        onBackCompleted = { previewing = false })
    if (previewing) {
        ScenePreview(settings, shownSky, hour.takeIf { PictureTab.previewsTime(settings) }) { previewing = false }
        return@AtmosphereEditor
    }
    // Preserve the sheet and its scroll positions without rendering another window under the preview.
    holder.SaveableStateProvider("pictureChoices") {
        BoxWithConstraints(Modifier.fillMaxSize().semantics { paneTitle = HomeText.startingPicture }) {
            // A window too short to show the sheet and the picture together (a phone on its side) normally opens with the sheet down. The face puts its lines where the date leaves them room, and the head
            // floats over the foot ([HomeFace]).
            val short = maxHeight < COMPACT_HEIGHT
            var expanded by rememberSaveable { mutableStateOf(startOnScene || !short) }
            HomeFace(settings, shownSky, day, prayerLine, restingMarks(), atOnce = true, barLift = lift, showMenu = false) { look ->
                // The sky is behind the system bars here as on the home, so their icons follow the sky.
                look.barsDark?.let { SystemBarsFor(it) }
                // A tap on the picture puts the sheet down or brings it up. It sits under the button, and has no node for a screen reader, which has the grip of the sheet for the same thing.
                Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { gallery.dismiss(); expanded = !expanded } })
                val button = Modifier.padding(Spacing.xs).size(Spacing.touchTarget)
                IconSymbolButton(LucideIcons.ChevronLeft, SharedPagesText.back, onBack, button.align(Alignment.TopStart), tint = look.ink)
                IconSymbolButton(LucideIcons.Maximize2, HomeText.fullScreen, { gallery.dismiss(); previewing = true }, button.align(Alignment.TopEnd), tint = look.ink)
            }
            ChoicesSheet(tabs.map { it.label }, tabs.indexOf(tab), onSelect = { gallery.dismiss(); tabName = tabs[it].name }, expanded, { if (!it) gallery.dismiss(); expanded = it }, onPeekHeight = { lift = it }, short = short,
                modifier = if (gallery.expanded.value) Modifier.clearAndSetSemantics {} else Modifier) { index ->
                TabBody(tabs[index], settings, control.change,
                    backgrounds = { BackgroundStrip(settings.picture, gallery, shownSky) },
                    previewTime = { HourPanel(hour) })
            }
            BackgroundGallery(gallery, shownSky, maxHeight)
        }
    }
}

// The height of the head of the sheet and the room around it at the normal text size, for the first frame, before the head is measured.
private val PEEK_BEFORE_MEASURED = 74.dp

// A window shorter than this is compact in height (the boundary of the window size classes): the height of a phone on its side.
private val COMPACT_HEIGHT = 480.dp
