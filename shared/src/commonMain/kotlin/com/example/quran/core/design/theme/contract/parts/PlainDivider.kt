package com.example.quran.core.design.theme.contract.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.quran.core.design.components.controls.HAIRLINE

/** A line across, as thick as a hairline of the app. */
@Composable
internal fun PlainDivider(modifier: Modifier, color: Color) {
    Box(modifier.fillMaxWidth().height(HAIRLINE).background(color))
}
