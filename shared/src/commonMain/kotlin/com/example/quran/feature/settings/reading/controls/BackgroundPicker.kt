package com.example.quran.feature.settings.reading.controls

import com.example.quran.core.design.scene.choice.gallery.PackPreview
import com.example.quran.core.scene.ScenePicture
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.pickers.PictureGrid
import com.example.quran.core.design.backdrop.Backdrop
import com.example.quran.core.design.backdrop.ReaderBackground
import com.example.quran.core.design.backdrop.scene.OnBackground
import com.example.quran.core.design.components.pickers.PreviewFrame
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * The choice of what lies behind the reading text: one small page for each background, each showing the real backdrop of the reader (drawn still, so three pages never run three
 * animations) with the calm veil and a few lines of text over it, as the reader sets them, over the name of the background. The reader sees what the page will look like before choosing.
 */
@Composable
fun BackgroundPicker(selected: ReaderBackground, onSelect: (ReaderBackground) -> Unit, modifier: Modifier = Modifier) {
    PictureGrid(ReaderBackground.entries, 2, modifier.fillMaxWidth(), largeColumns = 2, gap = Spacing.s, rowGap = Spacing.m) { background, cell ->
        BackgroundCard(background, background == selected, { onSelect(background) }, cell)
    }
}

@Composable
private fun BackgroundCard(kind: ReaderBackground, selected: Boolean, onClick: () -> Unit, modifier: Modifier) = OnBackground(kind) {
    val colors = QuranTheme.colors
    PreviewFrame(kind.displayName, selected, onClick, PREVIEW_HEIGHT, colors.background, colors.divider, modifier) {
        // The lake is shown before it is on the phone, from the small picture in the app.
        if (kind == ReaderBackground.Stillwater) PackPreview(checkNotNull(ScenePicture.MountainLake.packId) { "The painted lake has no download" })
        else Backdrop(kind, animate = false, modifier = Modifier.fillMaxSize(), card = true)
        Box(Modifier.fillMaxSize().background(colors.veil))
        val ink = colors.text.copy(alpha = LINE_ALPHA)
        Canvas(Modifier.fillMaxSize().padding(horizontal = Spacing.m)) { drawLines(ink) }
    }
}

// A few lines of text laid over the middle of the preview: a thick one for the Arabic, thin ones for the translation, as the page of the reader sets them.
private fun DrawScope.drawLines(ink: Color) {
    val thick = 5.dp.toPx()
    val thin = 3.dp.toPx()
    val top = size.height * LINES_TOP
    val gap = size.height * LINES_GAP
    drawRoundRect(ink, Offset(size.width * 0.15f, top), Size(size.width * 0.85f, thick), CornerRadius(thick / 2))
    drawRoundRect(ink.copy(alpha = ink.alpha * TRANSLATION_SHARE), Offset(0f, top + gap), Size(size.width * 0.8f, thin), CornerRadius(thin / 2))
    drawRoundRect(ink.copy(alpha = ink.alpha * TRANSLATION_SHARE), Offset(0f, top + gap * 1.8f), Size(size.width * 0.55f, thin), CornerRadius(thin / 2))
}

private val PREVIEW_HEIGHT = 96.dp
private const val LINE_ALPHA = 0.8f
private const val TRANSLATION_SHARE = 0.55f
private const val LINES_TOP = 0.3f
private const val LINES_GAP = 0.24f
