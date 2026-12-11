package com.example.quran.core.fonts

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontWeight

/** The loader supplies exactly these verified bytes to the platform; the renderer never reopens the downloaded resource path. */
internal expect fun memoryFont(identity: String, bytes: ByteArray, weight: FontWeight, variable: Boolean, storageRoot: String): Font
