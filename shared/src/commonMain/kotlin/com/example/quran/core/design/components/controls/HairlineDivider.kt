package com.example.quran.core.design.components.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.theme.QuranTheme

/**
 * A thin line in the divider color: the quiet separator between rows. It is [HAIRLINE] thick and not `Dp.Hairline`: that value is zero as a size, so a box of that
 * height is laid out with no height and nothing is drawn (found on 2026-10-12, when the lines of the main menu were missing from the picture: no divider of the app had ever shown).
 */
@Composable
fun HairlineDivider(modifier: Modifier = Modifier, color: Color = QuranTheme.colors.divider) {
    Box(modifier.fillMaxWidth().height(HAIRLINE).background(color))
}

/** The thickness of a divider line, across or down. The divider color is translucent, so one dp of it stays quiet. */
val HAIRLINE = 1.dp
