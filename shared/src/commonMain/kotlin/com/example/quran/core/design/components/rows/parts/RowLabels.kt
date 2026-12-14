package com.example.quran.core.design.components.rows.parts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.layout.Spacing

/** A title with its supporting lines. Give the group one gap so wrapped titles stay close to their captions. */
@Composable
fun RowLabels(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xxs), content = content)
}
