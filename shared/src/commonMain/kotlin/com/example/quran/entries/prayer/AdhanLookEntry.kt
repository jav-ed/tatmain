package com.example.quran.entries.prayer

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.selection.ChoiceChip
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.components.pages.ChoicesSheet
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.dua.ours.Drafts
import com.example.quran.core.scene.picturesWith
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.scene.drawing.LocalCallShare
import com.example.quran.core.scene.drawing.LocalDrawings
import com.example.quran.core.scene.drawing.OurDrawing
import com.example.quran.core.prayer.adhan.look.AdhanEffect
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.adhan.look.AdhanPicture
import com.example.quran.core.prayer.adhan.words.AdhanText
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.time.TimeText
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.entries.ScreenWiring
import com.example.quran.entries.home.rememberHomeMoment
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.choice.Change
import com.example.quran.core.design.scene.choice.HourTry
import com.example.quran.core.design.scene.choice.PictureTab
import com.example.quran.core.design.scene.choice.DrawingOffers
import com.example.quran.core.design.scene.choice.TabBody
import com.example.quran.feature.prayer.adhan.AdhanLookControl
import com.example.quran.feature.prayer.adhan.AdhanScreen
import com.example.quran.feature.prayer.adhan.AdhanShown
import com.example.quran.feature.prayer.adhan.settings.AdhanLookWords
import com.example.quran.feature.prayer.adhan.settings.AdhanTab
import com.example.quran.feature.prayer.adhan.settings.AdhanTabBody
import com.example.quran.feature.prayer.adhan.settings.PrayerTry
import com.example.quran.feature.prayer.adhan.settings.SheetLine
import com.example.quran.feature.prayer.call.voices.SoundSheetLayers
import com.example.quran.feature.prayer.call.voices.rememberSoundSheets

/**
 * The adhan's own settings page (owner, 2026-12-03: "a settings new page where you have all the settings and you can view it live"): the adhan screen itself at full size, drawn by the same code
 * as the call, with the sheet of the choices floating over its foot, as the home's picture page is built. A choice shows on the screen in the same frame and is kept as it is made. The scene comes
 * first, with the home's own tabs on the adhan's scene (chosen apart from the home), the prayers to try under its light, then the effects, the words and the sound of each prayer. The words of the screen keep
 * above the card, so each choice is seen in them; its Stop does nothing here, so a tap anywhere on the screen puts the sheet down or brings it up instead. The prayer tried is the page's own and is
 * forgotten with it: at first the next prayer that calls, in the sky of its time today.
 */
@Composable
internal fun AdhanLookEntry(wiring: ScreenWiring, onBack: () -> Unit) {
    val prayers = wiring.prayer
    val control = wiring.adhanLook
    val home = wiring.home.settings
    val now by rememberNowSeconds(wiring.calendar.clock)
    val ready = remember(prayers.settings, prayers.calendar, now / MINUTE) { prayerOutlook(prayers.settings, prayers.clock, now, prayers.calendar) } as? PrayerOutlook.Ready
    val use24Hours = prayers.settings.clock == ClockStyle.Hours24
    val moment = rememberHomeMoment(prayers, wiring.calendar)
    var triedName by rememberSaveable { mutableStateOf<String?>(null) }
    val tried = triedName?.let(Prayer::valueOf) ?: nextCalled(ready)
    // The sky of the prayer's own time today; without prayer times there is no such time, and the screen stands in the sky of now.
    val day = moment.sky.day
    val sky = if (ready != null && day != null) SkyNow(day.skyAt(day.minuteOf(ready.timeOf(tried).utcSeconds)), moment.sky.moon, day) else moment.sky
    val timeText = ready?.let { TimeText.clockText(it.timeOf(tried).secondOfDay, use24Hours) }
    val drawn = LocalDrawings.current.keys
    val scene = control.look.sceneOf(home, drawn)
    val scenery = adhanScenery(scene, sky.moment, sky.moon, atOnce = true)
    val shown = previewWords(wiring.platform.oursDrafts)
    // Public builds exclude draft phrases. Offer the meaning switch only when it can affect this preview.
    val offered = AdhanTab.entries.filter { it != AdhanTab.Words || shown != null }
    val tabs = PictureTab.offeredFor(scene).filter { it in SCENE_TABS }.map { it.label } + offered.map { it.label }
    var tabName by rememberSaveable { mutableStateOf(PictureTab.Picture.label) }
    // A restored Words tab waits for the asynchronous phrase check without selecting an invalid index.
    val selectedTab = if (tabName == AdhanTab.Words.label && shown == null) PictureTab.Picture.label else tabName
    check(selectedTab in tabs) { "The sheet is on the tab $tabName, but the adhan's scene ${scene.picture} with the light ${scene.light} offers only $tabs" }
    val sheets = rememberSoundSheets()
    val call = prayers.call
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize().semantics { paneTitle = AdhanLookWords.TITLE }) {
        // A window too short for the sheet and the screen together (a phone on its side) opens with the sheet put down, as on the home's picture page.
        val short = maxHeight < COMPACT_HEIGHT
        var expanded by rememberSaveable { mutableStateOf(!short) }
        var cardTop by remember { mutableStateOf<Float?>(null) }
        val footRoom = cardTop?.let { maxHeight - with(density) { it.toDp() } } ?: 0.dp
        // The preview is one picture to a screen reader: there is no playback button here, and the sheet's grip puts the sheet down for a reader who cannot tap the picture.
        Box(Modifier.fillMaxSize().clearAndSetSemantics { contentDescription = AdhanLookWords.PREVIEW }) {
            // The preview is a moment in the middle of a call, as its words are: a place that answers it has half its windows lit.
            val middle = remember { mutableFloatStateOf(PREVIEW_SHARE) }
            CompositionLocalProvider(LocalCallShare provides middle.takeIf { AdhanEffect.LightsAnswer in control.look.effects }) {
                AdhanScreen(tried, timeText, shown, control.look.showMeaning, control.look.effects, calling = true, scenery = scenery, onStop = null, footRoom = footRoom)
            }
            Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { expanded = !expanded } })
        }
        IconSymbolButton(LucideIcons.ChevronLeft, "Back", onBack, Modifier.align(Alignment.TopStart).windowInsetsPadding(WindowInsets.safeDrawing).padding(Spacing.xs), tint = scenery.ink)
        ChoicesSheet(tabs, tabs.indexOf(selectedTab), onSelect = { tabName = tabs[it] }, expanded, { expanded = it }, onPeekHeight = {}, short = short, onCardTop = { cardTop = it }) { index ->
            val picture = PictureTab.entries.firstOrNull { it.label == tabs[index] }
            if (picture != null) {
                if (picture == PictureTab.Picture) SameAsHome(control)
                TabBody(picture, scene, sky, sceneChange(control, home), HourTry(day, null, use24Hours) {}, pictures = picturesWith(drawn))
                // A drawn place is a card once it is here; until then one row under the cards fetches it.
                if (picture == PictureTab.Picture) DrawingOffers(wiring.state.downloads, drawn)
                if (picture == PictureTab.Light) PrayerTry(tried, ready != null) { triedName = it.name }
            } else {
                AdhanTabBody(AdhanTab.entries.first { it.label == tabs[index] }, control, call, onSound = { sheets.show(it) })
            }
        }
        if (call?.audio != null && call.downloads != null) SoundSheetLayers(call, sheets, wiring.prayerWindow())
    }
}

