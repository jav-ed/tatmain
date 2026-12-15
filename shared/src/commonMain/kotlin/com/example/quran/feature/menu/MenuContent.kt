package com.example.quran.feature.menu

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.quran.core.model.Glance
import org.jetbrains.compose.resources.DrawableResource

sealed interface MenuMark {
    class Icon(val vector: ImageVector) : MenuMark
    class Picture(val resource: DrawableResource) : MenuMark
}

/** A live time uses the accent. Counts and progress stay quiet beside the feature they describe. */
class MenuLine(
    val mark: MenuMark,
    val name: String,
    val glance: Glance = Glance(),
    val live: Boolean = false,
    val onOpen: () -> Unit,
) {
    constructor(icon: ImageVector, name: String, glance: Glance = Glance(), onOpen: () -> Unit) :
        this(MenuMark.Icon(icon), name, glance, onOpen = onOpen)
}

/** The lines that belong together under one name ("Today", "Yours"). */
class MenuSection(val title: String, val lines: List<MenuLine>)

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
