package com.example.quran.core.design.layout

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Shared outlines. Use the same shape for clipping, selection and keyboard focus on a control. */
object ControlStyle {
    val inline = RoundedCornerShape(10.dp)
    val compact = RoundedCornerShape(12.dp)
    val standard = RoundedCornerShape(14.dp)
    val segment = RoundedCornerShape(9.dp)
    val ringSize = 30.dp
    val emphasisWidth = 1.5.dp
}