// A change made in the home's tabs is made to the adhan's scene: the first one takes the scene the adhan stood on (the home's) as its own, and the home keeps its picture. It is made to the
// reader's own choice, a drawn place included while it is not on the phone, so a change of the light does not lose it.
private fun sceneChange(control: AdhanLookControl, home: HomeSettings): Change = { change -> control.change { it.copy(picture = AdhanPicture.of(change(it.sceneOf(home, ready = OurDrawing.entries.toSet())))) } }

// Over the pictures: the way back to the home's own picture, chosen while the adhan has none of its own, with a line that says which it stands on.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SameAsHome(control: AdhanLookControl) {
    val own = control.look.picture != null
    FlowRow(Modifier.padding(horizontal = Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        ChoiceChip(AdhanLookWords.SAME_AS_HOME, selected = !own, onClick = { control.change { it.copy(picture = null) } })
    }
    SheetLine(if (own) AdhanLookWords.OWN_SCENE_LINE else AdhanLookWords.HOME_SCENE_LINE)
}

// The prayer the page opens on: the next one that calls (after sunrise that is Dhuhr), or Fajr where there are no prayer times.
private fun nextCalled(ready: PrayerOutlook.Ready?): Prayer {
    val next = ready?.next?.prayer ?: return Prayer.FAJR
    return CallSettings.CALLED.firstOrNull { it.ordinal >= next.ordinal } ?: Prayer.FAJR
}

/**
 * The words the preview stands with: one moment of a call, the second shahada just called, "come to prayer" being called and "come to success" after it, so the phrase and its neighbours show as
 * they will. Null until the words are read, or in a build that holds none of these rows yet (a public build shows only what the owner has checked).
 */
@Composable
private fun previewWords(drafts: Drafts): AdhanShown? {
    val text by produceState<AdhanText?>(null, drafts) { value = AdhanText.load(drafts) }
    val phrases = text?.words?.phrases ?: return null
    val ids = phrases.map { it.id }
    if (!ids.containsAll(PREVIEW_PHRASES)) return null
    val (before, called, after) = PREVIEW_PHRASES.map { id -> phrases.first { it.id == id }.line() }
    return AdhanShown.Calling(before, called, after)
}

// The home's tabs of the scene that the adhan's page offers: not its finished looks (the row of tabs would not fit) and not its hour (the prayers are tried under the light).
private val SCENE_TABS = setOf(PictureTab.Picture, PictureTab.Light, PictureTab.Movement)

private val PREVIEW_PHRASES = listOf("shahada-risalah", "hayya-salah", "hayya-falah")

// A window shorter than this is compact in height (the boundary of the window size classes): the height of a phone on its side.
private val COMPACT_HEIGHT = 480.dp

private const val MINUTE = 60L

// How far the call of the preview has gone: the second shahada is called, the middle of the adhan.
private const val PREVIEW_SHARE = 0.5f
