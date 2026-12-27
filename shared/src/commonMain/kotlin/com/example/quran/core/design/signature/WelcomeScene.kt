package com.example.quran.core.design.signature

import androidx.compose.ui.graphics.Color
import com.example.quran.core.language.words.LookStylesText

/** Each illustration owns the paper and inks that continue below it. The enum names are saved. */
enum class WelcomeScene(
    private val labelWords: () -> String,
    val base: Color,
    val ink: Color,
    val accent: Color,
    val secondary: Color
) {
    Water({ LookStylesText.stillWater }, hex(0x061d25), hex(0xfaf2d9), hex(0xefd193), hex(0xa6c9c7)),
    Garden({ LookStylesText.inBloom }, hex(0xf8f2e3), hex(0x163f3d), hex(0x895324), hex(0x49625a)),
    Dawn({ LookStylesText.firstLight }, hex(0x171727), hex(0xfff0da), hex(0xefbd94), hex(0xcbbdd0));

    val label: String get() = labelWords()
}

internal fun hex(v: Int) = Color(0xff000000.toInt() or v)
