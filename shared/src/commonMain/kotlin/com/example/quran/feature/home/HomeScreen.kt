package com.example.quran.feature.home

import com.example.quran.core.design.scene.SceneCamera
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.glass.rememberPictureBehind
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.calendar.DateLines
import com.example.quran.core.design.components.overview.OverviewHost
import com.example.quran.core.design.components.overview.OverviewSlides
import com.example.quran.core.design.components.overview.overviewFinger
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.BarOverPicture
import com.example.quran.core.design.theme.LocalBarLift
import com.example.quran.core.design.theme.PictureInk
import com.example.quran.core.design.theme.SystemBarsFor
import com.example.quran.core.home.HomeContent
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.feature.home.slides.rememberHandGuide
import com.example.quran.feature.home.slides.teachMillis
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The home (Project_Manag/Docs/Design/Home/linker_Home.md): a quiet picture, the day in words, and one line at the bottom that says which prayer comes next. Everything else is a
 * slide away: what each direction of the finger brings is the reader's choice ([settings]), and every direction opens a view over the picture that follows the finger, shown by [overview]
 * and taken back by the opposite swipe ([OverviewSlides], the swipe views of the app: [overviewFinger] and [OverviewHost] do the work, the home chooses). A view that has a full page is left for it by one button in its header ([fullScreen]) or by a second slide the same way; the page of
 * all features also has a button in the corner ([onOpenAllFeatures]), so no gesture is the only way. Back from a page lands on the view the reader left. For a screen reader the slides are
 * named actions on the home.
 *
 * What the home looks like is [HomeFace], which the page of the starting picture draws too; this screen is what answers a finger: the slides, the teaching and the player bar that floats over the
 * picture.
 *
 * The slides start inside the screen only: a finger that comes down in a strip the system keeps for its own gestures (Back, the shade, home) is left to the system. Until the reader has slid
 * the home with a finger, an arrow at each edge that brings something ([EdgeMarks]) says which way the slide goes (after that only if the reader keeps them), and each visit also
 * teaches for a few seconds: a hand shows each slide in turn, following a curve from its edge, with the sentence that says what the slide brings on top ([HandGuide]; a device that asks
 * for less motion gets the names under the arrows instead). The arrows themselves stand still; only the teaching moves, and it gives way at once: the first touch of any kind ends it, and so does
 * a view that opens. The reader can switch it off in the settings.
 */
