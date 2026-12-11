package com.example.quran.core.design.layout

import androidx.compose.ui.unit.LayoutDirection

/**
 * The direction of the layout of the whole interface. The words of the interface are English only, so the layout runs left to right on every phone, whatever language the phone is set to:
 * on a phone set to Arabic or Urdu a mirrored layout set English words wrongly (an English sentence ended with its period at the left, English paragraphs sat at the right of a mirrored row).
 * The Quran text keeps its own direction, it is set right to left by its own style. When the interface is translated (SD6) the direction follows the language of the interface and this is where
 * it is chosen; everything that points a way (the arrows, the arc of the day) already turns round in a mirrored layout, see Design/Navigation/large_Text_And_Rtl.md.
 */
val InterfaceLayoutDirection = LayoutDirection.Ltr
