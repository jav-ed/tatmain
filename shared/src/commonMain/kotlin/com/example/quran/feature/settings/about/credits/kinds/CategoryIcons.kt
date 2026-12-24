package com.example.quran.feature.settings.about.credits.kinds

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.quran.core.design.icons.LucideIcons

/** The kind of the credits that stands for the Quran: its sign is the Quran mark (QuranMark), not an icon. */
fun hasQuranMark(categoryId: String): Boolean = categoryId == "text"

/** The icon of each kind of the hub. A kind without one is broken data, so this stops and names the kind, instead of drawing a row that is different from the others. */
fun categoryIcon(categoryId: String): ImageVector = when (categoryId) {
    "text" -> error("The credits kind 'text' has the Quran mark and no icon: ask hasQuranMark first.")
    "recitations" -> LucideIcons.MicVocal
    "readings" -> LucideIcons.Languages
    "photographs" -> LucideIcons.Image
    "adhan" -> LucideIcons.BellRing
    "fonts" -> LucideIcons.Type
    "prayer" -> LucideIcons.Clock
    "software" -> LucideIcons.Code
    else -> error("The credits kind '$categoryId' has no icon. Add it in CategoryIcons.kt.")
}
