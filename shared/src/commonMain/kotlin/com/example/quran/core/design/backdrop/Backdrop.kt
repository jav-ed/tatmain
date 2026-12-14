package com.example.quran.core.design.backdrop

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * What is drawn behind a screen's content, chosen by the reader (features R16 and R17). The page color is
 * drawn by the caller, so [ReaderBackground.Plain] draws nothing here. Screens put a veil of the page color
 * over this, so text never depends on what is behind it.
 */
@Composable
fun Backdrop(kind: ReaderBackground, animate: Boolean, modifier: Modifier = Modifier) {
    when (kind) {
        ReaderBackground.Plain -> Unit
        ReaderBackground.Pattern -> PatternBackdrop(modifier)
        ReaderBackground.OliveGrove -> OliveGroveBackdrop(animate, modifier)
        ReaderBackground.Stillwater -> StillwaterBackdrop(animate, modifier)
    }
}
