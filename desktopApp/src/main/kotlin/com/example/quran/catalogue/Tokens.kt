package com.example.quran.catalogue

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.theme.ThemePalette
import com.example.quran.core.design.theme.contrastRatio
import java.util.Locale

@Composable
internal fun Colors(palette: ThemePalette) {
    // Read the same inputs as the app. A catalogue only illustrates a theme, it never defines one.
    var details by remember { mutableStateOf(false) }
    PageSection("Base colors") {
        Swatch("paper", palette.paper, on = null)
        Swatch("raised", palette.raised, on = null)
        Swatch("ink", palette.ink, on = null)
        Swatch("accent", palette.accent, on = null)
        Swatch("gold", palette.gold, on = null)
    }
    SwitchRow("Show color roles and contrast", details, { details = it })
    if (!details) return
    val c = QuranTheme.colors
    PageSection("Contrast on the page") {
        Swatch("text", c.text)
        Swatch("textSecondary", c.textSecondary)
        Swatch("accent", c.accent)
        Swatch("disabled", c.disabled)
        Swatch("ornament", c.ornament)
        Swatch("ornamentText", c.ornamentText)
        Swatch("edge", c.edge)
        Swatch("divider", c.divider)
        Swatch("highlight", c.highlight)
        Swatch("scrim", c.scrim)
        Swatch("veil", c.veil)
    }
    PageSection("Surfaces") {
        Swatch("background", c.background, on = null)
        Swatch("surface", c.surface, on = null)
        Swatch("foot", c.foot, on = null)
        Swatch("hero", c.hero, on = null)
        Swatch("heroDeep", c.heroDeep, on = null)
        Swatch("lens", c.lens, on = null)
    }
    PageSection("Contrast on each surface") {
        Swatch("onAccent", c.onAccent, c.accent)
        Swatch("onFoot", c.onFoot, c.foot)
        Swatch("onHighlightSecondary", c.onHighlightSecondary, c.highlight.compositeOver(c.background))
        Swatch("onHero", c.onHero, c.hero)
        Swatch("heroOrnament", c.heroOrnament, c.hero)
        Swatch("heroQuiet", c.heroQuiet, c.hero)
        Swatch("onLens", c.onLens, c.lens)
        Swatch("lensGold", c.lensGold, c.lens)
        Swatch("lensQuiet", c.lensQuiet, c.lens)
    }
}

// Show the original ARGB token, but measure and draw the result after compositing on the named surface.
@Composable
private fun Swatch(name: String, color: Color, on: Color? = QuranTheme.colors.background) {
    val c = QuranTheme.colors
    val type = QuranTheme.typography
    val hex = String.format(Locale.ROOT, "#%08X", color.toArgb())
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Box(Modifier.size(Spacing.xxl).border(HAIRLINE, c.edge, CircleShape).background(on ?: c.background, CircleShape).padding(Spacing.xs).background(color, CircleShape))
        Column(Modifier.weight(1f)) {
            QuranText(name, type.body)
            QuranText(hex, type.caption.copy(textDirection = TextDirection.Ltr), color = c.textSecondary)
        }
        if (on != null) {
            val ratio = contrastRatio(color.compositeOver(on), on)
            QuranText(String.format(Locale.ROOT, "%.2f:1", ratio), type.label.copy(textDirection = TextDirection.Ltr))
        }
    }
}

@Composable
internal fun TypeSamples() {
    val type = QuranTheme.typography
    val samples = listOf(
        Triple("Title", type.title, "Reading settings"),
        Triple("Bar title", type.barTitle, "Reading settings"),
        Triple("Compact entry", type.compactEntry, "Selected voice"),
        Triple("Small caption", type.smallCaption, "12"),
        Triple("Entry", type.entry, "Saved places"),
        Triple("Body", type.body, "Choose a time for your daily reminder."),
        Triple("Caption", type.caption, "Every morning"),
        Triple("Label", type.label, "Save changes"),
        Triple("Figure", type.figure, "15 / 30"),
        Triple("Display", type.display, "08:15"),
        Triple("Brand", type.brand, "Tatmain"),
    )
    samples.forEach { (name, style, text) ->
        PageSection("$name · ${style.fontSize.value.toInt()} sp") { QuranText(text, style.copy(textDirection = TextDirection.Ltr)) }
    }
}

@Composable
internal fun SpacingSamples() {
    val steps = with(Spacing) {
        listOf(
            "xxs" to xxs, "xs" to xs, "s" to s, "m" to m, "l" to l, "xl" to xl, "xxl" to xxl,
            "pageSide" to pageSide, "compactTarget" to compactTarget,
            "touchTarget" to touchTarget, "controlHeight" to controlHeight,
        )
    }
    val widest = steps.maxOf { it.second }
    PageSection("Spacing scale") {
        steps.forEach { (name, size) ->
            Row(Modifier.fillMaxWidth().padding(vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                Box(Modifier.width(widest)) { Box(Modifier.width(size).height(Spacing.l).background(QuranTheme.colors.accent)) }
                QuranText(name, QuranTheme.typography.body, Modifier.weight(1f))
                QuranText("${size.value.toInt()} dp", QuranTheme.typography.label.copy(textDirection = TextDirection.Ltr))
            }
        }
    }
}
