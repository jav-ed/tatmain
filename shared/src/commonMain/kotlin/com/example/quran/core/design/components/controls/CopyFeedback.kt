package com.example.quran.core.design.components.controls

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.delay

/** Start only after copying succeeds. A closing sheet waits less than a button that stays on the page. */
@Composable
fun rememberCopyFeedback(onClose: (() -> Unit)? = null): MutableState<Boolean> {
    val copied = remember { mutableStateOf(false) }
    val close by rememberUpdatedState(onClose)
    LaunchedEffect(copied.value) {
        if (!copied.value) return@LaunchedEffect
        if (close == null) {
            delay(ON_PAGE_MILLIS)
            copied.value = false
        } else {
            delay(BEFORE_CLOSE_MILLIS)
            checkNotNull(close) { "The close action was removed while showing copy feedback" }.invoke()
        }
    }
    return copied
}

private const val ON_PAGE_MILLIS = 1500L
private const val BEFORE_CLOSE_MILLIS = 700L
