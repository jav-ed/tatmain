package com.example.quran.feature.welcome

import com.example.quran.core.language.words.WelcomeText
import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * The bar at the foot of the first-run page, with the one action of the page. It stays where it is while the page above it scrolls, so a long list of translations or a short phone cannot push
 * "Start reading" out of reach (it stood at the end of the scrolled page before: 625 dp down, and about 1360 dp with seventeen translators on the phone).
 */
@Composable
fun StartBar(label: String = SharedPagesText.startReading, onStart: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(QuranTheme.colors.background)) {
        HairlineDivider()
        PrimaryButton(label, onStart, Modifier.padding(horizontal = Spacing.pageSide).padding(top = Spacing.s, bottom = Spacing.l).fillMaxWidth().heightIn(min = 52.dp))
    }
}

/** "Skip" at the top end of the page: quiet words, with a target as tall as a finger needs (it was 36 dp). */
@Composable
fun SkipButton(onClick: () -> Unit, ink: Color = QuranTheme.colors.textSecondary) {
    Box(
        Modifier.heightIn(min = Spacing.touchTarget).clip(ControlStyle.standard).clickable(role = Role.Button, onClick = onClick).padding(horizontal = Spacing.l),
        contentAlignment = Alignment.Center,
    ) { QuranText(WelcomeText.skip, QuranTheme.typography.label, color = ink) }
}
