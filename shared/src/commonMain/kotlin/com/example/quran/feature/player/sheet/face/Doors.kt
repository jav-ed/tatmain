package com.example.quran.feature.player.sheet.face

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PlayerControlsText

/**
 * The two doors under the controls of the face: "Go to" (the reader at this ayah, the skips, the other surahs) and "Options" (how it plays). Each is a word in the serif on a fine rule with an arrow at its end, the
 * family of the approved buttons (a word on a rule), so a door reads as a door and not as a heading: the arrow carries it where the rule is faint (at night). From a large text size they stand one under the other,
 * since two words with their arrows no longer share the width.
 */
@Composable
internal fun Doors(onGoTo: () -> Unit, onOptions: () -> Unit, modifier: Modifier = Modifier) {
    if (isLargeText()) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Door(GO_TO, onGoTo, Modifier.fillMaxWidth())
            Door(OPTIONS, onOptions, Modifier.fillMaxWidth())
        }
        return
    }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
        Door(GO_TO, onGoTo, Modifier.weight(1f))
        Door(OPTIONS, onOptions, Modifier.weight(1f))
    }
}

@Composable
private fun Door(label: String, onClick: () -> Unit, modifier: Modifier) {
    Column(modifier.clickable(role = Role.Button, onClick = onClick)) {
        HairlineDivider()
        Row(Modifier.fillMaxWidth().heightIn(min = Spacing.touchTarget).padding(vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            QuranText(label, QuranTheme.typography.entry)
            LucideIcon(LucideIcons.ArrowRight, QuranTheme.colors.text, size = IconSize.regular)
        }
    }
}

val GO_TO: String get() = PlayerControlsText.goTo
val OPTIONS: String get() = PlayerControlsText.options
