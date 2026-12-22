package com.example.quran.core.design.components.cards.stage

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/** A button on the deep ground of a [stage]: an outline for the smaller of two actions, the light of the stage's own words ([filled]) for the one that decides. */
@Composable
fun StagePill(onClick: () -> Unit, modifier: Modifier = Modifier, filled: Boolean = false, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) {
    val colors = QuranTheme.colors
    Row(
        modifier.clip(CircleShape)
            .background(if (filled) colors.onHero else Color.Transparent)
            .border(1.dp, if (filled) Color.Transparent else colors.heroQuiet, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = Spacing.touchTarget).padding(horizontal = Spacing.xl, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
