package com.example.quran.offscreen.checks

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import com.example.quran.offscreen.tapTarget

/** Inspect the merged node a reader encounters. A visible label alone does not establish a role or state. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.checkControl(value: String) {
    val parts = value.split(" | ", limit = 2)
    require(parts.size == 2) { "checkcontrol expects a role and a label separated by |" }
    val role = when (parts.first()) {
        "button" -> Role.Button
        "radio" -> Role.RadioButton
        "switch" -> Role.Switch
        "checkbox" -> Role.Checkbox
        "tab" -> Role.Tab
        else -> error("Unknown checkcontrol role: ${parts.first()}")
    }
    val control = tapTarget(parts.last())
    control.assertIsDisplayed().assertHasClickAction().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, role))
    val node = control.fetchSemanticsNode()
    // This is the audit threshold. Lowering a component token must still fail the check.
    val minimum = with(density) { 48.dp.roundToPx() }
    check(node.size.width >= minimum && node.size.height >= minimum) {
        "$role measures ${node.size}, expected at least $minimum px in each direction"
    }
    val selection = node.config.getOrNull(SemanticsProperties.Selected)
    val toggle = node.config.getOrNull(SemanticsProperties.ToggleableState)
    when (role) {
        Role.Button -> check(selection == null && toggle == null) { "An action must not announce selection or checked state" }
        Role.RadioButton, Role.Tab -> check(selection != null) { "$role is missing its selection state" }
        Role.Switch, Role.Checkbox -> check(toggle != null) { "$role is missing its checked state" }
    }
}

/** Real key presses catch lost focus when a page rebuilds, which tapping each tab independently cannot detect. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.checkTabs(value: String) {
    val labels = value.split(" | ")
    require(labels.size >= 2 && labels.distinct().size == labels.size) { "checktabs expects at least two unique labels" }
    fun tab(index: Int): SemanticsNodeInteraction = tapTarget(labels[index])
    fun verify(index: Int) {
        waitForIdle()
        checkControl("tab | ${labels[index]}")
        tab(index).assertIsFocused().assertIsSelected()
        labels.indices.filter { it != index }.forEach { tab(it).assertIsNotSelected() }
    }
    fun move(start: Int, key: Key, end: Int) {
        tab(start).performKeyInput { pressKey(key) }
        verify(end)
    }
    val first = tab(0).fetchSemanticsNode().positionInRoot
    val second = tab(1).fetchSemanticsNode().positionInRoot
    val (next, previous) = when {
        second.y > first.y -> Key.DirectionDown to Key.DirectionUp
        second.x < first.x -> Key.DirectionLeft to Key.DirectionRight
        else -> Key.DirectionRight to Key.DirectionLeft
    }
    tab(0).performSemanticsAction(SemanticsActions.RequestFocus)
    verify(0)
    // A wrapped tab group also needs to keep the column when moving between rows.
    if (second.y == first.y) {
        val below = labels.indices.firstOrNull { tab(it).fetchSemanticsNode().positionInRoot.y > first.y }
        if (below != null) {
            move(0, Key.DirectionDown, below)
            move(below, Key.DirectionUp, 0)
        }
    }
    for (i in 1..labels.lastIndex) move(i - 1, next, i)
    move(labels.lastIndex, next, 0)
    move(0, previous, labels.lastIndex)
    move(labels.lastIndex, Key.MoveHome, 0)
    move(0, Key.MoveEnd, labels.lastIndex)
    // Leaving from the first tab catches a broken group that simply visits each sibling in order.
    move(labels.lastIndex, Key.MoveHome, 0)
    tab(0).performKeyInput { pressKey(Key.Tab) }
    waitForIdle()
    val focus = onAllNodes(isFocused()).fetchSemanticsNodes()
    check(focus.size == 1 && labels.indices.none { tab(it).fetchSemanticsNode().id == focus.single().id }) {
        "Tab must move keyboard focus outside the group"
    }
    onNode(isFocused()).performKeyInput {
        keyDown(Key.ShiftLeft)
        pressKey(Key.Tab)
        keyUp(Key.ShiftLeft)
    }
    verify(0)
    println("Checked ${labels.size} tabs, selection, target size, arrows, wrapping, Home, End and Tab traversal")
}
