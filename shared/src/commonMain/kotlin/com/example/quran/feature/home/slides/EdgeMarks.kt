package com.example.quran.feature.home.slides

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.home.HomeContent
import com.example.quran.core.home.HomeSettings
import com.example.quran.feature.home.HomeWords

// The veil under a name or a sentence is the opposite tone of the ink: a dark wash on a sky of light ink, and a stronger light one on paper, where a thin one would not hold the words over the branches.
private const val VEIL_ON_SKY = 0.3f
private const val VEIL_ON_PAPER = 0.6f

// The sentence of the hand stands where the hand is not going, and clear of the date at any text size (the date grows down towards the middle): for the slide up above the end of the curve, for the
// others below the middle, under the curves the hand draws across it. It is no wider than this share of the width, so it wraps at a large text size.
private val SENTENCE_GAP = 8.dp
private const val SENTENCE_SHARE = 0.86f

// An arrow and its name are one target of at least this size, a finger's width, whatever the arrow's own size.
private val TOUCH = ARROW_SLOT

// A side arrow and its name keep to their half of the width (less a gap in the middle), so the two names never meet however large the text size is; a name that does not fit goes on a second line.
private const val SIDE_SHARE = 0.46f

// The marks stand this far inside the glass, and the arrow of the slide up this far above the bottom of that when nothing stands under it ([FOOT_MARGIN]).
private val EDGE_INSET = Spacing.s
internal val FOOT_MARGIN = Spacing.l

/** How far above the bottom of the safe area the top of the arrow of the slide up stands when its slot starts [bottom] above the bottom of the marks: what the home places the line about the next prayer by. */
internal fun arrowTop(bottom: Dp): Dp = EDGE_INSET + bottom + ARROW_SLOT

/**
 * Whether the line about the next prayer is the name of the slide up: it stands on the arrow of that slide, on the side that faces the screen, as the names of the other edges do, when the line is
 * on and the slide up brings the prayer times. Then the arrow draws no name of its own. Where the reader put the prayer times on another edge, or something else up, the line is a button of its own at the
 * foot and the arrow keeps its name (Project_Manag/Docs/Design/Home/home_Arrows.md).
 */
internal val HomeSettings.prayerLineNamesSlideUp: Boolean get() = showPrayerLine && directionOf(HomeContent.Prayer) == FingerDirection.Up

/** The tag a test finds the mark of [direction] by. The marks are no node for a screen reader, so this is the only thing they say. */
internal fun arrowTag(direction: FingerDirection): String = "home-arrow-${direction.name.lowercase()}"

/**
 * The marks at the edges the slides come from: one chevron ([EdgeArrow]) at each edge that brings something. They stand while the home is being learned, until a finger has slid it once, and
 * after that only where the reader keeps them ([HomeSettings.arrowsShown]). A tap on an arrow, or on its name, brings what the slide brings ([onOpen]): nothing that looks like a way is dead, and a reader who never slides still reaches
 * every overview. While [teaching] (the first seconds of a visit of a reader who has not slid yet) the [guide] brings a hand over each arrow in turn, along a curve, with the sentence that says the slide on top;
 * a device that asks for less motion gets the name of what each edge brings under its arrow (above it at the bottom) instead; the line about the next prayer is the name of the slide up where it
 * stands on that arrow ([prayerLineNamesSlideUp]). [upBottom] is how far above the bottom of the marks the arrow of the slide up stands: [FOOT_MARGIN] at the foot, or above the line about
 * the next prayer where that stands apart from it (its margin and its height as laid out, which grows with the text size and with its words). [upAside] is how far to the side the hand of the
 * slide up ends, to pass beside that line where it stands on the arrow; zero for the straight way up. A slide
 * itself starts anywhere inside the screen. The marks keep clear of the strips the system keeps for its own gestures. For a screen reader the marks are nothing: it has the actions of the
 * home, and the hint is one sentence in a live region, said when it appears. With no [onOpen] the marks are only drawn (the page that chooses the picture shows the home as a picture): they
 * answer no touch, so a tap goes through to what is behind them.
 */
@Composable
internal fun BoxScope.EdgeMarks(settings: HomeSettings, ink: Color, visible: Boolean, teaching: Boolean, guide: HandGuide, upBottom: Dp, upAside: Dp, onOpen: ((FingerDirection) -> Unit)?) {
    val hint = if (teaching) HomeWords.hintOf(settings) else null
    // The hand never comes with reduced motion, so the names are what teaches then.
    val named = teaching && LocalSystemReducesMotion.current
    AnimatedVisibility(visible && (settings.arrowsShown || teaching), Modifier.fillMaxSize(), enter = fadeIn(motionSpec(Motion.STANDARD_MILLIS)), exit = fadeOut(motionSpec(Motion.SLOW_MILLIS))) {
        // The marks are places on the glass, so they do not turn round in a right-to-left layout (the home keeps its directions).
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemGestures.only(WindowInsetsSides.Horizontal)).padding(EDGE_INSET)
                    .semantics { hint?.let { contentDescription = it; liveRegion = LiveRegionMode.Polite } },
            ) {
                for (direction in FingerDirection.entries) {
                    val content = settings.contentOf(direction)
                    if (content == HomeContent.Nothing) continue
                    val nameShown = named && !(direction == FingerDirection.Up && settings.prayerLineNamesSlideUp)
                    Mark(direction, HomeWords.nameOf(content), nameShown, ink, guide, upBottom, upAside, onOpen)
                }
                Sentence(guide, settings, ink, upBottom)
            }
        }
    }
}

