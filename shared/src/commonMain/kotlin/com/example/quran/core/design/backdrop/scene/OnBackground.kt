package com.example.quran.core.design.backdrop.scene

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.quran.core.design.backdrop.ReaderBackground
import com.example.quran.core.design.theme.PageColors
import com.example.quran.core.design.theme.QuranTheme

/** The colors of a page of text on [background]: the theme's own, with a veil made for what lies behind the words where that is a scene or the olive grove. */
@Composable
internal fun OnBackground(background: ReaderBackground, content: @Composable () -> Unit) {
    val colors = QuranTheme.colors
    val page = LocalPageScenes.current.of(background)
    PageColors(remember(colors, page, background) {
        when {
            page != null -> colors.over(page)
            background == ReaderBackground.OliveGrove -> colors.overGrove()
            else -> colors
        }
    }, content)
}
