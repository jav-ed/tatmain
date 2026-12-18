package com.example.quran.core.design.marks.tatmain

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * The drop of the app's own icon between two short gold rules: the ornament under the head of a sheet that is about one surah. It says nothing, a screen reader passes it.
 */
@Composable
fun DropRule(modifier: Modifier = Modifier) {
    val ink = QuranTheme.colors.ornament
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Box(Modifier.size(width = RULE_LENGTH, height = HAIRLINE).background(ink.copy(alpha = RULE_ALPHA)))
        TatmainDrop(ink, Modifier.size(width = DROP_WIDTH, height = DROP_HEIGHT))
        Box(Modifier.size(width = RULE_LENGTH, height = HAIRLINE).background(ink.copy(alpha = RULE_ALPHA)))
    }
}

private val DROP_WIDTH = 12.dp
private val DROP_HEIGHT = 16.dp
private val RULE_LENGTH = 52.dp
private const val RULE_ALPHA = 0.7f