@Composable
fun HomeScreen(
    settings: HomeSettings,
    /** The light of this moment from the prayer times of the place and the moon of the day; what the picture draws of the light is the reader's choice ([HomeSettings.light]). */
    sky: SkyNow,
    use24Hours: Boolean,
    /** The day: the figure of the date of the calendar the reader put first, large, and under it quietly the weekday and the other calendar's date ([DayHero]). */
    day: DateLines,
    /** The pill at the bottom: the prayer that comes next and the time left, or the words that ask for a place. Tapping it opens the prayer times. */
    prayerLine: PrayerLineText,
    /** The button in the corner: the page of all features, whatever the slides bring. */
    onOpenAllFeatures: (Offset) -> Unit,
    onChangeBackground: () -> Unit,
    /** The line at the bottom opens this when no direction brings the prayer times. */
    onOpenPrayerTimes: () -> Unit,
    /** The full page of each view that has one: the button in the header of the open view opens it. A view that is not in the map has no such button. */
    fullScreen: Map<HomeContent, () -> Unit>,
    /** A finger has slid the home with a slide that brings something: the reader has found the gesture, so the visits stop teaching and the reader's settings remember it. */
    onSlid: () -> Unit,
    overview: @Composable (HomeContent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The phone that asks for less motion gets names under the arrows when the home teaches, not a hand.
    val still = LocalSystemReducesMotion.current
    val scope = rememberCoroutineScope()
    // The views that have a full page (the map is made again by the caller on every recomposition, so the state asks the latest one). The open view is kept when the home is left for a page and
    // when the phone turns, so Back from a page, and the way into it by a second slide, land on the view again.
    val currentFullScreen by rememberUpdatedState(fullScreen)
    val pageOf = remember { { content: HomeContent -> currentFullScreen[content] } }
    val slides = rememberSaveable(saver = remember(pageOf) { OverviewSlides.saver(pageOf, { it.name }, { HomeContent.valueOf(it) }) }) { OverviewSlides(pageOf) }
    val spec = motionSpec<Float>()
    // The home teaches each visit until a finger has slid it once (or the reader switched the teaching off in the settings): the hand shows each slide in turn, a few seconds in all.
    // The teaching never plays against the reader: the first touch of any kind ends it for the visit (watched below), and so does a view that opens by any way, so it is neither under a finger nor behind a view.
    var learned by remember { mutableStateOf(settings.hintSeen) }
    var teaching by remember { mutableStateOf(!learned && HomeWords.hintOf(settings) != null) }
    val shown = remember(settings) { FingerDirection.entries.filter { settings.contentOf(it) != HomeContent.Nothing } }
    LaunchedEffect(teaching) {
        if (!teaching) return@LaunchedEffect
        delay(teachMillis(shown.size, still))
        teaching = false
    }
    LaunchedEffect(slides.slide != null) { if (slides.slide != null) teaching = false }
    // Observe the existing slide. No second drag recognizer on Home and no motion in an unassigned direction.
    val camera = remember(slides) {
        SceneCamera(vertical = {
            when (slides.slide?.direction) {
                FingerDirection.Up -> -.018f * slides.progress
                FingerDirection.Down -> .018f * slides.progress
                else -> 0f
            }
        }) {
            when (slides.slide?.direction) {
                FingerDirection.Left -> -.42f * slides.progress
                FingerDirection.Right -> .42f * slides.progress
                else -> 0f
            }
        }
    }
    val guide = rememberHandGuide(shown, playing = teaching)
    // The player bar floats over the home whatever is open over it, so nothing under it moves (owner, 2026-12-11): it is glass over the picture, dimmed with it, and the theme's card once a
    // sheet from below stands under it. The views keep clear of it ([foot]).
    val barLift by LocalBarLift.current
    val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val foot = if (barLift > 0.dp) barLift + navigationBottom else 0.dp
    val scrim = QuranTheme.colors.scrim
    val behind = rememberPictureBehind { scrim.copy(alpha = scrim.alpha * slides.progress) }
    val sheetUnderBar by remember { derivedStateOf { slides.slide?.direction == FingerDirection.Up && slides.progress > SHEET_UNDER_BAR } }
    val dimmed by remember { derivedStateOf { slides.slide != null && slides.progress > HALF_DIMMED } }

    HomeSceneHost(settings, sky, use24Hours, available = slides.slide == null,
        onChangeBackground = onChangeBackground, modifier = modifier) { surface, backgroundActions, revealing ->
        // Cancel the original finger as soon as the viewer takes over, even during the circular reveal.
        val interactions = if (revealing) Modifier.clearAndSetSemantics {} else {
            Modifier
                .semantics {
                    customActions = FingerDirection.entries.map { settings.contentOf(it) }.filter { it != HomeContent.Nothing }.map { content ->
                        CustomAccessibilityAction(HomeWords.nameOf(content)) { scope.launch { slides.open(checkNotNull(settings.directionOf(content)), content, spec) }; true }
                    } + backgroundActions
                }
                .pointerInput(Unit) {
                    // Watched on the way down, before any child takes the touch: a finger that is on the glass ends the teaching at once, not only after it has moved far enough to be a slide.
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        teaching = false
                    }
                }
                // The one finger of the home, for the way in and the way back: on the bare home it brings what the reader chose for the way it goes, on an open view (or on the dim area around it) it
                // takes it back (OverviewSlides).
                .overviewFinger(slides, spec, bringing = settings::bringing) {
                    // The first slide that brings something ends the teaching for good.
                    if (!learned) {
                        learned = true
                        onSlid()
                    }
                }
        }
        Box(Modifier.fillMaxSize().then(interactions)) {
            HomeFace(
                settings, sky, day, prayerLine,
                marks = HomeMarks(visible = slides.slide == null, teaching = teaching, guide = guide),
                modifier = surface,
                touch = HomeTouch(
                    onAllFeatures = onOpenAllFeatures,
                    onPrayerLine = {
                        val direction = settings.directionOf(HomeContent.Prayer)
                        if (direction == null) onOpenPrayerTimes() else scope.launch { slides.open(direction, HomeContent.Prayer, spec) }
                    },
                    // A tap on an arrow is a use of the slide: it brings what the slide brings, as the line at the bottom does for the prayer times.
                    onMark = { direction ->
                        scope.launch { slides.open(direction, checkNotNull(settings.bringing(direction)) { "A mark is drawn only for a way that brings a view, not for $direction" }, spec) }
                    },
                ),
                camera = if (still || !settings.moving || !settings.picture.hasSky || settings.movement == SceneMovement.None) SceneCamera.Fixed else camera,
                barLift = barLift,
                behind = behind,
                wordsAlpha = { 1f - slides.progress },
            ) { look ->
                // The system bars are over the sky, not over the theme's page, so their icons follow the sky; a picture on the theme's paper leaves them to the theme.
                look.barsDark?.let { SystemBarsFor(it) }
                if (look.barsDark != null) BarOverPicture(if (sheetUnderBar) null else if (dimmed) PictureInk.dimmed else PictureInk(look.ink, look.inkQuiet), behind)
            }
            slides.slide?.let { open -> OverviewHost(slides, open.direction, spec, HomeWords.CLOSE, fullScreen[open.content], foot) { overview(open.content) } }
        }
    }
}

// A sheet from below covers the room of the player bar once it has come this far.
private const val SHEET_UNDER_BAR = 0.15f

// Past this much of a slide the dimmed picture is dark enough for a light ink.
private const val HALF_DIMMED = 0.5f
