package com.example.quran.core.design.motion

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * True when the device asks for less motion: the system setting that removes animations (feature Q13). The battery saver does not
 * ask for it (owner, 2026-11-04). A background that moves then stays still, whatever the reader chose. Each platform says what it is, the
 * app provides it here, and anything that moves on its own asks.
 */
val LocalSystemReducesMotion = staticCompositionLocalOf { false }
