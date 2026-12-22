package com.example.quran.core.design.backdrop

import com.example.quran.core.design.backdrop.grove.OliveGroveBackdrop
import com.example.quran.core.design.backdrop.scene.LocalPageScenes
import com.example.quran.core.design.backdrop.scene.SceneBehindPage
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * What is drawn behind a screen's content, chosen by the reader (features R16 and R17). The page color is
 * drawn by the caller, so [ReaderBackground.Plain] draws nothing here. Screens put a veil of the page color
 * over this, so text never depends on what is behind it. A [card] is a small picture of the choices: the scene is one still frame there.
 */
@Composable
fun Backdrop(kind: ReaderBackground, animate: Boolean, modifier: Modifier = Modifier, card: Boolean = false) {
    when (kind) {
        ReaderBackground.Plain -> Unit
        ReaderBackground.HomeScene, ReaderBackground.Stillwater -> LocalPageScenes.current.of(kind)?.let { SceneBehindPage(it, animate, modifier, card) }
        ReaderBackground.Pattern -> PatternBackdrop(modifier)
        ReaderBackground.OliveGrove -> OliveGroveBackdrop(animate, modifier)
    }
}
