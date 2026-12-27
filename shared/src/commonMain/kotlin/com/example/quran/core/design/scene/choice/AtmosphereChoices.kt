package com.example.quran.core.design.scene.choice

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.controls.seek.bar.SeekBar
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.controls.selection.UnderlineTabs
import com.example.quran.core.design.components.controls.selection.ChoiceChip
import com.example.quran.core.design.components.controls.selection.ChoiceChips
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.scene.LocalAtmosphereDrag
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.LookAtmosphereText
import com.example.quran.core.language.words.SettingsReadingText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.scene.Atmosphere
import com.example.quran.core.scene.AtmosphereSettings
import com.example.quran.core.scene.FireflySettings
import com.example.quran.core.scene.FallingKind
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.scene.SnowSettings
import com.example.quran.core.scene.RainSettings

private val showers get() = listOf(LookAtmosphereText.drizzle to RainSettings.Drizzle, LookAtmosphereText.steady to RainSettings.Steady, LookAtmosphereText.heavy to RainSettings.Downpour)
private val snowfall get() = listOf(LookAtmosphereText.gentle to SnowSettings.Gentle, LookAtmosphereText.steady to SnowSettings.Steady, LookAtmosphereText.blizzard to SnowSettings.Blizzard)
private val lights get() = listOf(LookAtmosphereText.subtle to FireflySettings.Subtle, LookAtmosphereText.glowing to FireflySettings.Glowing, LookAtmosphereText.enchanted to FireflySettings.Enchanted)

@Composable
internal fun AtmosphereChoices(active: List<Atmosphere>, tuning: AtmosphereSettings, change: Change, close: () -> Unit) {
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), onBackCompleted = close)
    var index by rememberSaveable(active) { mutableStateOf(0) }
    val effect = active[index]
    val drag = checkNotNull(LocalAtmosphereDrag.current) { "Atmosphere sliders and their preview must share an AtmosphereEditor" }
    DisposableEffect(drag, effect, tuning.falling) { onDispose { drag.value = null } }
    Row(Modifier.fillMaxWidth().padding(start = Spacing.l, end = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
        if (active.size == 1) {
            QuranText(effect.label, QuranTheme.typography.entry, modifier = Modifier.weight(1f))
        } else {
            UnderlineTabs(active.map { it.label }, index, { index = it }, Modifier.weight(1f))
        }
        TextButton(SharedActionsText.done, close, Modifier.heightIn(min = Spacing.touchTarget))
    }
    // A new slider group must not inherit a gesture or thumb position from the previous effect.
    key(effect, tuning.falling) {
        Column(Modifier.padding(horizontal = Spacing.l)) {
            fun save(value: AtmosphereSettings) = change { it.copy(tuning = value) }
            fun preview(value: AtmosphereSettings?) { drag.value = value }
            when (effect) {
                Atmosphere.Rain -> with(tuning.rain) {
                    Presets(showers, this) { save(tuning.copy(rain = it)) }
                    Adjustment(LookAtmosphereText.amount, amount, ::save, ::preview) { tuning.copy(rain = copy(amount = it)) }
                    Adjustment(LookAtmosphereText.wind, wind, ::save, ::preview, signed = true) { tuning.copy(rain = copy(wind = it)) }
                    Adjustment(LookAtmosphereText.dropSize, size, ::save, ::preview) { tuning.copy(rain = copy(size = it)) }
                    Adjustment(LookAtmosphereText.speed, speed, ::save, ::preview) { tuning.copy(rain = copy(speed = it)) }
                }
                Atmosphere.Snow -> with(tuning.snow) {
                    Presets(snowfall, this) { save(tuning.copy(snow = it)) }
                    Adjustment(LookAtmosphereText.amount, amount, ::save, ::preview) { tuning.copy(snow = copy(amount = it)) }
                    Adjustment(LookAtmosphereText.flakeSize, size, ::save, ::preview) { tuning.copy(snow = copy(size = it)) }
                    Adjustment(LookAtmosphereText.wind, wind, ::save, ::preview, signed = true) { tuning.copy(snow = copy(wind = it)) }
                    Adjustment(LookAtmosphereText.speed, speed, ::save, ::preview) { tuning.copy(snow = copy(speed = it)) }
                }
                Atmosphere.Leaves -> FallingChoices(tuning, ::save, ::preview)
                Atmosphere.Fireflies -> with(tuning.fireflies) {
                    Presets(lights, this) { save(tuning.copy(fireflies = it)) }
                    Adjustment(LookAtmosphereText.amount, amount, ::save, ::preview) { tuning.copy(fireflies = copy(amount = it)) }
                    Adjustment(LookAtmosphereText.glow, glow, ::save, ::preview) { tuning.copy(fireflies = copy(glow = it)) }
                    Adjustment(SettingsReadingText.movement, movement, ::save, ::preview) { tuning.copy(fireflies = copy(movement = it)) }
                    Adjustment(LookAtmosphereText.pulse, pulse, ::save, ::preview) { tuning.copy(fireflies = copy(pulse = it)) }
                }
            }
        }
    }
}

@Composable
private fun <T> Presets(styles: List<Pair<String, T>>, selected: T, choose: (T) -> Unit) {
    ChoiceChips(Modifier.padding(bottom = Spacing.s)) {
        styles.forEach { (name, style) -> ChoiceChip(name, selected == style, { choose(style) }) }
    }
}

@Composable
internal fun Adjustment(
    name: String, value: Int, save: (AtmosphereSettings) -> Unit, preview: (AtmosphereSettings?) -> Unit,
    signed: Boolean = false, compact: Boolean = false, change: (Int) -> AtmosphereSettings,
) {
    var dragging by remember { mutableStateOf<Int?>(null) }
    fun text(n: Int) = when {
        !signed -> "$n%"
        n == 0 -> LookAtmosphereText.calm
        n < 0 -> LookAtmosphereText.left(-n)
        else -> LookAtmosphereText.right(n)
    }
    val status = text(dragging ?: value)
    @Composable fun Track(modifier: Modifier) {
        // Wind follows physical left and right, independent of reading order.
        CompositionLocalProvider(LocalLayoutDirection provides if (signed) LayoutDirection.Ltr else LocalLayoutDirection.current) {
            SeekBar({ value }, if (signed) -100 else 1, 100, { save(change(it)) }, name, ::text,
                modifier = modifier.height(Spacing.touchTarget),
                onDrag = { dragging = it; preview(it?.let(change)) })
        }
    }
    val type = QuranTheme.typography
    val quiet = QuranTheme.colors.textSecondary
    if (compact && !isLargeText()) {
        // Leave space for the type selector without pushing Speed below the sheet.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            QuranText(name, type.label, modifier = Modifier.width(80.dp))
            Track(Modifier.weight(1f))
            Box(Modifier.width(80.dp), contentAlignment = Alignment.CenterEnd) {
                QuranText(status, type.caption, color = quiet)
            }
        }
    } else {
        Box(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(bottom = Spacing.xxl + Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                QuranText(name, type.body, modifier = Modifier.weight(1f))
                QuranText(status, type.caption, color = quiet)
            }
            Track(Modifier.align(Alignment.BottomCenter))
        }
    }
}
