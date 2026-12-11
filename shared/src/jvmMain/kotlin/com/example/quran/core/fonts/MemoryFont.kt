package com.example.quran.core.fonts

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font

internal actual fun memoryFont(identity: String, bytes: ByteArray, weight: FontWeight, variable: Boolean, storageRoot: String): Font =
    Font(identity = identity, data = bytes, weight = weight,
        variationSettings = if (variable) FontVariation.Settings(FontVariation.weight(weight.weight)) else FontVariation.Settings())
