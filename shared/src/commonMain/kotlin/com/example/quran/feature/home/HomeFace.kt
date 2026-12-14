package com.example.quran.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.calendar.DateLines
import com.example.quran.core.design.components.controls.SYMBOL_BUTTON_SIZE
import com.example.quran.core.design.components.controls.SymbolButton
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.design.glass.PictureBehind
import com.example.quran.core.design.glass.recordedAsBehind
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.design.scene.SceneLook
import com.example.quran.core.design.scene.SceneBackdrop
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.sceneLook
import com.example.quran.core.design.scene.shownSky
import com.example.quran.feature.home.slides.EdgeMarks
import com.example.quran.feature.home.slides.FOOT_MARGIN
import com.example.quran.feature.home.slides.HandGuide
import com.example.quran.feature.home.slides.arrowTop
import com.example.quran.feature.home.slides.prayerLineNamesSlideUp

/**
 * What the face of the home does when it is touched: the button in the corner, the pill at the bottom and the marks at the edges. A face that is given none ([HomeFace]'s `touch` is null)
 * answers no touch at all, a tap goes through it to what is behind: it is the picture of the home that the page of the starting picture shows.
 */
internal class HomeTouch(val onAllFeatures: () -> Unit, val onPrayerLine: () -> Unit, val onMark: (FingerDirection) -> Unit)

/** The marks at the edges: shown ([visible]) or hidden by a view that is open over the home, and, while the reader has not slid the home yet, [teaching] with the hand of the [guide]. */
internal class HomeMarks(val visible: Boolean, val teaching: Boolean, val guide: HandGuide)

/** The marks of a home that teaches nothing and has no view over it: they stand in place. */
@Composable
internal fun restingMarks(): HomeMarks = HomeMarks(visible = true, teaching = false, guide = remember { HandGuide() })

/**
 * The face of the home: the picture, the day in words, the pill at the bottom that names the next prayer, the button in the corner and the marks at the edges, all as the home shows them. The home
 * draws it and so does the page where the reader chooses the picture, so what that page shows is what the home looks like and the pieces are placed in this one place
 * (Project_Manag/Docs/Design/Home/backdrop_Layers.md). The face chooses the ink and the veil for where its own date ends as laid out ([sceneLook]), and measures that by itself.
 *
 * [touch] is what answers a finger (none: a picture of the home). [atOnce] says that a change of the ink and the veil happens in the same frame, as it must where the reader's own choice moves
 * it; the home leaves it false, because there only the clock moves the sky. [barLift] is how far the lines at the bottom stand above the foot while something floats there (the player bar, the
 * choices of the picture page), as long as the date leaves them room above it: where it does not (a phone on its side, the largest text on a small phone) the lines stay where the home has them,
 * what floats covers them, and the pill about the next prayer, which would show through, is left unseen. [wordsAlpha] is read while drawing, so a view that fades the words as it comes over the home recomposes nothing. [behind] keeps the picture's drawing for the glass of a player bar that floats over it. [insets]
 * are the strips the words keep clear of: the safe area of the screen, or, for a copy of the home drawn small (the Home page of the settings), those of a typical phone, so it looks the same on every device. [extras] stands
 * over the words inside the insets, with the look that was chosen: where a caller puts what depends on the ink (the system bars, a button).
 */
