package com.example.quran.core.design.components.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/** The gold button on a deep card: full round, the deep green for its words. It is the one action the card is for (mark it as read, use this reciter). */
@Composable
fun HeroPill(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    Box(
        modifier.heightIn(min = BUTTON_HEIGHT).clip(CircleShape).background(colors.heroOrnament).clickable(role = Role.Button, onClick = onClick).padding(horizontal = Spacing.xl),
        contentAlignment = Alignment.Center,
    ) {
        QuranText(label, QuranTheme.typography.label.copy(fontWeight = FontWeight.SemiBold), color = colors.heroDeep)
    }
}

/** The second button on a deep card is only words, in the color of the card's text. */
@Composable
fun HeroQuiet(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.heightIn(min = BUTTON_HEIGHT).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).padding(horizontal = Spacing.m),
        contentAlignment = Alignment.Center,
    ) {
        QuranText(label, QuranTheme.typography.label, color = QuranTheme.colors.onHero)
    }
}

private val BUTTON_HEIGHT = 48.dp
