package com.example.quran.feature.menu

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.quran.core.model.Glance
import org.jetbrains.compose.resources.DrawableResource

/** What stands at the start of a line: a Lucide icon, like every line has, or a picture of the app's own where a feature has one worth showing (the praying figure of the prayer times). */
sealed interface MenuMark {
    class Icon(val vector: ImageVector) : MenuMark
    class Picture(val resource: DrawableResource) : MenuMark
}

/**
 * One feature on the main menu: its mark, its name, what it has to say now (see [Glance]) and the way into it. [live] is for the one figure that is a time running
 * towards the reader (the next prayer): it is shown in the accent color, a count is not.
 */
class MenuLine(val mark: MenuMark, val name: String, val glance: Glance = Glance(), val live: Boolean = false, val onOpen: () -> Unit) {
    constructor(icon: ImageVector, name: String, glance: Glance = Glance(), live: Boolean = false, onOpen: () -> Unit) : this(MenuMark.Icon(icon), name, glance, live, onOpen)
}

/** The lines that belong together under one name ("Today", "Yours"). */
class MenuSection(val title: String, val lines: List<MenuLine>)

/**
 * What the deep card on top of the main menu says: the surah the reader is in, by its Arabic name (a label of the app's surah list, never text of the Quran) and its
 * name in Latin letters, a line that says where, how far through the surah that is (0 to 1), and the way back into the reader at that place.
 */
class ReadingPlace(val arabicName: String, val name: String, val line: String, val progress: Float, val onOpen: () -> Unit) {
    init {
        require(progress in 0f..1f) { "The place in a surah is a share from 0 to 1, $progress was given" }
    }
}