@Composable
internal fun HomeFace(
    settings: HomeSettings,
    sky: SkyNow,
    day: DateLines,
    prayerLine: PrayerLineText,
    marks: HomeMarks,
    modifier: Modifier = Modifier,
    touch: HomeTouch? = null,
    atOnce: Boolean = false,
    barLift: Dp = 0.dp,
    wordsAlpha: () -> Float = { 1f },
    behind: PictureBehind? = null,
    insets: WindowInsets = WindowInsets.safeDrawing,
    extras: @Composable BoxScope.(SceneLook) -> Unit = {},
) {
    val density = LocalDensity.current
    // The date as laid out: it grows with the text size and with its words, so the face measures where it ends, as a share of its own height. The sun and the moon keep clear of it, and the ink
    // and the veil are chosen for its last line too. Until the first layout nothing is known and the picture is drawn for the layout of a phone with a normal text size (0).
    var faceHeight by remember { mutableIntStateOf(0) }
    var faceWidth by remember { mutableStateOf(0.dp) }
    var dayHeight by remember { mutableIntStateOf(0) }
    // How tall the pill about the next prayer stands as laid out (it grows with the text size and with its words): what stands over it is placed from this, not from a guess.
    var pillHeight by remember { mutableStateOf(0.dp) }
    var pillWidth by remember { mutableStateOf(0.dp) }
    // Larger text makes the date longer downward, into the crowns of the palms, so it starts higher by as much as the text has grown (all of it at twice the size).
    val dayPadding = DAY_TOP - DAY_LIFT_AT_TWICE * (density.fontScale - 1f).coerceIn(0f, 1f)
    val dayTop = insets.getTop(density) + with(density) { dayPadding.roundToPx() }
    val wordsBottom = if (faceHeight == 0 || dayHeight == 0) 0f else (dayTop + dayHeight).toFloat() / faceHeight
    // The foot: the arrow of the slide up, and the pill about the next prayer. Where that slide brings the prayer times the pill stands on its arrow, as the name of the slide (a little into the
    // slot of the arrow, which is larger than its chevron). Where the reader put the prayer times on another edge the pill is a button of its own at the foot, and the arrow stands above it.
    val onTrail = settings.prayerLineNamesSlideUp
    val arrowBottom = if (settings.showPrayerLine && !onTrail) Spacing.xl + pillHeight else FOOT_MARGIN
    val footTop = arrowTop(arrowBottom)
    val pillBottom = if (onTrail) footTop - Spacing.xs else Spacing.xl
    // The lines at the bottom stand [barLift] above the foot as long as the date leaves them room above that; where it leaves none they stay where the home has them. What they need above the lift
    // is the whole foot: the top of the arrow, or of the pill that stands on it. Until the date is measured the lift is given as it is.
    val linesHeight = if (onTrail) pillBottom + pillHeight else footTop
    val roomBelowDate = with(density) { (faceHeight - insets.getBottom(density) - dayTop - dayHeight).toDp() }
    val lift = if (faceHeight == 0 || dayHeight == 0 || roomBelowDate >= barLift + linesHeight) barLift else 0.dp
    // The phone that asks for less motion, like a reader who lets nothing move, gets the picture without its movement.
    val scene = settings.sceneShown(systemStill = LocalSystemReducesMotion.current)
    val pictureSky = shownSky(scene, sky.moment)
    val look = sceneLook(settings.picture, pictureSky, wordsBottom, atOnce)
    Box(modifier.fillMaxSize().background(look.background).onSizeChanged { faceHeight = it.height; faceWidth = with(density) { it.width.toDp() } }) {
        // The veil under the foot reaches up to the top of it, from the bottom of the screen: the bar of the system stands under the foot, so its height is part of it.
        SceneBackdrop(
            scene, pictureSky, sky.moon, look, wordsBottom, barLift = lift, foot = linesHeight + with(density) { insets.getBottom(density).toDp() },
            modifier = if (behind == null) Modifier else Modifier.recordedAsBehind(behind),
        )
        // What stands on the scene fades as a view comes over it, so the edge of the view never cuts a line of it in half.
        Box(Modifier.fillMaxSize().windowInsetsPadding(insets).padding(bottom = lift).graphicsLayer { alpha = wordsAlpha() }) {
            CornerButton(touch, look.ink)
            DayHero(day, look.ink, look.inkQuiet, Modifier.align(Alignment.TopCenter).padding(top = dayPadding, start = Spacing.xl, end = Spacing.xl).onSizeChanged { dayHeight = it.height })
            if (settings.showPrayerLine) {
                // Under what floats at the foot, where the date left no room to lift the lines (the player bar is see-through, its words would print over the pill's), the pill is not shown: it keeps its
                // place, so the arrow stands where it stands, and it is neither seen nor touched nor read out.
                val covered = lift < barLift
                val place = Modifier.align(Alignment.BottomCenter).padding(start = Spacing.xl, end = Spacing.xl, bottom = pillBottom).onSizeChanged { pillHeight = with(density) { it.height.toDp() }; pillWidth = with(density) { it.width.toDp() } }
                PrayerPill(
                    prayerLine, look.ink, look.inkQuiet,
                    onClick = if (covered) null else touch?.onPrayerLine,
                    modifier = if (covered) place.alpha(0f).clearAndSetSemantics { } else place,
                )
            }
            // Where the pill stands on the arrow of the slide up, the hand that teaches that slide passes beside it, never over its words.
            val upAside = if (onTrail) minOf(pillWidth / 2 + HAND_PAST_PILL, faceWidth / 2 - HAND_FROM_SIDE).coerceAtLeast(0.dp) else 0.dp
            EdgeMarks(settings, look.ink, marks.visible, marks.teaching, marks.guide, upBottom = arrowBottom, upAside = upAside, onOpen = touch?.onMark)
            extras(look)
        }
    }
}

// The button in the corner: the page of all features. Without a touch it is the same symbol in the same room, and nothing else.
@Composable
private fun BoxScope.CornerButton(touch: HomeTouch?, ink: Color) {
    val place = Modifier.align(Alignment.TopEnd).padding(Spacing.m)
    if (touch == null) {
        Box(place.size(SYMBOL_BUTTON_SIZE), contentAlignment = Alignment.Center) { LucideIcon(LucideIcons.LayoutGrid, ink, size = IconSize.large) }
        return
    }
    SymbolButton(HomeWords.ALL_FEATURES, touch.onAllFeatures, place) { LucideIcon(LucideIcons.LayoutGrid, ink, size = IconSize.large) }
}

// Where the date starts: under the arrow at the top edge and the name that stands under it while the home teaches (the name of the slide down, 25 dp tall at the normal text size), with a gap that keeps the name off the figure.
private val DAY_TOP = Spacing.xxl * 3 + Spacing.m
private val DAY_LIFT_AT_TWICE = 40.dp

// How far past the side of the pill the hand ends, and how near the side of the screen it may come.
private val HAND_PAST_PILL = 46.dp
private val HAND_FROM_SIDE = 40.dp

// The line of the ring: the pill at the bottom and the arrows at the edges ([EdgeMarks]) are drawn with the same one.
internal const val RING_ALPHA = 0.42f
