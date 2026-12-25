package com.example.quran.feature.home

import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.buttons.SymbolButton
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.tatmain.DROP_ANCHOR_FRACTION
import com.example.quran.core.design.marks.tatmain.TatmainDrop

/** Home and its miniature share the mark. Only the live button can open Overview. */
@Composable
internal fun BoxScope.MenuDrop(touch: HomeTouch?, ink: Color) {
    val place = Modifier.align(Alignment.TopEnd).padding(Spacing.m).size(Spacing.touchTarget)
    val mark = Modifier.size(28.dp)
    if (touch == null) {
        Box(place, contentAlignment = Alignment.Center) { TatmainDrop(ink, mark) }
        return
    }
    var dot by remember { mutableStateOf(Offset.Unspecified) }
    SymbolButton(SharedPagesText.overview, onClick = { touch.onAllFeatures(dot) }, modifier = place) {
        TatmainDrop(ink, mark.onGloballyPositioned {
            dot = it.localToRoot(Offset(it.size.width * .5f, it.size.height * DROP_ANCHOR_FRACTION))
        })
    }
}
