package com.example.quran.feature.settings.reading.controls

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.seek.bar.rememberAyahWords
import com.example.quran.core.design.components.controls.seek.bar.rememberSlideSeek
import com.example.quran.core.design.components.controls.seek.bar.selectorAnchor
import com.example.quran.core.design.components.controls.seek.bar.slideSeek
import com.example.quran.core.design.components.controls.seek.lens.LENS_GAP
import com.example.quran.core.design.components.controls.seek.selector.SelectorChoice
import com.example.quran.core.design.components.controls.seek.selector.SelectorFace
import com.example.quran.core.design.components.controls.seek.selector.SelectorStyle
import com.example.quran.core.design.components.controls.seek.selector.cream
import com.example.quran.core.design.components.controls.seek.selector.gold
import com.example.quran.core.design.components.controls.seek.selector.sea
import com.example.quran.core.design.components.controls.selection.SegmentedTabs
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SettingsReadingText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.feature.settings.SettingsTopic
import com.example.quran.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap

@Composable
internal fun SelectorControls(choice: SelectorChoice, alone: Boolean, change: ((SelectorChoice) -> SelectorChoice) -> Unit) {
    val style = choice.style
    val type = QuranTheme.typography
    val colors = QuranTheme.colors
    if (!alone) QuranText(SettingsTopic.Selector.title, type.label, color = colors.ornamentText)
    SegmentedTabs(SelectorStyle.entries.map { it.title }, style.ordinal, { index -> change { it.copy(style = SelectorStyle.entries[index]) } })
    if (alone) {
        SelectorSample(choice)
        SelectorBackgroundPicker(choice) { picture -> change { it.withBackground(picture) } }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            QuranText(SettingsReadingText.tryHere, type.entry)
            NoWidowText(SettingsReadingText.trySlide, type.body)
            NoWidowText(style.guidance + " " + SettingsReadingText.tryLift, type.body)
            NoWidowText(SettingsReadingText.tryOnly, type.caption, color = colors.textSecondary)
        }
    }
}

// A local number is the only thing the demonstration can change.
@Composable
private fun SelectorSample(choice: SelectorChoice) {
    val style = choice.style
    var ayah by remember { mutableIntStateOf(37) }
    val seek = rememberSlideSeek(ayah, 1, 83, rememberAyahWords(83), style) { ayah = it }
    val image by produceState<ImageBitmap?>(null) {
        value = withContext(Dispatchers.Default) { Res.readBytes("files/background_previews/dunes.webp").decodeToImageBitmap() }
    }
    Box(Modifier.fillMaxWidth().clip(ControlStyle.featureCard).background(QuranTheme.colors.heroDeep)) {
        image?.let { Image(it, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter) }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to sea.copy(alpha = .24f), .22f to sea.copy(alpha = .45f), .7f to sea, 1f to sea,
        )))
        Column(Modifier.fillMaxWidth().padding(bottom = Spacing.m)) {
            Box(Modifier.fillMaxWidth().height(SelectorStyle.Horizon.heightDp.dp), contentAlignment = Alignment.BottomCenter) {
                val inset = if (style != SelectorStyle.Horizon) Spacing.m else 0.dp
                Box(Modifier.padding(horizontal = inset)) { SelectorFace(seek, choice.background, preview = true) }
            }
            Spacer(Modifier.height(LENS_GAP))
            Row(Modifier.padding(horizontal = Spacing.m).fillMaxWidth().selectorAnchor(seek)
                .clip(ControlStyle.featureCard).background(Color(0xFF1F3939))
                .border(1.dp, Color(0x44FFE3AA), ControlStyle.featureCard).slideSeek(seek).testTag(SettingsReadingText.sample)
                .heightIn(min = Spacing.controlHeight).padding(horizontal = Spacing.l, vertical = Spacing.s),
                horizontalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                LucideIcon(LucideIcons.ArrowLeftRight, gold)
                QuranText(SharedPagesText.ayahOf(ayah, 83), QuranTheme.typography.compactEntry, color = cream)
            }
        }
    }
}
