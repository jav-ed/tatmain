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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.components.controls.selection.ChoiceChip
import com.example.quran.core.design.components.pages.ChoicesSheet
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.choice.Change
import com.example.quran.core.design.scene.choice.DrawingOffers
import com.example.quran.core.design.scene.choice.HourTry
import com.example.quran.core.design.scene.choice.PictureTab
import com.example.quran.core.design.scene.choice.TabBody
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.core.prayer.adhan.background.PlayerBackgrounds
import com.example.quran.core.prayer.adhan.look.AdhanEffect
import com.example.quran.core.prayer.adhan.look.AdhanPicture
import com.example.quran.core.prayer.adhan.words.AdhanText
import com.example.quran.core.prayer.adhan.words.ListeningCue
import com.example.quran.core.prayer.adhan.words.ListeningTimeline
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.scene.drawing.LocalCallShare
import com.example.quran.core.scene.ReadyPlaces
import com.example.quran.core.scene.painted.PaintedLandscape
import com.example.quran.core.scene.painted.readyPlaces
import com.example.quran.core.scene.drawing.OurDrawing
import com.example.quran.core.scene.picturesWith
import com.example.quran.core.time.TimeText
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.entries.ScreenWiring
import com.example.quran.entries.home.rememberHomeMoment
import com.example.quran.feature.prayer.adhan.AdhanLookControl
import com.example.quran.feature.prayer.adhan.AdhanScreen
import com.example.quran.feature.prayer.adhan.AdhanShown
import com.example.quran.feature.prayer.adhan.player.*
import com.example.quran.feature.prayer.adhan.player.scene.FlagLayout
import com.example.quran.feature.prayer.adhan.settings.AdhanLookWords
import com.example.quran.feature.prayer.adhan.settings.AdhanTab
import com.example.quran.feature.prayer.adhan.settings.AdhanTabBody
import com.example.quran.feature.prayer.adhan.settings.PrayerTry
import com.example.quran.feature.prayer.call.voices.SoundSheetLayers
import com.example.quran.feature.prayer.call.voices.rememberSoundSheets

