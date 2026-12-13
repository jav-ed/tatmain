package com.example.quran.core.design.components.controls

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

/**
 * A bare glyph that is the button: no fill and no ring while it rests, only the glyph in the ink. A finger is answered by a soft disc of the same ink that rises behind it while it is pressed (the transport of
 * the player, owner's craft pass 2026-12-11), so the touch is felt without the control ever being a box. The target is at least 48 dp each way; a caller that needs more (the pause of the player is 64 dp) sizes it
 * through [modifier]. [content] is the glyph, with a caption under it if the button has one. [description] is what a screen reader says, and the button is dimmed by the caller where it has [enabled] false.
 */
@Composable
fun GlyphButton(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val disc by animateFloatAsState(if (pressed) PRESSED_ALPHA else 0f, motionSpec(Motion.QUICK_MILLIS))
    Box(
        modifier
            .defaultMinSize(MIN_TARGET, MIN_TARGET)
            .clip(shape)
            .background(QuranTheme.colors.text.copy(alpha = disc))
            .semantics(mergeDescendants = true) {
                contentDescription = description
                if (!enabled) disabled()
            }
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

private val MIN_TARGET = 48.dp
private const val PRESSED_ALPHA = 0.10f
