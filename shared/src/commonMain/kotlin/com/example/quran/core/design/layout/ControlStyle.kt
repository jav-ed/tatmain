package com.example.quran.core.design.layout

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Reuse these shapes before adding a radius at a call site. Clip, border and focus share one outline.
 * A custom drawing can keep a radius that follows its own geometry.
 */
object ControlStyle {
    val inline = RoundedCornerShape(10.dp)
    val compact = RoundedCornerShape(12.dp)
    val standard = RoundedCornerShape(14.dp)
    val card = RoundedCornerShape(16.dp)
    val featureCard = RoundedCornerShape(20.dp)
    val segment = RoundedCornerShape(9.dp)
    val ringSize = 30.dp
    val emphasisWidth = 1.5.dp
}
