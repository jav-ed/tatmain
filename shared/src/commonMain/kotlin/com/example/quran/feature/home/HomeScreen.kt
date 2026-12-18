package com.example.quran.feature.home

import com.example.quran.core.design.components.overview.SwipePages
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
 * One swipe opens a full destination. The prayer pill keeps a compact glance and Yours has only links.
 * Buttons and accessibility actions use the same direction assignments as a finger.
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
    slides: OverviewSlides<HomeContent>,
    page: @Composable (HomeContent, close: () -> Unit) -> Unit,
    /** A finger has slid the home with a slide that brings something: the reader has found the gesture, so the visits stop teaching and the reader's settings remember it. */
    onSlid: () -> Unit,
    overview: @Composable (HomeContent, expand: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The phone that asks for less motion gets names under the arrows when the home teaches, not a hand.
    val still = LocalSystemReducesMotion.current
    val scope = rememberCoroutineScope()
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
    val camera = remember(slides) { SceneCamera.following({ slides.slide?.direction }, { slides.progress }) }
    val guide = rememberHandGuide(shown, playing = teaching)
    // The player bar floats over the home whatever is open over it, so nothing under it moves (owner, 2026-12-11): it is glass over the picture, dimmed with it, and the theme's card once a
    // sheet from below stands under it. The views keep clear of it ([foot]).
    val barLift by LocalBarLift.current
    val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val foot = if (barLift > 0.dp) barLift + navigationBottom else 0.dp
    val scrim = QuranTheme.colors.scrim
    val behind = rememberPictureBehind { scrim.copy(alpha = scrim.alpha * slides.progress) }
    // The bar is the theme's card once what comes is under it, and its colors take a moment to change (rememberBarPalette): a sheet from below early, a page from the side (which the bar floats
    // over until it covers the home) from halfway, a page from above at once, since it reaches the bar only at the end of its way and the card must be there by then (owner, 2026-12-18).
    val sheetUnderBar by remember {
        derivedStateOf {
            val open = slides.slide
            when {
                open == null -> false
                open.direction == FingerDirection.Up -> slides.progress > SHEET_UNDER_BAR
                open.direction == FingerDirection.Down -> open.fullSize && slides.progress > 0f
                else -> open.fullSize && slides.progress > HALF_DIMMED
            }
        }
    }
    val dimmed by remember { derivedStateOf { slides.slide != null && slides.progress > HALF_DIMMED } }

    HomeSceneHost(settings, sky, use24Hours, available = slides.slide == null,
        onChangeBackground = onChangeBackground, modifier = modifier) { surface, backgroundActions, revealing ->
        // Cancel the original finger as soon as the viewer takes over, even during the circular reveal.
        val interactions = if (revealing) Modifier.clearAndSetSemantics {} else {
            Modifier
                .semantics {
                    customActions = if (slides.slide != null) emptyList() else FingerDirection.entries.map { settings.contentOf(it) }.filter { it != HomeContent.Nothing }.map { content ->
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
            // The page covers Home once settled. Release the animated scene and its accessibility tree.
            val covered by remember(slides) { derivedStateOf { slides.slide?.fullSize == true && slides.progress >= 1f } }
            if (!covered) HomeFace(
                settings, sky, day, prayerLine,
                marks = HomeMarks(visible = slides.slide == null, teaching = teaching, guide = guide),
                modifier = if (slides.slide == null) surface else surface.clearAndSetSemantics {},
                touch = HomeTouch(
                    onAllFeatures = onOpenAllFeatures,
                    onPrayerLine = {
                        val direction = settings.directionOf(HomeContent.Prayer)
                        if (direction == null) onOpenPrayerTimes() else scope.launch { slides.open(direction, HomeContent.Prayer, spec, compact = true) }
                    },
                    // Arrows follow the swipe assignment. Only the prayer pill asks for a glance.
                    onMark = { direction ->
                        scope.launch { slides.open(direction, checkNotNull(settings.bringing(direction)) { "A mark is drawn only for a way that brings a view, not for $direction" }, spec) }
                    },
                ),
                camera = if (still || !settings.moving || !settings.picture.hasSky || settings.movement == SceneMovement.None) SceneCamera.Fixed else camera,
                barLift = barLift,
                behind = behind.takeIf { barLift > 0.dp },
                wordsAlpha = { 1f - slides.progress },
            ) { look ->
                // The system bars are over the sky, not over the theme's page, so their icons follow the sky; a picture on the theme's paper leaves them to the theme.
                look.barsDark?.let { SystemBarsFor(it) }
                if (look.barsDark != null) BarOverPicture(if (sheetUnderBar) null else if (dimmed) PictureInk.dimmed else PictureInk(look.ink, look.inkQuiet), behind)
            }
            val candidates = remember(settings) {
                listOf(HomeContent.Calendar, HomeContent.Quran).filter { settings.directionOf(it) != null }
            }
            SwipePages(slides, candidates, spec, page)
            slides.slide?.takeUnless { it.fullSize }?.let { open ->
                val expand = { slides.expand() }
                OverviewHost(slides, open.direction, spec, HomeWords.CLOSE,
                    expand.takeIf { open.content == HomeContent.Prayer }, foot) { overview(open.content, expand) }
            }
        }
    }
}

// A sheet from below covers the room of the player bar once it has come this far.
private const val SHEET_UNDER_BAR = 0.15f

// Past this much of a slide the dimmed picture is dark enough for a light ink.
private const val HALF_DIMMED = 0.5f