/** A silent moment in the same scene and recording the reader can open from Sound. */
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
    val drawn = readyPlaces()
    val scene = control.look.sceneOf(home, drawn)
    val center = wiring.state.downloads
    val art = center?.backgrounds
    if (center != null && art != null) RequestPresets(center)
    val selected = art?.selection?.collectAsState()?.value
    val custom = art == null || selected == PlayerBackgrounds.CUSTOM
    var details by rememberSaveable { mutableStateOf<String?>(null) }
    val call = prayers.call
    val settings = call?.settings
    val voiceId = settings?.voiceIds?.get(tried)?.takeIf { settings.kindOf(tried) == CallKind.Adhan }
        ?: settings?.defaultVoiceId ?: AdhanVoices.DEFAULT_ID
    val voice by key(voiceId) { produceState<AdhanVoice?>(null) { value = AdhanVoices.byId(voiceId) } }
    val shown by key(voice, center) {
        produceState<AdhanShown.Timed?>(null) {
            val recording = voice ?: return@produceState
            val timeline = ListeningTimeline.load(recording, center?.timingSource)
            if (timeline != null) value = AdhanShown.Timed(timeline)
            else {
                // A static example never implies timing for an untimed voice.
                val example = AdhanText.load(wiring.platform.oursDrafts).words.phrases.firstOrNull { it.id == "hayya-salah" }
                if (example != null) value = AdhanShown.Timed(ListeningTimeline(listOf(ListeningCue(example, 0))))
            }
        }
    }
    val position = ((voice?.lengthMs ?: 0) * PREVIEW_SHARE).toInt()
    val tabs = buildList {
        if (art != null) add(PictureTab.Looks.label)
        add(PictureTab.Picture.label)
        if (custom) addAll(PictureTab.offeredFor(scene).filter { it == PictureTab.Light || it == PictureTab.Movement }.map { it.label })
        addAll(AdhanTab.entries.map { it.label })
    }
    var tabName by rememberSaveable { mutableStateOf(if (custom) PictureTab.Picture.label else PictureTab.Looks.label) }
    val selectedTab = tabName.takeIf { it in tabs } ?: tabs.first()
    val sheets = rememberSoundSheets()
    fun useScene() { if (!custom) art.choose(PlayerBackgrounds.CUSTOM) }
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize().semantics { paneTitle = AdhanLookWords.TITLE }) {
        // A window too short for the sheet and the screen together (a phone on its side) opens with the sheet put down, as on the home's picture page.
        val short = maxHeight < COMPACT_HEIGHT
        var expanded by rememberSaveable { mutableStateOf(!short) }
        var cardTop by remember { mutableStateOf<Float?>(null) }
        val footRoom = cardTop?.let { maxHeight - with(density) { it.toDp() } } ?: 0.dp
        val flag = remember { FlagLayout.Editor() }
        // The preview is one picture to a screen reader: there is no playback button here, and the sheet's grip puts the sheet down for a reader who cannot tap the picture.
        Box(Modifier.fillMaxSize().clearAndSetSemantics { contentDescription = AdhanLookWords.PREVIEW }) {
            // The preview is a moment in the middle of a call, as its words are: a place that answers it has half its windows lit.
            val middle = remember { mutableFloatStateOf(PREVIEW_SHARE) }
            CompositionLocalProvider(LocalCallShare provides middle.takeIf { AdhanEffect.LightsAnswer in control.look.effects }) {
                AdhanStage(AdhanScene(center, control.look, home, sky), running = !sheets.open && details == null, flag = flag) {
                    AdhanScreen(tried, timeText, shown, control.look.showMeaning, control.look.effects.takeUnless { sheets.open || details != null }.orEmpty(), calling = true,
                        onStop = null, footRoom = footRoom, voice = voice, position = position, showWave = !expanded,
                        editorFlag = flag.takeIf { selected?.startsWith("background:aqsa") == true })
                }
            }
            Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { expanded = !expanded } })
        }
        IconSymbolButton(LucideIcons.ChevronLeft, "Back", onBack, Modifier.align(Alignment.TopStart).windowInsetsPadding(WindowInsets.safeDrawing).padding(Spacing.xs), tint = Dusk.ink)
        ChoicesSheet(tabs, tabs.indexOf(selectedTab), onSelect = { tabName = tabs[it] }, expanded, { expanded = it }, onPeekHeight = {}, short = short, onCardTop = { cardTop = it }) { index ->
            val picture = PictureTab.entries.firstOrNull { it.label == tabs[index] }
            if (picture == PictureTab.Looks) {
                Presets(checkNotNull(center), { details = it })
            } else if (picture != null) {
                if (picture == PictureTab.Picture) SameAsHome(control, custom, ::useScene)
                if (picture == PictureTab.Light) PrayerTry(tried, ready != null) { triedName = it.name }
                TabBody(picture, scene, sky, { edit -> useScene(); sceneChange(control, home)(edit) },
                    HourTry(day, null, use24Hours) {}, pictures = picturesWith(drawn), active = custom)
                if (picture == PictureTab.Picture) DrawingOffers(center, drawn)
            } else {
                AdhanTabBody(AdhanTab.entries.first { it.label == tabs[index] }, control, call, sheets, tried, voice, custom,
                    animatedArt = selected?.startsWith("background:") == true, hasWords = shown != null)
            }
        }
        if (center != null) PresetDownload(center, details, { details = null })
        if (call?.audio != null && call.downloads != null) SoundSheetLayers(call, sheets, wiring.prayerWindow(), previewSky = sky)
    }
}

// A change made in the home's tabs is made to the adhan's scene: the first one takes the scene the adhan stood on (the home's) as its own, and the home keeps its picture. It is made to the
// reader's own choice, a drawn or painted place included while it is not on the phone, so a change of the light does not lose it.
private fun sceneChange(control: AdhanLookControl, home: HomeSettings): Change = { change -> control.change { it.copy(picture = AdhanPicture.of(change(it.sceneOf(home, ready = ReadyPlaces(OurDrawing.entries.toSet(), PaintedLandscape.entries.toSet()))))) } }

// Trying an illustration keeps the previously edited scene available.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SameAsHome(control: AdhanLookControl, custom: Boolean, activate: () -> Unit) {
    val own = control.look.picture != null
    FlowRow(Modifier.padding(horizontal = Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        if (own && !custom) ChoiceChip("My scene", selected = false, onClick = activate)
        ChoiceChip(AdhanLookWords.SAME_AS_HOME, selected = custom && !own, onClick = { activate(); control.change { it.copy(picture = null) } })
    }
}

// The prayer the page opens on: the next one that calls (after sunrise that is Dhuhr), or Fajr where there are no prayer times.
private fun nextCalled(ready: PrayerOutlook.Ready?): Prayer {
    val next = ready?.next?.prayer ?: return Prayer.FAJR
    return CallSettings.CALLED.firstOrNull { it.ordinal >= next.ordinal } ?: Prayer.FAJR
}

// A window shorter than this is compact in height (the boundary of the window size classes): the height of a phone on its side.
private val COMPACT_HEIGHT = 480.dp

private const val MINUTE = 60L

// How far the call of the preview has gone: the second shahada is called, the middle of the adhan.
private const val PREVIEW_SHARE = 0.5f
