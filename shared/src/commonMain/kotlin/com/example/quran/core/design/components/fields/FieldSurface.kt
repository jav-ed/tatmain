package com.example.quran.core.design.components.fields

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

/** The outline grows inward so focus never moves the text or the controls beside it. */
@Composable
internal fun Modifier.fieldSurface(
    focused: Boolean = false,
    invalid: Boolean = false,
    paper: Color = QuranTheme.colors.surface,
): Modifier {
    val c = QuranTheme.colors
    val target = when {
        invalid -> c.text
        focused -> c.ornamentText
        else -> c.edge
    }
    val line by animateColorAsState(target, motionSpec(Motion.QUICK_MILLIS))
    val width by animateDpAsState(if (focused || invalid) 2.dp else HAIRLINE, motionSpec(Motion.QUICK_MILLIS))
    return fillMaxWidth().clip(ControlStyle.standard).background(paper).border(width, line, ControlStyle.standard)
}
