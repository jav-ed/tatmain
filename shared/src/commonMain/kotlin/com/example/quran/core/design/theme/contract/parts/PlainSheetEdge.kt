package com.example.quran.core.design.theme.contract.parts

import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.theme.QuranTheme

/** A hairline round the sheet's [shape]. */
@Composable
internal fun PlainSheetEdge(shape: Shape): Modifier = Modifier.border(HAIRLINE, QuranTheme.colors.divider, shape)
