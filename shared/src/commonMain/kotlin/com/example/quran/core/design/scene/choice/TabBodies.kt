package com.example.quran.core.design.scene.choice

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.example.quran.core.design.components.controls.buttons.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.selection.SegmentedTabs
import com.example.quran.core.design.components.controls.selection.ToggleChip
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.language.words.LookAtmosphereText
import com.example.quran.core.language.words.SettingsReadingText
import com.example.quran.core.scene.Atmosphere
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.scene.weatherHasRain

/** What the reader's choices become: the way to change them, which the app keeps and saves. */
internal typealias Change = ((HomeSettings) -> HomeSettings) -> Unit

/** Time is a preview within Follow the day. The adhan uses today's prayers here instead. */
@Composable
internal fun TabBody(
    tab: PictureTab, settings: HomeSettings, change: Change,
    backgrounds: @Composable () -> Unit, previewTime: @Composable () -> Unit,
) {
    when (tab) {
        PictureTab.Picture -> backgrounds()
        PictureTab.Light -> {
            SegmentedTabs(SceneLight.entries.map { it.label }, settings.light.ordinal,
                { index -> change { it.copy(light = SceneLight.entries[index]) } },
                Modifier.padding(horizontal = Spacing.l))
            if (PictureTab.previewsTime(settings)) previewTime()
        }
        PictureTab.Movement -> MovementBody(settings, change)
    }
}

@Composable
internal fun Caption(text: String) {
    QuranText(text, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary, modifier = Modifier.padding(horizontal = Spacing.l))
}

// The original weather is drawn inside the landscape. A second rain pass would double the shower.
private fun ScenePicture.weatherName() = when (this) {
    ScenePicture.Dunes -> LookAtmosphereText.dust
    ScenePicture.MountainLake -> LookAtmosphereText.storm
    ScenePicture.RainOnGlass -> LookAtmosphereText.heavyRain
    ScenePicture.DistantStorm -> LookAtmosphereText.overcast
    ScenePicture.Moon -> LookAtmosphereText.mist
    ScenePicture.Lattice -> LookAtmosphereText.overcast
    ScenePicture.Grotto -> LookAtmosphereText.ripples
    else -> LookAtmosphereText.shower
}

@Composable
private fun MovementBody(settings: HomeSettings, change: Change) {
    val scene = settings.sceneShown(systemStill = false)
    val choices = Atmosphere.entries.filter { it.availableOn(scene.picture) }
    val inset = Modifier.padding(horizontal = Spacing.l)
    val active = choices.filter { it in scene.effects }
    var adjusting by rememberSaveable(scene.picture, active) { mutableStateOf(false) }
    if (active.isNotEmpty() && adjusting) {
        AtmosphereChoices(active, settings.tuning, change) { adjusting = false }
        return
    }
    if (LocalSystemReducesMotion.current) Caption(LookAtmosphereText.reducedMotion)
    if (choices.isNotEmpty()) Caption(LookAtmosphereText.landscape)
    val motions = listOf(SceneMovement.None, SceneMovement.Breeze, SceneMovement.Rain).filter(scene.picture::offers)
    val names = motions.map { movement ->
        when (movement) {
            SceneMovement.None -> SettingsReadingText.still
            SceneMovement.Breeze -> LookAtmosphereText.animated
            SceneMovement.Rain -> scene.picture.weatherName()
        }
    }
    SegmentedTabs(names, motions.indexOf(scene.movement), { index ->
        val movement = motions[index]
        change {
            val shower = movement == SceneMovement.Rain && it.picture.weatherHasRain
            it.copy(movement = movement, moving = true, effects = if (shower) it.effects - Atmosphere.Rain else it.effects)
        }
    }, inset)
    if (choices.isNotEmpty()) {
        // Keep the switches under the finger when an effect is toggled. Details open separately.
        Row(Modifier.fillMaxWidth().heightIn(min = Spacing.touchTarget).padding(end = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            QuranText(LookAtmosphereText.atmosphere, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary,
                modifier = Modifier.weight(1f).padding(start = Spacing.l))
            if (active.isNotEmpty()) TextButton(LookAtmosphereText.adjust, { adjusting = true }, Modifier.heightIn(min = Spacing.touchTarget))
        }
        FlowRow(inset.fillMaxWidth(), maxItemsInEachRow = if (choices.size == 4) 2 else choices.size,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            for (effect in choices) {
                ToggleChip(effect.label, effect in scene.effects, { on ->
                    change {
                        val current = it.sceneShown(systemStill = false)
                        val effects = if (on) current.effects + effect else current.effects - effect
                        val replaceWeather = effect == Atmosphere.Rain && on && current.picture.weatherHasRain && current.movement == SceneMovement.Rain
                        it.copy(moving = true, movement = if (replaceWeather) SceneMovement.Breeze else current.movement, effects = effects)
                    }
                }, Modifier.weight(1f))
            }
        }
    }
}