// What the hand says while it shows a slide ("Slide up for prayer times"), on a veil, clear of the date and of the hand. It comes and goes with the hand, and is no node for a screen reader, which has
// the same sentence from the live region.
@Composable
private fun BoxScope.Sentence(guide: HandGuide, settings: HomeSettings, ink: Color, upBottom: Dp) {
    val direction = guide.passing ?: return
    val text = HomeWords.slideSentence(direction, settings.contentOf(direction))
    BoxWithConstraints(Modifier.matchParentSize()) {
        val place = when (direction) {
            FingerDirection.Up -> Modifier.align(Alignment.BottomCenter).padding(bottom = upBottom + CHEVRON_FROM_EDGE + HAND_REACH + SENTENCE_GAP)
            else -> Modifier.align(Alignment.TopCenter).padding(top = maxHeight / 2 + HAND_DROP + SENTENCE_GAP)
        }
        Box(
            place.fillMaxWidth(SENTENCE_SHARE).graphicsLayer { alpha = HandPass.sentence(guide.along(direction)) * guide.remaining }.clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            QuranText(text, QuranTheme.typography.label, color = ink, textAlign = TextAlign.Center, modifier = Modifier.background(veilOf(ink), CircleShape).padding(horizontal = Spacing.m, vertical = Spacing.xs))
        }
    }
}

// One mark: the arrow on the edge the slide comes from, and the name of what it brings on the side that faces the screen. The two are one target.
@Composable
private fun BoxScope.Mark(direction: FingerDirection, name: String, named: Boolean, ink: Color, guide: HandGuide, upBottom: Dp, upAside: Dp, onOpen: ((FingerDirection) -> Unit)?) {
    var pressed by remember { mutableStateOf(false) }
    // The target is made once for the life of the mark, so what it calls is read when the tap comes.
    val open by rememberUpdatedState(onOpen)
    // A mark with nothing to open keeps the room of its target and answers no touch and no press.
    val target = if (onOpen == null) Modifier.sizeIn(minWidth = TOUCH, minHeight = TOUCH).clearAndSetSemantics { testTag = arrowTag(direction) } else Modifier.target(direction, { pressed = it }, { open?.invoke(direction) })
    // The arrow stands in the middle of its side whatever hangs under it, so it does not move when the name comes or goes (a column centred as a whole sat 12 dp higher while the name showed).
    val slot = with(LocalDensity.current) { ARROW_SLOT.roundToPx() }
    fun sideAt(horizontal: Alignment.Horizontal) = Alignment { size, space, layoutDirection -> IntOffset(horizontal.align(size.width, space.width, layoutDirection), (space.height - slot) / 2) }
    when (direction) {
        // The name of a side arrow stands under it, not beside it: beside it only the rest of the half is left for the words, and at the largest text size they broke in the middle.
        FingerDirection.Right -> Column(Modifier.align(sideAt(Alignment.Start)).atMostShareOfWidth(SIDE_SHARE).then(target), horizontalAlignment = Alignment.Start) {
            EdgeArrow(direction, ink, guide, pressed)
            Name(name, named, ink)
        }
        FingerDirection.Left -> Column(Modifier.align(sideAt(Alignment.End)).atMostShareOfWidth(SIDE_SHARE).then(target), horizontalAlignment = Alignment.End) {
            EdgeArrow(direction, ink, guide, pressed)
            Name(name, named, ink)
        }
        FingerDirection.Down -> Column(Modifier.align(Alignment.TopCenter).padding(top = Spacing.s).then(target), horizontalAlignment = Alignment.CenterHorizontally) {
            EdgeArrow(direction, ink, guide, pressed)
            Name(name, named, ink)
        }
        FingerDirection.Up -> Column(Modifier.align(Alignment.BottomCenter).padding(bottom = upBottom).then(target), horizontalAlignment = Alignment.CenterHorizontally) {
            Name(name, named, ink)
            EdgeArrow(direction, ink, guide, pressed, aside = upAside)
        }
    }
}

// The tap of a mark, with the press told to the arrow. It is a pointer input and no clickable on purpose: the mark is no node for a screen reader, which has the named actions of the home, so it would
// only say a button without a name. The tag is for the tests alone.
private fun Modifier.target(direction: FingerDirection, onPress: (Boolean) -> Unit, onTap: () -> Unit): Modifier =
    sizeIn(minWidth = TOUCH, minHeight = TOUCH)
        .pointerInput(direction) {
            detectTapGestures(onPress = { onPress(true); tryAwaitRelease(); onPress(false) }, onTap = { onTap() })
        }
        .clearAndSetSemantics { testTag = arrowTag(direction) }

// A group takes the room it needs, but no more than [share] of the width it may have.
private fun Modifier.atMostShareOfWidth(share: Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = (constraints.maxWidth * share).toInt()))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

// A veil of the opposite tone under the name keeps it readable on every picture, also where the sky is a glow (the dusk and the dawn of the photographs measure 2.9 to 4.5 without it, 5.3 and up with it).
// The room under the arrow's own slot is the gap, so a hidden name leaves nothing behind.
@Composable
private fun Name(text: String, shown: Boolean, ink: Color) {
    AnimatedVisibility(shown, enter = fadeIn(motionSpec(Motion.SLOW_MILLIS)), exit = fadeOut(motionSpec(Motion.SLOW_MILLIS))) {
        QuranText(text, QuranTheme.typography.label, color = ink, modifier = Modifier.background(veilOf(ink), CircleShape).padding(horizontal = Spacing.m, vertical = Spacing.xs))
    }
}

private fun veilOf(ink: Color): Color = if (ink.luminance() > 0.5f) Color.Black.copy(alpha = VEIL_ON_SKY) else Color.White.copy(alpha = VEIL_ON_PAPER)
