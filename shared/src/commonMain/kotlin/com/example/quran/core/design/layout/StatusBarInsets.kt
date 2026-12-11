package com.example.quran.core.design.layout

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The room of the status bar, when a picture or a test has to stand in for a phone that is not there: the desktop driver that takes the pictures has no status bar, so it gives one (`statusBar: 28` in its
 * setup lines) and the layouts that keep clear of the clock and the battery are seen with their room. Left alone, it is null and [statusBarInsets] is the system's own.
 */
val LocalStatusBarInsets = staticCompositionLocalOf<WindowInsets?> { null }

/** The insets of the status bar that a layout keeps clear of: the system's own, unless [LocalStatusBarInsets] stands in for it. */
@Composable
fun statusBarInsets(): WindowInsets = LocalStatusBarInsets.current ?: WindowInsets.statusBars
