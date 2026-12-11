package com.example.quran.core.design.components.controls.seek.edge

import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

private const val HIDE_DELAY_MILLIS = 1_500L

/**
 * Whether a thumb on the edge of [listState] shows: while the reader's own finger moves the list, while a finger is on the thumb ([dragging]), and a moment after both. Only the reader's own finger
 * brings it: a list that moves by itself (it follows a recitation, it returns to a place) shows none, because the thumb would lie over the words of the Quran while they are recited (design review of the
 * word light, 2026-12-02). A fling after the finger lifts still counts as the reader's. Shared by the quick scroll of a list ([FastScroller]) and the ayah slider of the reader's edge ([EdgeSlider]).
 */
@Composable
internal fun rememberEdgeShown(listState: LazyListState, dragging: Boolean): Boolean {
    var shown by remember { mutableStateOf(false) }
    var touched by remember { mutableStateOf(false) }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { if (it is DragInteraction.Start) touched = true }
    }
    val moving = listState.isScrollInProgress && touched
    LaunchedEffect(moving, dragging, listState.isScrollInProgress) {
        if (moving || dragging) {
            shown = true
        } else {
            if (!listState.isScrollInProgress) touched = false
            delay(HIDE_DELAY_MILLIS)
            shown = false
        }
    }
    return shown || dragging
}
