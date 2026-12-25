package com.example.quran.offscreen

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.example.quran.core.model.SavedPassage
import com.example.quran.offscreen.checks.checkControl
import com.example.quran.offscreen.checks.checkTabs
import com.example.quran.offscreen.checks.scrubBench
import com.example.quran.offscreen.standins.OffscreenNetwork

/** One thing the run does after the app has started, written as a line `name: value` of the script. */
class Step(val name: String, val value: String)

/**
 * Does one step on the running app, with no window and no real input: the Compose test tools find the
 * element, send the event inside the app and wait until it is idle. A step that cannot be done stops the run.
 *
 *   checktabs: Text | Layout | Theme | Translations   check keyboard navigation and selection in display order
 *   checkcontrol: button | Clear searches   check the merged accessibility role, state and target size
 *   tap: Aa            taps the one element whose text or description is exactly this, scrolling to it first if needed
 *   tap: Al-Baqara #0  the first of several (the number counts from 0)
 *   type: 2.34         types into the text field   |  clear:  empties it  |  enter:  presses its action key
 *   typeinto: Latitude | 21.4   types into the field whose text or description is the part before the bar, for a page with several fields
 *   hold: 0            holds (long press) the first element that has a long press action, 1 the second, and so on; hold/press also accept surah:ayah
 *   scroll: down|up    scrolls the list one swipe   |  scrollto: 40 brings item 40 into view, or scrollto: 2:21 uses the stable ayah key
 *   swipe: up|down|left|right   moves the finger across the whole screen from inside it, as the home is slid (it is the way the finger goes)
 *   drag: up 0.15      puts a finger down inside the screen and moves it that share of the screen's height (or width) the way it says, and leaves it down, so a picture shows what a screen does
 *                      while it is pulled; `lift:` takes the finger up (a finger that is still down when the run ends is simply gone)
 *   fingerdown: Go to an ayah | 8   puts a finger down on that element, that many dp from its left edge and at its middle in height, and leaves it down; `fingerby: 126 -64` then moves that finger
 *                      by that many dp across and down (up is negative) in small steps, as often as it is said, and `lift:` takes it up. For a control that shows something only under a finger (the lens of a seek bar)
 *   scrubbench: Go to an ayah | 8 | 64 | 14 | 20 | 6   times a finger that drags a seek bar and prints what a move costs and where the time goes (OffscreenBench.kt): not a picture, a measurement
 *   explain: 2:3 | 2   touches the small number 2 in the translation of 2:3, `| 12` that many dp beside it (OffscreenExplanations.kt)
 *   see: Text          stops the run if no element has this text or description
 *   missing: Text      stops the run if one has
 *   wait: 500          lets the app run for that many milliseconds (with a hand-driven clock, see Offscreen.kt, it moves the app clock only)
 *   sleep: 300         lets that many real milliseconds pass, for work that runs in the background (a download) while the app clock stands still
 *   swipein: Play Aaqib Azeez | up 0.3   puts the finger on that element and moves it that share of the screen's height (0.3 when none is said) up or down, as a finger scrolls a list from inside it.
 *                      `left` and `right` move it that share of the screen's width, as a finger slides a row aside (the rows of the reader's own things uncover Delete or Remove so)
 *   holdat: 0.5 0.64     hold an unlabelled surface at fractions of the root width and height
 *   holdon: Remember to be humble   holds (long press) the one element whose text or description is exactly this, as `tap:` finds it: for a row that is not an ayah (a note, a saved place)
 *                      A sheet merges its content into one node, so scroll: swipes from the edge of the whole sheet, which can be a button of its foot, and misses the list above it
 *   scrollinfo:        logs every scroll area with its bounds and how far it is scrolled of how far it can go, to tell a list that cannot scroll from a gesture that misses it
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.perform(step: Step) {
    when (step.name) {
        "checktabs" -> checkTabs(step.value)
        "checkcontrol" -> checkControl(step.value)
        "network" -> OffscreenNetwork.move(step.value)
        "explain" -> touchExplanation(step.value)
        "tap" -> tapTarget(step.value).let { target ->
            // A finger can only touch what is on screen. Without this a tap on an element outside the visible
            // part of a scrolling area would land on whatever is drawn there (it closed a sheet by mistake).
            if (!target.isDisplayed()) scrollIntoView(target)
            check(target.isDisplayed()) { "'${step.value}' is not on screen, even after scrolling to it" }
            target.performClick()
        }
        // Two quick taps on one element, as a finger gives them (the player's ayat open the full reader so). A test tag is looked up too, in the tree before merging, for what has no words of
        // our own to find it by: the ayat, whose words are imported and never typed into a script ("player-ayah-2:34").
        "doubletap" -> (if (onAllNodes(hasTestTag(step.value), useUnmergedTree = true).fetchSemanticsNodes().size == 1) onNode(hasTestTag(step.value), useUnmergedTree = true) else tapTarget(step.value)).let { target ->
            if (!target.isDisplayed()) scrollIntoView(target)
            check(target.isDisplayed()) { "'${step.value}' is not on screen, even after scrolling to it" }
            target.performTouchInput { doubleClick() }
        }
        "type" -> onNode(hasSetTextAction()).performTextInput(step.value)
        "typeinto" -> step.value.split(" | ").let { (label, text) ->
            onNode(hasSetTextAction() and textOrDescription(label)).performTextInput(text)
        }
        "clearinto" -> onNode(hasSetTextAction() and textOrDescription(step.value)).performTextClearance()
        "enterinto" -> onNode(hasSetTextAction() and textOrDescription(step.value)).performImeAction()
        "clear" -> onNode(hasSetTextAction()).performTextClearance()
        "enter" -> onNode(hasSetTextAction()).performImeAction()
        "scroll" -> {
            val direction = step.value.substringBefore(" #")
            val numbered = step.value.substringAfterLast(" #", "")
            val targets = onAllNodes(hasScrollAction())
            val count = targets.fetchSemanticsNodes().size
            check(numbered.isNotEmpty() || count == 1) { "$count scroll areas; use scroll: $direction #<n> to select one" }
            val index = if (numbered.isEmpty()) 0 else checkNotNull(numbered.toIntOrNull()) { "A scroll-area index must be an integer, got '$numbered'" }
            check(index in 0 until count) { "Only $count scroll areas, there is no #$index" }
            targets[index].performTouchInput {
                when (direction) {
                    "down" -> swipeUp()
                    "up" -> swipeDown()
                    else -> error("scroll takes down or up, got '${step.value}'")
                }
            }
        }
        // A slide of the finger across the whole screen, from inside it (as the home takes a slide), for screens that are moved by the finger and not by a list: the home.
        "swipe" -> onRoot().performTouchInput {
            val from = when (step.value) {
                "up" -> Offset(centerX, height * 0.75f) to Offset(centerX, height * 0.25f)
                "down" -> Offset(centerX, height * 0.25f) to Offset(centerX, height * 0.75f)
                "left" -> Offset(width * 0.75f, centerY) to Offset(width * 0.25f, centerY)
                "right" -> Offset(width * 0.25f, centerY) to Offset(width * 0.75f, centerY)
                else -> error("swipe takes up, down, left or right, got '${step.value}'")
            }
            swipe(from.first, from.second, durationMillis = SWIPE_MILLIS)
        }
        // A finger that goes part of the way and stays down: the state of a screen under a pull is one of its pictures, and a finished swipe has let go of it.
        "drag" -> onRoot().performTouchInput {
            val (way, shareText) = step.value.split(" ").also { require(it.size == 2) { "drag takes a way and a share, as in 'drag: up 0.15', got '${step.value}'" } }
            val share = checkNotNull(shareText.toFloatOrNull()) { "The share of a drag is a number like 0.15, got '$shareText'" }
            val (start, along) = when (way) {
                "up" -> Offset(centerX, height * 0.75f) to Offset(0f, -height * share)
                "down" -> Offset(centerX, height * 0.25f) to Offset(0f, height * share)
                "left" -> Offset(width * 0.75f, centerY) to Offset(-width * share, 0f)
                "right" -> Offset(width * 0.25f, centerY) to Offset(width * share, 0f)
                else -> error("drag takes up, down, left or right, got '$way'")
            }
            down(start)
            // A finger moves in many small steps, not in one jump.
            repeat(DRAG_STEPS) { moveBy(along / DRAG_STEPS.toFloat()) }
        }
        "lift" -> onRoot().performTouchInput { up() }
        // A finger on one element that stays down (see the list above): the picture shows what a control does under it, and `fingerby` moves the finger that is down wherever it is.
        // The dp become pixels with the density of the test (`density` of this run), never with the one inside `onRoot().performTouchInput`: that scope counts 1 pixel to the dp whatever the run
        // has, so a path of 126 dp went 63 and every ayah number of a picture was wrong (seen 2026-11-06 on the seek bar: 64 dp up gave a lift of 32 dp).
        "fingerdown" -> step.value.split(" | ").also { require(it.size == 2) { "fingerdown takes an element and a distance, as in 'fingerdown: Go to an ayah | 8', got '${step.value}'" } }.let { (label, fromLeft) ->
            val left = with(density) { checkNotNull(fromLeft.toFloatOrNull()) { "The distance of fingerdown is a number of dp like 8, got '$fromLeft'" }.dp.toPx() }
            tapTarget(label).performTouchInput { down(Offset(left, centerY)) }
        }
        "fingerby" -> {
            val distances = step.value.split(" ").map { checkNotNull(it.toFloatOrNull()) { "fingerby takes two distances in dp like '126 -64', got '${step.value}'" } }
            require(distances.size == 2) { "fingerby takes two distances in dp like '126 -64', got '${step.value}'" }
            val along = with(density) { Offset(distances[0].dp.toPx(), distances[1].dp.toPx()) }
            onRoot().performTouchInput { repeat(DRAG_STEPS) { moveBy(along / DRAG_STEPS.toFloat()) } }
        }
        // Times a finger on a seek bar, see OffscreenBench.kt.
        "scrubbench" -> scrubBench(step.value)
        "hold" -> ayahTarget(step.value).let { target ->
            if (!target.isDisplayed()) target.performScrollTo()
            target.performTouchInput { longClick() }
        }
        // A reference remains exact after scrolling; numeric indexes intentionally address the current composed set.
        "press" -> ayahTarget(step.value).let { target ->
            if (!target.isDisplayed()) target.performScrollTo()
            target.performClick()
        }
        "scrollto" -> if (':' in step.value) {
            val passage = SavedPassage.parse(step.value)
            require(passage.isSingleAyah) { "scrollto needs one ayah key, not ${step.value}" }
            onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex)).performScrollToKey(passage.first.toString())
        } else onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex)).performScrollToIndex(step.value.toInt())
        "reveal" -> scrollIntoView(tapTarget(step.value))
        "see" -> check(matches(step.value).isNotEmpty()) { "Nothing on screen has the text or description '${step.value}'" }
        "missing" -> check(matches(step.value).isEmpty()) { "Something on screen has the text or description '${step.value}'" }
        // Log geometry, not the page's content, when a capture exposes clipping.
        "inspect" -> tapTarget(step.value).fetchSemanticsNode().let { node ->
            val layouts = mutableListOf<TextLayoutResult>()
            if (SemanticsActions.GetTextLayoutResult in node.config) node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            println("Bounds of '${step.value}': ${node.boundsInRoot}; text layouts: ${layouts.map { "${it.size}, lines=${it.lineCount}, overflow=${it.hasVisualOverflow}" }}")
        }
        "swipein" -> step.value.split(" | ").let { (label, way) ->
            val (direction, shareText) = way.split(' ').let { it[0] to (it.getOrNull(1) ?: "0.3") }
            val share = checkNotNull(shareText.toFloatOrNull()) { "The share of a swipe is a number like 0.3, got '$shareText'" }
            val rootSize = onRoot().fetchSemanticsNode().size
            val travel = rootSize.height * share
            val across = rootSize.width * share
            tapTarget(label).performTouchInput {
                val along = when (direction) {
                    "up" -> Offset(0f, -travel)
                    "down" -> Offset(0f, travel)
                    "left" -> Offset(-across, 0f)
                    "right" -> Offset(across, 0f)
                    else -> error("swipein takes up, down, left or right, got '$direction'")
                }
                swipe(start = center, end = center + along, durationMillis = SWIPE_MILLIS)
            }
        }
        "holdat" -> onRoot().performTouchInput {
            val point = step.value.split(" ").map { it.toFloat() }
            require(point.size == 2 && point.all { it > 0f && it < 1f }) {
                "holdat needs x and y inside the screen as fractions, e.g. 0.5 0.64, got '${step.value}'"
            }
            longClick(Offset(width * point[0], height * point[1]))
        }
        "holdon" -> tapTarget(step.value).let { target ->
            if (!target.isDisplayed()) scrollIntoView(target)
            check(target.isDisplayed()) { "'${step.value}' is not on screen, even after scrolling to it" }
            target.performTouchInput { longClick() }
        }
        "scrollinfo" -> onAllNodes(hasScrollAction()).fetchSemanticsNodes().forEachIndexed { index, node ->
            val range = node.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange)
            println("Scroll area #$index: bounds ${node.boundsInRoot}, vertical ${range?.let { "${it.value()} of ${it.maxValue()}" } ?: "none"}")
        }
        "wait", "sleep" -> Thread.sleep(step.value.toLong())
        else -> error("Unknown step '${step.name}'")
    }
    waitForIdle()
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.ayahTarget(value: String) = if (':' in value) {
    val passage = SavedPassage.parse(value)
    require(passage.isSingleAyah) { "hold/press needs one ayah, not $value" }
    onNodeWithTag("reader-ayah-${passage.first}")
} else onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[value.toInt()]

// How long the finger takes to cross the screen in a swipe: long enough that the app sees a drag and not a flick.
private const val SWIPE_MILLIS = 400L

// How many small moves a held drag is made of.
private const val DRAG_STEPS = 20

private fun textOrDescription(label: String): SemanticsMatcher = hasText(label) or hasContentDescription(label)

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.matches(label: String) = onAllNodes(textOrDescription(label)).fetchSemanticsNodes()

// A scroll is an animation, and an animation needs the clock of the app. A run with a hand-driven clock (Offscreen.kt) never advances it by itself, so waiting for the scroll would never end (seen
// 2026-11-04 on a card outside a row that slides sideways): for the scroll the clock runs by itself and goes back to the hand afterwards. Nothing else may animate then, because a thing that moves
// for ever (a movement of the home picture) keeps an automatic clock busy for ever too: choose what is out of sight while the picture stands still.
@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.scrollIntoView(target: SemanticsNodeInteraction) {
    val byHand = !mainClock.autoAdvance
    mainClock.autoAdvance = true
    try {
        target.performScrollTo()
    } finally {
        mainClock.autoAdvance = !byHand
    }
}

// "Al-Baqara #1" means the second match. Without a number there must be exactly one match.
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.tapTarget(value: String) = value.substringAfterLast(" #", "").let { number ->
    // A label of several lines (the player bar at large text) is written with \n, because a step is one line.
    val label = (if (number.isEmpty()) value else value.removeSuffix(" #$number")).replace("\\n", "\n")
    val found = onAllNodes(textOrDescription(label))
    val count = found.fetchSemanticsNodes().size
    if (number.isEmpty()) {
        check(count == 1) { "$count elements have the text or description '$label', add ' #<n>' to pick one" }
        found[0]
    } else {
        check(number.toInt() in 0 until count) { "Only $count elements have '$label', there is no #$number" }
        found[number.toInt()]
    }
}
