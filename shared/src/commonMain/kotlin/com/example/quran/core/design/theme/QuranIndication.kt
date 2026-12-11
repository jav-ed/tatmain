package com.example.quran.core.design.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import kotlinx.coroutines.launch

/**
 * What every tappable thing of the app does while a finger (or a mouse or the keyboard) is on it: a faint wash of the ink
 * colour and, for a press, a small shrink that gives way again when the finger lets go. One indication for the whole app, so
 * a button, a row and a chip answer alike. It is given to everything inside [QuranTheme] as the default indication, which
 * `clickable` uses without being told. With the device asking for less motion ([LocalSystemReducesMotion]) the shrink is
 * left out and only the wash shows.
 */
data class QuranIndication(val wash: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = PressNode(interactionSource, wash)

    private class PressNode(private val interactionSource: InteractionSource, private val wash: Color) :
        Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
        // How far the press and the hover or focus have come, 0 at rest and 1 fully shown.
        private val pressed = Animatable(0f)
        private val highlighted = Animatable(0f)

        override fun onAttach() {
            val presses = mutableSetOf<PressInteraction.Press>()
            val hovers = mutableSetOf<HoverInteraction.Enter>()
            val focuses = mutableSetOf<FocusInteraction.Focus>()
            coroutineScope.launch {
                interactionSource.interactions.collect { interaction: Interaction ->
                    when (interaction) {
                        is PressInteraction.Press -> presses += interaction
                        is PressInteraction.Release -> presses -= interaction.press
                        is PressInteraction.Cancel -> presses -= interaction.press
                        is HoverInteraction.Enter -> hovers += interaction
                        is HoverInteraction.Exit -> hovers -= interaction.enter
                        is FocusInteraction.Focus -> focuses += interaction
                        is FocusInteraction.Unfocus -> focuses -= interaction.focus
                    }
                    val quick = if (currentValueOf(LocalSystemReducesMotion)) 0 else Motion.QUICK_MILLIS
                    launch { pressed.animateTo(if (presses.isNotEmpty()) 1f else 0f, tween(quick, easing = FastOutSlowInEasing)) }
                    // Focus shows only while the keyboard is what the reader uses: a touch or a click moves the focus too, and that is no hint to show.
                    val keyboard = currentValueOf(LocalInputModeManager).inputMode == InputMode.Keyboard
                    launch { highlighted.animateTo(if (hovers.isNotEmpty() || (focuses.isNotEmpty() && keyboard)) 1f else 0f, tween(quick, easing = FastOutSlowInEasing)) }
                }
            }
        }

        override fun ContentDrawScope.draw() {
            val press = pressed.value
            val light = highlighted.value
            if (press == 0f && light == 0f) return drawContent()
            // The shrink is about three density-independent pixels, so a small button gives a little and a wide row hardly moves.
            val shrink = if (currentValueOf(LocalSystemReducesMotion)) 0f else 3.dp.toPx() * press / size.maxDimension
            scale(1f - shrink, pivot = center) { this@draw.drawContent() }
            drawRect(wash.copy(alpha = maxOf(WASH_PRESSED * press, WASH_HIGHLIGHT * light)))
        }
    }

    private companion object {
        const val WASH_PRESSED = 0.10f
        const val WASH_HIGHLIGHT = 0.05f
    }
}
