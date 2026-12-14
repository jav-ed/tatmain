package com.example.quran.core.design.components.rows.parts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing

/** Keep the word at the end margin. Extra tap room belongs on the side facing the row title. */
@Composable
fun TrailingAction(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier.heightIn(min = Spacing.compactTarget)
            .clip(ControlStyle.compact)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = Spacing.l),
        contentAlignment = Alignment.Center,
    ) { content() }
}
