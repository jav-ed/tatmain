package com.example.quran.core.design.layout

import androidx.compose.ui.unit.LayoutDirection
import com.example.quran.core.language.Words

/**
 * The direction of the layout of the whole interface: the way the language the app speaks is written, never the way the phone is set.
 * On a phone set to Arabic or Urdu a mirrored layout set English words wrongly (an English sentence ended with its period at the left, English paragraphs sat at the right of a mirrored row).
 * The Quran text keeps its own direction, it is set right to left by its own style. Everything that points a way (the arrows, the arc of the day) turns round in a mirrored layout, see
 * Design/Navigation/large_Text_And_Rtl.md.
 */
fun interfaceDirection(): LayoutDirection = if (Words.language.rightToLeft) LayoutDirection.Rtl else LayoutDirection.Ltr
