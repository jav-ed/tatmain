package com.example.quran.core.design.scene.choice

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.controls.selection.SegmentedTabs
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.LookAtmosphereText
import com.example.quran.core.scene.AtmosphereSettings
import com.example.quran.core.scene.FallingKind
import com.example.quran.core.scene.LeafPalette
import com.example.quran.core.scene.PetalPalette

@Composable
internal fun FallingChoices(tuning: AtmosphereSettings, save: (AtmosphereSettings) -> Unit, preview: (AtmosphereSettings?) -> Unit) {
    val kinds = FallingKind.entries
    SegmentedTabs(kinds.map { it.label }, kinds.indexOf(tuning.falling), { save(tuning.copy(falling = kinds[it])) })
    when (tuning.falling) {
        FallingKind.Leaves -> with(tuning.leaves) {
            PaletteRow {
                for (choice in LeafPalette.entries) {
                    val colour = when (choice) {
                        LeafPalette.Spring -> Color(0xff9eb83d)
                        LeafPalette.Autumn -> Color(0xffe26e24)
                        LeafPalette.Golden -> Color(0xffedb539)
                    }
                    Swatch(choice.label, colour, palette == choice) { save(tuning.copy(leaves = copy(palette = choice))) }
                }
            }
            Adjustment(LookAtmosphereText.amount, amount, save, preview, compact = true) { tuning.copy(leaves = copy(amount = it)) }
            Adjustment(LookAtmosphereText.leafSize, size, save, preview, compact = true) { tuning.copy(leaves = copy(size = it)) }
            Adjustment(LookAtmosphereText.wind, wind, save, preview, signed = true, compact = true) { tuning.copy(leaves = copy(wind = it)) }
            Adjustment(LookAtmosphereText.speed, speed, save, preview, compact = true) { tuning.copy(leaves = copy(speed = it)) }
        }
        FallingKind.Petals -> with(tuning.petals) {
            PaletteRow {
                for (choice in PetalPalette.entries) {
                    val colour = when (choice) {
                        PetalPalette.Blush -> Color(0xfffab5c6)
                        PetalPalette.Ivory -> Color(0xffffebc9)
                        PetalPalette.Rose -> Color(0xffc33e66)
                    }
                    Swatch(choice.label, colour, palette == choice) { save(tuning.copy(petals = copy(palette = choice))) }
                }
            }
            Adjustment(LookAtmosphereText.amount, amount, save, preview, compact = true) { tuning.copy(petals = copy(amount = it)) }
            Adjustment(LookAtmosphereText.petalSize, size, save, preview, compact = true) { tuning.copy(petals = copy(size = it)) }
            Adjustment(LookAtmosphereText.wind, wind, save, preview, signed = true, compact = true) { tuning.copy(petals = copy(wind = it)) }
            Adjustment(LookAtmosphereText.speed, speed, save, preview, compact = true) { tuning.copy(petals = copy(speed = it)) }
        }
    }
}

@Composable
private fun PaletteRow(content: @Composable () -> Unit) {
    FlowRow(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceEvenly) { content() }
}

@Composable
private fun Swatch(label: String, colour: Color, selected: Boolean, select: () -> Unit) {
    val colors = QuranTheme.colors
    Row(Modifier.clip(ControlStyle.compact).selectable(selected, role = Role.RadioButton, onClick = select)
        .heightIn(min = Spacing.touchTarget).padding(horizontal = Spacing.s),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Box(Modifier.size(20.dp).then(if (selected) Modifier.border(1.5.dp, colors.ornamentText, CircleShape) else Modifier)
            .padding(3.dp).background(colour, CircleShape).border(HAIRLINE, colors.divider, CircleShape))
        QuranText(label, QuranTheme.typography.label, color = if (selected) colors.ornamentText else colors.text)
    }
}
