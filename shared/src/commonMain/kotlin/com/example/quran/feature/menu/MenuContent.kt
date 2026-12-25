package com.example.quran.feature.menu

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.quran.core.model.words.Glance
import org.jetbrains.compose.resources.DrawableResource

sealed interface MenuMark {
    class Icon(val vector: ImageVector) : MenuMark
    class Picture(val resource: DrawableResource) : MenuMark
}

class MenuLine(
    val mark: MenuMark,
    val name: String,
    val glance: Glance = Glance(),
    val onOpen: () -> Unit,
) {
    constructor(icon: ImageVector, name: String, glance: Glance = Glance(), onOpen: () -> Unit) :
        this(MenuMark.Icon(icon), name, glance, onOpen = onOpen)
}

class MenuSections(
    val prayer: MenuLine,
    val calendar: MenuLine,
    val qibla: MenuLine,
    val duas: MenuLine?,
    val yours: List<MenuLine>,
    val about: List<MenuLine>,
)

/** A missing position means a first visit. Both names come directly from the surah metadata. */
class ReadingPlace(
    val arabicName: String,
    val name: String,
    val position: String?,
    val progress: Float,
    val onOpen: () -> Unit,
) {
    init {
        require(progress in 0f..1f) { "The place in a surah is a share from 0 to 1, $progress was given" }
    }
}
